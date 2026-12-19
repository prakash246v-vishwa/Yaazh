#!/usr/bin/env python3
"""Integration and negative tests for `.github/scripts/verify_release_aab.py`.

Uses ephemeral dummy PKCS12 keystores and dummy `.aab` ZIP archives created inside a
temporary directory. Never accesses production keystores, certificates, or secrets.
Requires real JDK `keytool` and `jarsigner` binaries on PATH.
"""

from __future__ import annotations

import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import verify_release_aab as verifier  # noqa: E402


def _run(cmd: list[str]) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        cmd,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        encoding="utf-8",
        errors="replace",
        check=True,
    )


def _create_dummy_keystore(
    keystore_path: Path,
    *,
    alias: str,
    password: str,
    cn: str,
) -> str:
    _run(
        [
            "keytool",
            "-genkeypair",
            "-storetype",
            "PKCS12",
            "-keystore",
            str(keystore_path),
            "-storepass",
            password,
            "-keypass",
            password,
            "-alias",
            alias,
            "-keyalg",
            "RSA",
            "-keysize",
            "2048",
            "-validity",
            "30",
            "-dname",
            f"CN={cn}, O=Test, C=US",
        ]
    )
    list_out = _run(
        [
            "keytool",
            "-list",
            "-v",
            "-keystore",
            str(keystore_path),
            "-storepass",
            password,
            "-alias",
            alias,
        ]
    ).stdout
    fps = verifier.extract_cert_sha256s(list_out)
    assert len(fps) == 1, f"Expected 1 SHA-256 fingerprint, got {fps} from:\n{list_out}"
    return fps[0]


def _create_dummy_aab(aab_path: Path, extra_entries: int = 0) -> None:
    with zipfile.ZipFile(aab_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("BundleConfig.pb", b"\x08\x01dummy-bundle-config")
        zf.writestr(
            "BUNDLE-METADATA/com.android.tools.build.gradle/app-metadata.properties",
            b"appMetadataVersion=1.1\n",
        )
        zf.writestr("base/dex/classes.dex", b"dex\n039\x00dummy-dex-payload")
        zf.writestr("base/manifest/AndroidManifest.xml", b"\x03\x00dummy-manifest")
        for i in range(extra_entries):
            zf.writestr(f"base/root/org/example/tz/data/Zone_{i:04d}", f"zone-{i}".encode())


def _sign_aab(aab_path: Path, keystore_path: Path, *, alias: str, password: str) -> None:
    _run(
        [
            "jarsigner",
            "-keystore",
            str(keystore_path),
            "-storepass",
            password,
            "-keypass",
            password,
            "-sigalg",
            "SHA256withRSA",
            "-digestalg",
            "SHA-256",
            str(aab_path),
            alias,
        ]
    )


def _rewrite_zip(
    src: Path,
    dst: Path,
    *,
    sort_meta_inf_last: bool = False,
    replace_bytes: dict[str, bytes] | None = None,
    append_entries: dict[str, bytes] | None = None,
    drop_meta_inf: bool = False,
) -> None:
    replace_bytes = replace_bytes or {}
    with zipfile.ZipFile(src, "r") as zin:
        infos = zin.infolist()
        if sort_meta_inf_last:
            infos = sorted(
                infos,
                key=lambda info: (1 if info.filename.startswith("META-INF/") else 0, info.filename),
            )
        with zipfile.ZipFile(dst, "w", compression=zipfile.ZIP_DEFLATED) as zout:
            for info in infos:
                if drop_meta_inf and info.filename.startswith("META-INF/"):
                    continue
                payload = replace_bytes.get(info.filename, zin.read(info.filename))
                zout.writestr(info.filename, payload)
            if append_entries:
                for name, data in append_entries.items():
                    zout.writestr(name, data)


class VerifyReleaseAabTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        if not shutil.which("jarsigner") or not shutil.which("keytool"):
            raise RuntimeError("JDK `jarsigner` and `keytool` must be installed on PATH.")
        cls._tmp = tempfile.TemporaryDirectory()
        cls.tmp_dir = Path(cls._tmp.name)
        cls.ks1 = cls.tmp_dir / "dummy1.p12"
        cls.ks2 = cls.tmp_dir / "dummy2.p12"
        cls.pw = "dummy-test-pass-1234"
        cls.sha1_fp = _create_dummy_keystore(
            cls.ks1, alias="dummy1", password=cls.pw, cn="YAAZH Test Primary"
        )
        cls.sha2_fp = _create_dummy_keystore(
            cls.ks2, alias="dummy2", password=cls.pw, cn="YAAZH Test Other"
        )
        assert cls.sha1_fp != cls.sha2_fp

    @classmethod
    def tearDownClass(cls) -> None:
        cls._tmp.cleanup()

    def test_valid_signed_aab_passes(self) -> None:
        aab = self.tmp_dir / "valid.aab"
        _create_dummy_aab(aab)
        _sign_aab(aab, self.ks1, alias="dummy1", password=self.pw)

        ok, logs = verifier.verify_release_aab(aab, self.sha1_fp)
        self.assertTrue(ok, "\n".join(logs))
        self.assertIn(f"matched pinned SHA-256 {self.sha1_fp}", "\n".join(logs))

    def test_valid_aab_with_jarinputstream_order_inconsistency_and_large_output_passes(
        self,
    ) -> None:
        """Reproduces AGP/bundletool ZIP ordering (>800 non-META-INF entries before META-INF)."""
        raw_signed = self.tmp_dir / "reordered_src.aab"
        reordered = self.tmp_dir / "reordered.aab"
        _create_dummy_aab(raw_signed, extra_entries=900)
        _sign_aab(raw_signed, self.ks1, alias="dummy1", password=self.pw)
        _rewrite_zip(raw_signed, reordered, sort_meta_inf_last=True)

        ok, logs = verifier.verify_release_aab(reordered, self.sha1_fp)
        joined = "\n".join(logs)
        self.assertTrue(ok, joined)
        self.assertIn("JarInputStream", joined)
        self.assertGreater(len(joined), 65536)

    def test_tampered_signed_entry_fails(self) -> None:
        src = self.tmp_dir / "tamper_entry_src.aab"
        tampered = self.tmp_dir / "tamper_entry.aab"
        _create_dummy_aab(src)
        _sign_aab(src, self.ks1, alias="dummy1", password=self.pw)
        _rewrite_zip(
            src,
            tampered,
            replace_bytes={"base/dex/classes.dex": b"dex\n039\x00TAMPERED-payload"},
        )

        ok, logs = verifier.verify_release_aab(tampered, self.sha1_fp)
        self.assertFalse(ok, "\n".join(logs))

    def test_tampered_signature_block_fails(self) -> None:
        src = self.tmp_dir / "tamper_sig_src.aab"
        tampered = self.tmp_dir / "tamper_sig.aab"
        _create_dummy_aab(src)
        _sign_aab(src, self.ks1, alias="dummy1", password=self.pw)
        with zipfile.ZipFile(src, "r") as zf:
            rsa_names = [n for n in zf.namelist() if n.startswith("META-INF/") and n.endswith(".RSA")]
        self.assertEqual(len(rsa_names), 1)
        _rewrite_zip(src, tampered, replace_bytes={rsa_names[0]: b"corrupted-pkcs7-signature"})

        ok, logs = verifier.verify_release_aab(tampered, self.sha1_fp)
        self.assertFalse(ok, "\n".join(logs))

    def test_unsigned_aab_fails(self) -> None:
        unsigned = self.tmp_dir / "unsigned.aab"
        _create_dummy_aab(unsigned)

        ok, logs = verifier.verify_release_aab(unsigned, self.sha1_fp)
        self.assertFalse(ok, "\n".join(logs))

    def test_injected_unsigned_entry_fails(self) -> None:
        src = self.tmp_dir / "injected_src.aab"
        injected = self.tmp_dir / "injected.aab"
        _create_dummy_aab(src)
        _sign_aab(src, self.ks1, alias="dummy1", password=self.pw)
        _rewrite_zip(
            src,
            injected,
            append_entries={"base/assets/unlisted.txt": b"unsigned-payload"},
        )

        ok, logs = verifier.verify_release_aab(injected, self.sha1_fp)
        self.assertFalse(ok, "\n".join(logs))

    def test_wrong_certificate_fingerprint_fails(self) -> None:
        other_signed = self.tmp_dir / "wrong_cert.aab"
        _create_dummy_aab(other_signed)
        _sign_aab(other_signed, self.ks2, alias="dummy2", password=self.pw)

        ok, logs = verifier.verify_release_aab(other_signed, self.sha1_fp)
        joined = "\n".join(logs)
        self.assertFalse(ok, joined)
        self.assertIn("do not match pinned SHA-256", joined)

    def test_multiple_signers_fails(self) -> None:
        multi = self.tmp_dir / "multi_signer.aab"
        _create_dummy_aab(multi)
        _sign_aab(multi, self.ks1, alias="dummy1", password=self.pw)
        _sign_aab(multi, self.ks2, alias="dummy2", password=self.pw)

        ok, logs = verifier.verify_release_aab(multi, self.sha1_fp)
        joined = "\n".join(logs)
        self.assertFalse(ok, joined)
        self.assertIn("multiple signers", joined)

    def test_missing_and_empty_aab_fail(self) -> None:
        missing = self.tmp_dir / "does-not-exist.aab"
        ok_missing, _ = verifier.verify_release_aab(missing, self.sha1_fp)
        self.assertFalse(ok_missing)

        empty = self.tmp_dir / "empty.aab"
        empty.write_bytes(b"")
        ok_empty, _ = verifier.verify_release_aab(empty, self.sha1_fp)
        self.assertFalse(ok_empty)


if __name__ == "__main__":
    unittest.main(verbosity=2)
