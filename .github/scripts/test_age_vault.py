#!/usr/bin/env python3
"""Safe dummy-data validation tests for verified age installation & AEAD vault backup."""

from __future__ import annotations

import functools
import http.server
import io
import os
import tarfile
import tempfile
import threading
import unittest
from pathlib import Path

import age_vault


class AgeVaultTests(unittest.TestCase):
    def test_rejects_unverified_sha256_before_extraction(self) -> None:
        with tempfile.TemporaryDirectory(prefix="age-tamper-dl-") as tmp_str:
            tmp = Path(tmp_str)
            serve_dir = tmp / "srv"
            serve_dir.mkdir()
            fake_tar = serve_dir / "fake-age.tar.gz"
            with tarfile.open(fake_tar, "w:gz") as tar:
                payload = b"#!/bin/sh\necho malicious\n"
                info = tarfile.TarInfo("age/age")
                info.size = len(payload)
                info.mode = 0o755
                tar.addfile(info, io.BytesIO(payload))

            handler = functools.partial(
                http.server.SimpleHTTPRequestHandler, directory=str(serve_dir)
            )
            server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler)
            thread = threading.Thread(target=server.serve_forever, daemon=True)
            thread.start()
            try:
                install_dir = tmp / "bin"
                url = f"http://127.0.0.1:{server.server_port}/fake-age.tar.gz"
                with self.assertRaisesRegex(ValueError, "SHA-256 mismatch"):
                    age_vault.ensure_verified_age(
                        install_dir,
                        tarball_url=url,
                        expected_sha256=age_vault.AGE_TARBALL_SHA256,
                    )
                self.assertFalse((install_dir / "age").exists())
            finally:
                server.shutdown()
                server.server_close()

    @unittest.skipUnless(
        os.environ.get("YAAZH_RUN_LIVE_AGE_TEST") == "1",
        "Set YAAZH_RUN_LIVE_AGE_TEST=1 on linux-amd64 CI to test pinned FiloSottile/age v1.4.0",
    )
    def test_live_age_roundtrip_wrong_passphrase_and_tamper_rejection(self) -> None:
        with tempfile.TemporaryDirectory(prefix="age-live-test-") as tmp_str:
            tmp = Path(tmp_str)
            age_bin = age_vault.ensure_verified_age(tmp / "age-bin")
            self.assertTrue(age_bin.is_file())

            dummy_ks = b"DUMMY-PKCS12-KEYSTORE-BYTES-NOT-REAL"
            dummy_creds = b'{"alias":"yaazh","store_password":"dummy-only-value"}\n'

            stage_dir = tmp / "stage"
            stage_dir.mkdir()
            (stage_dir / "yaazh-release.jks").write_bytes(dummy_ks)
            (stage_dir / "signing-credentials.json").write_bytes(dummy_creds)

            bundle_tar = tmp / "dummy-bundle.tar.gz"
            with tarfile.open(bundle_tar, "w:gz") as tar:
                tar.add(stage_dir / "yaazh-release.jks", arcname="yaazh-release.jks")
                tar.add(stage_dir / "signing-credentials.json", arcname="signing-credentials.json")

            encrypted = tmp / "yaazh-signing-bundle.tar.gz.age"
            good_pass = "dummy-passphrase-for-ci-validation-only"
            wrong_pass = "wrong-passphrase-must-fail-aead-check"

            age_vault.encrypt_file(age_bin, bundle_tar, encrypted, good_pass)
            self.assertTrue(encrypted.is_file())
            self.assertTrue(encrypted.read_bytes().startswith(b"age-encryption.org/v1"))

            # 1. Wrong passphrase must fail AEAD authentication before any file extraction.
            wrong_extract_dir = tmp / "wrong-out"
            with self.assertRaises(RuntimeError):
                age_vault.extract_verified_bundle(age_bin, encrypted, wrong_extract_dir, wrong_pass)
            self.assertFalse((wrong_extract_dir / "yaazh-release.jks").exists())
            self.assertFalse((wrong_extract_dir / "signing-credentials.json").exists())

            # 2. Tampered ciphertext (1-byte bit flip near tail) must fail AEAD tag check before extraction.
            tampered = tmp / "tampered.age"
            raw = bytearray(encrypted.read_bytes())
            raw[-5] ^= 0xFF
            tampered.write_bytes(bytes(raw))
            tamper_extract_dir = tmp / "tamper-out"
            with self.assertRaises(RuntimeError):
                age_vault.extract_verified_bundle(age_bin, tampered, tamper_extract_dir, good_pass)
            self.assertFalse((tamper_extract_dir / "yaazh-release.jks").exists())

            # 3. Clean recovery with the saved passphrase restores identical dummy payload.
            ok_extract_dir = tmp / "ok-out"
            age_vault.extract_verified_bundle(age_bin, encrypted, ok_extract_dir, good_pass)
            self.assertEqual((ok_extract_dir / "yaazh-release.jks").read_bytes(), dummy_ks)
            self.assertEqual((ok_extract_dir / "signing-credentials.json").read_bytes(), dummy_creds)

    def test_extract_rejects_path_traversal_and_unexpected_files(self) -> None:
        with tempfile.TemporaryDirectory(prefix="age-tar-guard-") as tmp_str:
            tmp = Path(tmp_str)
            malicious_tar = tmp / "bad.tar.gz"
            with tarfile.open(malicious_tar, "w:gz") as tar:
                data = b"pwn"
                info = tarfile.TarInfo("../evil.txt")
                info.size = len(data)
                tar.addfile(info, io.BytesIO(data))

            orig_decrypt = age_vault.decrypt_file
            age_vault.decrypt_file = lambda _bin, _src, dst, _pw: dst.write_bytes(malicious_tar.read_bytes()) and None
            try:
                out_dir = tmp / "out"
                with self.assertRaisesRegex(ValueError, "Rejected unexpected tar member"):
                    age_vault.extract_verified_bundle(tmp / "fake-age", tmp / "in.age", out_dir, "pw")
            finally:
                age_vault.decrypt_file = orig_decrypt


if __name__ == "__main__":
    unittest.main(verbosity=2)
