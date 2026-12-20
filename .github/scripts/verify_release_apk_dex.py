#!/usr/bin/env python3
"""Verify release APKs declare com.yaazh.calendar and omit Fossify fake-version warnings."""

from __future__ import annotations

import subprocess
import sys
import zipfile
from pathlib import Path

FORBIDDEN_BYTES = [
    b"You are using a fake version of the app",
    b"AppSideloadedDialog",
    b"showModdedAppWarning",
]


def verify_apk(apk_path: Path, aapt2_bin: str) -> None:
    if not apk_path.is_file():
        raise AssertionError(f"APK not found: {apk_path}")

    badging = subprocess.check_output(
        [aapt2_bin, "dump", "badging", str(apk_path)],
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    if "package: name='com.yaazh.calendar'" not in badging:
        first_line = badging.splitlines()[0] if badging else "<empty>"
        raise AssertionError(
            f"{apk_path} does not declare package com.yaazh.calendar: {first_line}"
        )

    dex_count = 0
    with zipfile.ZipFile(apk_path, "r") as zf:
        for name in zf.namelist():
            if name.startswith("classes") and name.endswith(".dex"):
                dex_count += 1
                data = zf.read(name)
                for needle in FORBIDDEN_BYTES:
                    if needle in data:
                        raise AssertionError(
                            f"{apk_path} ({name}) still contains forbidden string: {needle!r}"
                        )
    if dex_count == 0:
        raise AssertionError(f"No classes*.dex found in {apk_path}")
    print(f"PASS: {apk_path.name} -> com.yaazh.calendar verified across {dex_count} DEX files (0 fake-version strings).")


def main(argv: list[str]) -> int:
    if len(argv) < 3:
        print("Usage: verify_release_apk_dex.py <aapt2-path> <apk1> [<apk2> ...]", file=sys.stderr)
        return 2
    aapt2_bin = argv[1]
    for raw_apk in argv[2:]:
        verify_apk(Path(raw_apk), aapt2_bin)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
