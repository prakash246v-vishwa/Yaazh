#!/usr/bin/env python3
"""Cryptographic and certificate-pinning verification for signed release AABs.

Used by `.github/workflows/yaazh-release.yml` instead of strict `jarsigner -verify -strict`
or bash pipelines with `grep -q` under `set -o pipefail`.

Why non-strict + independent keytool pinning:
- Android Gradle Plugin / bundletool places `BUNDLE-METADATA/` and `base/` entries
  before `META-INF/MANIFEST.MF` inside the `.aab` ZIP archive. When `jarsigner -verify`
  reads sequentially with `JarInputStream`, it emits `JarFile` vs `JarInputStream`
  inconsistency warnings even though all entries are validly signed and verified via
  random-access `JarFile`.
- Large `jarsigner` warning output (> pipe buffer) under `bash -eo pipefail` causes
  `printf ... | grep -q "jar verified."` to raise SIGPIPE (141) once `grep -q` exits on
  line 2, falsely tripping the verification error branch even when `jarsigner` exited 0.
"""

from __future__ import annotations

import os
import re
import subprocess
import sys
from pathlib import Path
from typing import Sequence

SHA256_LINE_RE = re.compile(r"^\s*SHA-?256:\s*([0-9A-Fa-f:\s]+?)\s*$", re.MULTILINE)
SIGNER_INDEX_RE = re.compile(r"^\s*Signer\s+#(\d+):", re.MULTILINE)


def normalize_sha256(fingerprint: str) -> str:
    """Normalize a SHA-256 hex or colon-separated fingerprint to uppercase colon format."""
    cleaned = re.sub(r"[^0-9A-Fa-f]", "", fingerprint).upper()
    if len(cleaned) != 64:
        raise ValueError(
            f"Expected 64 hex characters in SHA-256 fingerprint, got {len(cleaned)}."
        )
    return ":".join(cleaned[i : i + 2] for i in range(0, 64, 2))


def extract_cert_sha256s(keytool_output: str) -> list[str]:
    """Extract normalized SHA-256 fingerprints from `keytool -printcert` output."""
    fingerprints: list[str] = []
    for match in SHA256_LINE_RE.finditer(keytool_output):
        fingerprints.append(normalize_sha256(match.group(1)))
    return fingerprints


def verify_release_aab(
    aab_path: Path,
    expected_sha256: str,
    *,
    jarsigner_bin: str = "jarsigner",
    keytool_bin: str = "keytool",
) -> tuple[bool, list[str]]:
    """Verify AAB signature integrity via `jarsigner` and certificate pinning via `keytool`.

    Returns `(ok, messages)`. Raises no exceptions for normal verification failures so callers
    can inspect diagnostics cleanly.
    """
    logs: list[str] = []

    if not aab_path.is_file():
        return False, [f"AAB file not found: {aab_path}"]
    if aab_path.stat().st_size == 0:
        return False, [f"AAB file is empty: {aab_path}"]

    try:
        expected_norm = normalize_sha256(expected_sha256)
    except ValueError as exc:
        return False, [f"Invalid expected SHA-256 fingerprint: {exc}"]

    # 1. Non-strict cryptographic verification of signed AAB entries.
    try:
        js_proc = subprocess.run(
            [jarsigner_bin, "-verify", str(aab_path)],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            check=False,
        )
    except OSError as exc:
        return False, [f"Failed to execute {jarsigner_bin}: {exc}"]

    js_out = js_proc.stdout or ""
    logs.append(f"=== jarsigner -verify (exit {js_proc.returncode}) ===")
    logs.append(js_out.rstrip())

    if js_proc.returncode != 0:
        logs.append(
            f"FAILURE: jarsigner cryptographic verification exited with status {js_proc.returncode}."
        )
        return False, logs

    js_lower = js_out.lower()
    # `jarsigner -verify` without -strict can still exit 0 on completely unsigned archives
    # or archives with un-manifested extra unsigned entries. Reject those explicitly while
    # allowing benign self-signed/no-timestamp/JarInputStream-order warnings.
    if "jar is unsigned" in js_lower:
        logs.append("FAILURE: AAB is unsigned (`jar is unsigned`).")
        return False, logs
    if "contains unsigned entries" in js_lower:
        logs.append(
            "FAILURE: AAB contains unsigned entries not protected by manifest/signature."
        )
        return False, logs
    if "securityexception" in js_lower or "digest error" in js_lower:
        logs.append("FAILURE: jarsigner output reported a digest or security error.")
        return False, logs

    # 2. Independent signer certificate extraction and SHA-256 pinning via `keytool`.
    try:
        kt_proc = subprocess.run(
            [keytool_bin, "-printcert", "-jarfile", str(aab_path)],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            check=False,
        )
    except OSError as exc:
        logs.append(f"Failed to execute {keytool_bin}: {exc}")
        return False, logs

    kt_out = kt_proc.stdout or ""
    logs.append(f"=== keytool -printcert -jarfile (exit {kt_proc.returncode}) ===")
    logs.append(kt_out.rstrip())

    if kt_proc.returncode != 0:
        logs.append(
            f"FAILURE: keytool -printcert -jarfile exited with status {kt_proc.returncode}."
        )
        return False, logs

    if "not a signed jar file" in kt_out.lower():
        logs.append("FAILURE: keytool reports the AAB is not a signed jar file.")
        return False, logs

    signer_indices = SIGNER_INDEX_RE.findall(kt_out)
    if any(int(idx) > 1 for idx in signer_indices):
        logs.append(
            f"FAILURE: AAB has unexpected multiple signers ({signer_indices}); expected single pinned YAAZH signer."
        )
        return False, logs

    try:
        cert_sha256s = extract_cert_sha256s(kt_out)
    except ValueError as exc:
        logs.append(f"FAILURE: malformed SHA-256 fingerprint from keytool: {exc}")
        return False, logs

    if not cert_sha256s:
        logs.append("FAILURE: no SHA-256 signing certificate found in keytool output.")
        return False, logs

    if expected_norm not in cert_sha256s:
        logs.append(
            f"FAILURE: AAB signer certificate(s) {cert_sha256s} do not match pinned SHA-256 ({expected_norm})."
        )
        return False, logs

    logs.append(f"PASS: AAB verified cryptographically and matched pinned SHA-256 {expected_norm}.")
    return True, logs


def main(argv: Sequence[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    if len(args) != 2:
        print(
            "Usage: verify_release_aab.py <aab-path> <expected-sha256>",
            file=sys.stderr,
        )
        return 2

    aab_path = Path(args[0])
    expected_sha256 = args[1]
    ok, logs = verify_release_aab(
        aab_path,
        expected_sha256,
        jarsigner_bin=os.environ.get("JARSIGNER_BIN", "jarsigner"),
        keytool_bin=os.environ.get("KEYTOOL_BIN", "keytool"),
    )
    for line in logs:
        print(line)
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
