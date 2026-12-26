#!/usr/bin/env python3
"""
Builds a high-resolution YAAZH heritage contact sheet from emulator screenshots
captured during CI (or locally) using zero external dependencies.
"""

from __future__ import annotations

import concurrent.futures
import os
import struct
import subprocess
import sys
import zlib
from pathlib import Path

# 8x8 / 5x7 crisp bitmap font (ASCII 32..95 + lowercase mapped cleanly)
FONT_5X7: dict[str, tuple[str, ...]] = {
    " ": ("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
    "-": ("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    ".": ("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
    ",": ("00000", "00000", "00000", "00000", "00110", "00100", "01000"),
    ":": ("00000", "01100", "01100", "00000", "01100", "01100", "00000"),
    "/": ("00001", "00010", "00100", "00100", "01000", "10000", "00000"),
    "|": ("00100", "00100", "00100", "00100", "00100", "00100", "00100"),
    "(": ("00010", "00100", "01000", "01000", "01000", "00100", "00010"),
    ")": ("01000", "00100", "00010", "00010", "00010", "00100", "01000"),
    "&": ("01100", "10010", "10100", "01000", "10101", "10010", "01101"),
    "+": ("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
    "#": ("01010", "11111", "01010", "01010", "11111", "01010", "00000"),
    "0": ("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    "1": ("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    "2": ("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    "3": ("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    "4": ("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    "5": ("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    "6": ("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    "7": ("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    "8": ("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    "9": ("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    "A": ("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
    "B": ("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
    "C": ("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
    "D": ("11100", "10010", "10001", "10001", "10001", "10010", "11100"),
    "E": ("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
    "F": ("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
    "G": ("01110", "10001", "10000", "10111", "10001", "10001", "01111"),
    "H": ("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
    "I": ("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
    "J": ("00111", "00010", "00010", "00010", "10010", "10010", "01100"),
    "K": ("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
    "L": ("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
    "M": ("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
    "N": ("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
    "O": ("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
    "P": ("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
    "Q": ("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
    "R": ("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
    "S": ("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
    "T": ("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
    "U": ("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
    "V": ("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
    "W": ("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
    "X": ("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
    "Y": ("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
    "Z": ("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
}

PANELS = [
    ("02_month_view.png", "1. MONTH VIEW (LIGHT)", "TILE ICONS - TODAY - REMINDER SUMMARY"),
    ("04_festivals_view.png", "2. FESTIVALS LIST (LIGHT)", "84 UNIQUE VECTOR ARTWORKS"),
    ("04b_viratham_list_view.png", "3. VIRATHAM LIST (LIGHT)", "PRADOSHAM - POURNAMI - EKADASHI"),
    ("04c_occasion_detail_dialog.png", "4. VIRATHAM TYPE DETAIL", "ALL + PER-DATE TOGGLES, TONE & NOTES"),
    ("05_reminders_view.png", "5. REMINDERS (LIGHT)", "AMAVASAI - POURNAMI - EKADASHI"),
    ("10_day_view.png", "6. DAY VIEW (LIGHT)", "VAIKUNTA EKADASHI SPECIAL + PANCHANGAM"),
    ("14_dark_theme_month.png", "7. MONTH VIEW (DARK FOREST)", "HIGH CONTRAST NIGHT HERITAGE PALETTE"),
    ("15_dark_theme_festivals.png", "8. FESTIVALS (DARK FOREST)", "SOFT CREAM/GOLD BACKING HALO"),
]


def decode_png_rgba(path: str) -> tuple[int, int, bytearray]:
    data = Path(path).read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"Not a PNG: {path}")
    pos = 8
    idat = bytearray()
    w = h = ct = 0
    while pos < len(data):
        ln = struct.unpack(">I", data[pos : pos + 4])[0]
        ctype = data[pos + 4 : pos + 8]
        chunk = data[pos + 8 : pos + 8 + ln]
        if ctype == b"IHDR":
            w, h, bd, ct = struct.unpack(">IIBB", chunk[:10])
            if bd != 8 or ct not in (2, 6):
                raise ValueError(f"Unsupported PNG format {path}: bd={bd} ct={ct}")
        elif ctype == b"IDAT":
            idat.extend(chunk)
        elif ctype == b"IEND":
            break
        pos += 12 + ln

    bpp = 4 if ct == 6 else 3
    raw = zlib.decompress(bytes(idat))
    rb = w * bpp
    stride = rb + 1
    out = bytearray(h * rb)
    empty = bytes(rb)
    for y in range(h):
        rs = y * stride
        ft = raw[rs]
        row = bytearray(raw[rs + 1 : rs + 1 + rb])
        prev = out[(y - 1) * rb : y * rb] if y > 0 else empty
        if ft == 1:
            for i in range(bpp, rb):
                row[i] = (row[i] + row[i - bpp]) & 0xFF
        elif ft == 2:
            for i in range(rb):
                row[i] = (row[i] + prev[i]) & 0xFF
        elif ft == 3:
            for i in range(bpp):
                row[i] = (row[i] + (prev[i] >> 1)) & 0xFF
            for i in range(bpp, rb):
                row[i] = (row[i] + ((row[i - bpp] + prev[i]) >> 1)) & 0xFF
        elif ft == 4:
            for i in range(bpp):
                row[i] = (row[i] + prev[i]) & 0xFF
            for i in range(bpp, rb):
                a, b, c = row[i - bpp], prev[i], prev[i - bpp]
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                row[i] = (row[i] + pr) & 0xFF
        out[y * rb : (y + 1) * rb] = row

    if bpp == 3:
        rgba = bytearray(w * h * 4)
        rgba[0::4] = out[0::3]
        rgba[1::4] = out[1::3]
        rgba[2::4] = out[2::3]
        rgba[3::4] = b"\xff" * (w * h)
        return w, h, rgba
    return w, h, out


def encode_png_rgba(w: int, h: int, buf: bytearray, out_path: Path) -> None:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", zlib.crc32(ctype + data) & 0xFFFFFFFF)

    rb = w * 4
    raw = bytearray(h * (rb + 1))
    for y in range(h):
        dst_off = y * (rb + 1)
        raw[dst_off] = 0
        raw[dst_off + 1 : dst_off + 1 + rb] = buf[y * rb : (y + 1) * rb]

    compressed = zlib.compress(bytes(raw), level=6)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    with out_path.open("wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", compressed))
        f.write(chunk(b"IEND", b""))


def fill_rect(buf: bytearray, cw: int, ch: int, x0: int, y0: int, w: int, h: int, rgba: bytes) -> None:
    x1 = max(0, min(cw, x0 + w))
    x0 = max(0, x0)
    y1 = max(0, min(ch, y0 + h))
    y0 = max(0, y0)
    if x1 <= x0 or y1 <= y0:
        return
    row_bytes = rgba * (x1 - x0)
    stride = cw * 4
    for y in range(y0, y1):
        off = y * stride + x0 * 4
        buf[off : off + (x1 - x0) * 4] = row_bytes


def draw_border(buf: bytearray, cw: int, ch: int, x0: int, y0: int, w: int, h: int, t: int, rgba: bytes) -> None:
    fill_rect(buf, cw, ch, x0, y0, w, t, rgba)
    fill_rect(buf, cw, ch, x0, y0 + h - t, w, t, rgba)
    fill_rect(buf, cw, ch, x0, y0, t, h, rgba)
    fill_rect(buf, cw, ch, x0 + w - t, y0, t, h, rgba)


def draw_text(buf: bytearray, cw: int, ch: int, x: int, y: int, text: str, scale: int, rgba: bytes) -> None:
    cx = x
    for ch_char in text.upper():
        glyph = FONT_5X7.get(ch_char, FONT_5X7[" "])
        for row_idx, row_bits in enumerate(glyph):
            for col_idx, bit in enumerate(row_bits):
                if bit == "1":
                    fill_rect(buf, cw, ch, cx + col_idx * scale, y + row_idx * scale, scale, scale, rgba)
        cx += 6 * scale


def measure_text(text: str, scale: int) -> int:
    return max(0, (len(text) * 6 - 1) * scale)


def build_contact_sheet(shots_dir: Path, out_file: Path, commit_sha: str) -> None:
    panel_paths = [str(shots_dir / name) for name, _, _ in PANELS]
    for p in panel_paths:
        if not Path(p).exists():
            raise FileNotFoundError(f"Missing required screenshot: {p}")

    with concurrent.futures.ProcessPoolExecutor() as pool:
        decoded = list(pool.map(decode_png_rgba, panel_paths))

    sw, sh = decoded[0][0], decoded[0][1]
    cols, rows = 4, 2
    outer_pad = 72
    col_gap = 56
    row_gap = 72
    header_h = 220
    footer_h = 90
    card_pad = 16
    card_title_h = 122

    card_w = sw + 2 * card_pad
    card_h = sh + 2 * card_pad + card_title_h
    canvas_w = outer_pad * 2 + cols * card_w + (cols - 1) * col_gap
    canvas_h = header_h + rows * card_h + (rows - 1) * row_gap + outer_pad + footer_h

    emerald_bg = bytes((12, 46, 30, 255))
    emerald_top = bytes((9, 36, 23, 255))
    gold_main = bytes((212, 175, 55, 255))
    gold_bright = bytes((245, 206, 91, 255))
    cream_card = bytes((250, 244, 230, 255))
    dark_card = bytes((18, 56, 38, 255))
    ink_dark = bytes((28, 36, 24, 255))
    ink_muted = bytes((92, 82, 56, 255))
    cream_text = bytes((250, 244, 230, 255))

    canvas = bytearray(emerald_bg * (canvas_w * canvas_h))

    # Header band and outer heritage double frame
    fill_rect(canvas, canvas_w, canvas_h, 0, 0, canvas_w, header_h - 18, emerald_top)
    fill_rect(canvas, canvas_w, canvas_h, 40, header_h - 22, canvas_w - 80, 4, gold_main)
    draw_border(canvas, canvas_w, canvas_h, 20, 20, canvas_w - 40, canvas_h - 40, 5, gold_main)
    draw_border(canvas, canvas_w, canvas_h, 32, 32, canvas_w - 64, canvas_h - 64, 2, gold_bright)

    title = "YAAZH - OCCASION ARTWORK REDESIGN CONTACT SHEET"
    subtitle = f"RELEASE APK EMULATOR VERIFICATION | COMMIT {commit_sha.upper()} | 84 VECTOR PAIRS (LIGHT + DARK FOREST)"
    tw = measure_text(title, 8)
    sw_txt = measure_text(subtitle, 4)
    draw_text(canvas, canvas_w, canvas_h, (canvas_w - tw) // 2, 62, title, 8, gold_bright)
    draw_text(canvas, canvas_w, canvas_h, (canvas_w - sw_txt) // 2, 138, subtitle, 4, cream_text)

    for idx, ((_, label, sublabel), (iw, ih, rgba)) in enumerate(zip(PANELS, decoded)):
        r = idx // cols
        c = idx % cols
        cx = outer_pad + c * (card_w + col_gap)
        cy = header_h + r * (card_h + row_gap)
        is_dark_panel = "DARK FOREST" in label
        card_fill = dark_card if is_dark_panel else cream_card
        title_col = gold_bright if is_dark_panel else ink_dark
        sub_col = cream_text if is_dark_panel else ink_muted

        fill_rect(canvas, canvas_w, canvas_h, cx, cy, card_w, card_h, card_fill)
        draw_border(canvas, canvas_w, canvas_h, cx, cy, card_w, card_h, 4, gold_main)

        draw_text(canvas, canvas_w, canvas_h, cx + 28, cy + 26, label, 6, title_col)
        draw_text(canvas, canvas_w, canvas_h, cx + 28, cy + 80, sublabel, 3, sub_col)

        sx = cx + card_pad
        sy = cy + card_title_h
        row_bytes = iw * 4
        canvas_stride = canvas_w * 4
        for y in range(ih):
            src_off = y * row_bytes
            dst_off = (sy + y) * canvas_stride + sx * 4
            canvas[dst_off : dst_off + row_bytes] = rgba[src_off : src_off + row_bytes]

        draw_border(canvas, canvas_w, canvas_h, sx - 2, sy - 2, iw + 4, ih + 4, 2, gold_main)

    footer = "COM.YAAZH.CALENDAR | FOSS RELEASE APK (API 34 EMULATOR) | LIGHT & DARK FOREST VERIFIED"
    fw = measure_text(footer, 4)
    draw_text(canvas, canvas_w, canvas_h, (canvas_w - fw) // 2, canvas_h - 68, footer, 4, gold_bright)

    out_file.parent.mkdir(parents=True, exist_ok=True)
    encode_png_rgba(canvas_w, canvas_h, canvas, out_file)
    print(f"Generated contact sheet {out_file} ({canvas_w}x{canvas_h}, {out_file.stat().st_size} bytes)")


def resolve_commit_sha() -> str:
    env_sha = os.environ.get("GITHUB_SHA", "")
    if env_sha:
        return env_sha[:9]
    try:
        return subprocess.check_output(["git", "rev-parse", "--short=9", "HEAD"], text=True).strip()
    except Exception:
        return "UNKNOWN"


if __name__ == "__main__":
    shots = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("screenshots")
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else shots / "yaazh_occasion_contact_sheet.png"
    sha = sys.argv[3] if len(sys.argv) > 3 else resolve_commit_sha()
    build_contact_sheet(shots, out, sha)
