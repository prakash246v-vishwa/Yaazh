#!/usr/bin/env python3
"""Pinned age v1.4.0 downloader (SHA-256 verified) and AEAD backup helper."""

from __future__ import annotations

import errno
import fcntl
import hashlib
import os
import pty
import select
import shutil
import subprocess
import sys
import tarfile
import tempfile
import termios
import time
import urllib.request
from pathlib import Path

AGE_VERSION = "v1.4.0"
AGE_TARBALL_URL = (
    "https://github.com/FiloSottile/age/releases/download/v1.4.0/age-v1.4.0-linux-amd64.tar.gz"
)
AGE_TARBALL_SHA256 = "63d2f666efd5456eff86c956449ecb322f2b6eb6c5a5af4714ebb318650867cd"
ALLOWED_BUNDLE_FILES = frozenset({"yaazh-release.jks", "signing-credentials.json"})


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest().lower()


def _verify_age_version(age_bin: Path, expected_version: str = AGE_VERSION) -> None:
    proc = subprocess.run(
        [str(age_bin), "--version"],
        capture_output=True,
        text=True,
        timeout=10,
        check=False,
    )
    out = (proc.stdout or proc.stderr).strip()
    if proc.returncode != 0 or expected_version not in out:
        raise RuntimeError(f"age version check failed (expected {expected_version}, got {out!r})")


def ensure_verified_age(
    install_dir: Path,
    tarball_url: str = AGE_TARBALL_URL,
    expected_sha256: str = AGE_TARBALL_SHA256,
    expected_version: str = AGE_VERSION,
) -> Path:
    install_dir.mkdir(parents=True, exist_ok=True)
    age_bin = install_dir / "age"
    if age_bin.is_file():
        _verify_age_version(age_bin, expected_version)
        return age_bin

    expected_norm = expected_sha256.strip().lower()
    with tempfile.TemporaryDirectory(prefix="age-dl-") as tmp_str:
        tmp_dir = Path(tmp_str)
        archive_path = tmp_dir / "age.tar.gz"
        with urllib.request.urlopen(tarball_url, timeout=30) as resp, archive_path.open("wb") as out:  # noqa: S310
            shutil.copyfileobj(resp, out)
        actual_sha256 = sha256_file(archive_path)
        if actual_sha256 != expected_norm:
            archive_path.unlink(missing_ok=True)
            raise ValueError(
                f"age tarball SHA-256 mismatch: expected {expected_norm}, got {actual_sha256}"
            )

        with tarfile.open(archive_path, "r:gz") as tar:
            binary_member = None
            for member in tar.getmembers():
                if member.name in ("age/age", "./age/age") and member.isfile():
                    binary_member = member
                    break
            if binary_member is None:
                raise RuntimeError("Verified age tarball missing expected age/age binary")
            src = tar.extractfile(binary_member)
            if src is None:
                raise RuntimeError("Failed to read age/age from verified tarball")
            staged_bin = tmp_dir / "age"
            with src, staged_bin.open("wb") as dst:
                shutil.copyfileobj(src, dst)
            os.chmod(staged_bin, 0o700)
            shutil.move(str(staged_bin), str(age_bin))

    os.chmod(age_bin, 0o700)
    _verify_age_version(age_bin, expected_version)
    return age_bin


def run_age_with_passphrase(
    age_bin: Path,
    args: list[str],
    passphrase: str,
    timeout: int = 30,
) -> None:
    if not passphrase:
        raise ValueError("Passphrase must be non-empty")

    master_fd, slave_fd = pty.openpty()

    def _attach_tty() -> None:
        os.setsid()
        fcntl.ioctl(slave_fd, termios.TIOCSCTTY, 0)

    proc = subprocess.Popen(
        [str(age_bin), *args],
        stdin=slave_fd,
        stdout=slave_fd,
        stderr=slave_fd,
        preexec_fn=_attach_tty,
        close_fds=True,
    )
    os.close(slave_fd)

    captured = bytearray()
    pending_buf = ""
    deadline = time.monotonic() + timeout
    try:
        while True:
            remaining = deadline - time.monotonic()
            if remaining <= 0:
                proc.kill()
                raise TimeoutError("Timed out waiting for age passphrase operation")
            readable, _, _ = select.select([master_fd], [], [], min(0.25, remaining))
            if readable:
                try:
                    chunk = os.read(master_fd, 4096)
                except OSError as exc:
                    if exc.errno == errno.EIO:
                        chunk = b""
                    else:
                        raise
                if chunk:
                    captured.extend(chunk)
                    pending_buf += chunk.decode("utf-8", errors="replace")
                    if ":" in pending_buf and (
                        "passphrase" in pending_buf.lower()
                        or "confirm" in pending_buf.lower()
                    ):
                        os.write(master_fd, (passphrase + "\n").encode("utf-8"))
                        pending_buf = ""
                elif proc.poll() is not None:
                    break
            elif proc.poll() is not None:
                break
        rc = proc.wait(timeout=5)
    finally:
        os.close(master_fd)

    if rc != 0:
        msg = captured.decode("utf-8", errors="replace").strip()
        raise RuntimeError(f"age failed with exit code {rc}: {msg}")


def encrypt_file(age_bin: Path, input_path: Path, output_path: Path, passphrase: str) -> None:
    tmp_out = output_path.with_name(output_path.name + ".tmp")
    tmp_out.unlink(missing_ok=True)
    try:
        run_age_with_passphrase(age_bin, ["-p", "-o", str(tmp_out), str(input_path)], passphrase)
        os.chmod(tmp_out, 0o600)
        os.replace(tmp_out, output_path)
    except Exception:
        tmp_out.unlink(missing_ok=True)
        raise


def decrypt_file(age_bin: Path, input_path: Path, output_path: Path, passphrase: str) -> None:
    tmp_out = output_path.with_name(output_path.name + ".tmp")
    tmp_out.unlink(missing_ok=True)
    output_path.unlink(missing_ok=True)
    try:
        run_age_with_passphrase(age_bin, ["-d", "-o", str(tmp_out), str(input_path)], passphrase)
        os.chmod(tmp_out, 0o600)
        os.replace(tmp_out, output_path)
    except Exception:
        tmp_out.unlink(missing_ok=True)
        output_path.unlink(missing_ok=True)
        raise


def extract_verified_bundle(
    age_bin: Path,
    encrypted_bundle: Path,
    out_dir: Path,
    passphrase: str,
    allowed_files: frozenset[str] = ALLOWED_BUNDLE_FILES,
) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="age-dec-") as tmp_str:
        decrypted_tar = Path(tmp_str) / "bundle.tar.gz"
        # Authenticated ChaCha20-Poly1305 decryption runs completely before tar opens anything.
        decrypt_file(age_bin, encrypted_bundle, decrypted_tar, passphrase)
        with tarfile.open(decrypted_tar, "r:gz") as tar:
            for member in tar.getmembers():
                clean_name = member.name.lstrip("./")
                if (
                    not member.isfile()
                    or clean_name not in allowed_files
                    or ".." in Path(clean_name).parts
                ):
                    raise ValueError(f"Rejected unexpected tar member: {member.name!r}")
                src = tar.extractfile(member)
                if src is None:
                    raise RuntimeError(f"Unable to read tar member {member.name!r}")
                target = out_dir / clean_name
                with src, target.open("wb") as dst:
                    shutil.copyfileobj(src, dst)
                os.chmod(target, 0o600)


def main(argv: list[str]) -> int:
    if len(argv) < 2:
        print("Usage: age_vault.py <install|encrypt|decrypt|extract> ...", file=sys.stderr)
        return 2

    cmd = argv[1]
    if cmd == "install":
        install_dir = Path(argv[2])
        age_bin = ensure_verified_age(install_dir)
        print(str(age_bin))
        return 0

    passphrase = os.environ.get("BACKUP_PASS", "")
    if cmd == "encrypt":
        age_bin = ensure_verified_age(Path(argv[2]))
        encrypt_file(age_bin, Path(argv[3]), Path(argv[4]), passphrase)
        return 0
    if cmd == "decrypt":
        age_bin = ensure_verified_age(Path(argv[2]))
        decrypt_file(age_bin, Path(argv[3]), Path(argv[4]), passphrase)
        return 0
    if cmd == "extract":
        age_bin = ensure_verified_age(Path(argv[2]))
        extract_verified_bundle(age_bin, Path(argv[3]), Path(argv[4]), passphrase)
        return 0

    print(f"Unknown command: {cmd}", file=sys.stderr)
    return 2


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
