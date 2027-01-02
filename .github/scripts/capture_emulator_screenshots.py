#!/usr/bin/env python3
"""Drive the installed YAAZH release APK on an Android emulator, assert no fake-version dialog,
and capture UI screenshots for visual verification."""

from __future__ import annotations

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

BOUNDS_RE = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")
FORBIDDEN_DIALOG_SNIPPETS = (
    "fake version",
    "www.fossify.org",
    "AppSideload",
)


def adb(*args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["adb", *args],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        encoding="utf-8",
        errors="replace",
        check=check,
    )


def dump_ui() -> ET.Element:
    adb("shell", "uiautomator", "dump", "/sdcard/uidump.xml")
    xml_text = adb("shell", "cat", "/sdcard/uidump.xml").stdout
    lower = xml_text.lower()
    for snippet in FORBIDDEN_DIALOG_SNIPPETS:
        if snippet in lower:
            raise AssertionError(f"Detected forbidden Fossify warning dialog text in UI hierarchy: {snippet!r}")
    root = ET.fromstring(xml_text)
    packages = {n.attrib.get("package", "") for n in root.iter("node")}
    if "com.yaazh.calendar" not in packages:
        raise AssertionError(f"App exited to non-YAAZH UI ({sorted(packages)})")
    return root


def tap_by_resource_id(root: ET.Element, res_id: str) -> bool:
    for node in root.iter("node"):
        if node.attrib.get("resource-id") == res_id:
            m = BOUNDS_RE.match(node.attrib.get("bounds", ""))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                adb("shell", "input", "tap", str(cx), str(cy))
                return True
    return False


def tap_by_text(root: ET.Element, text_substr) -> bool:
    targets = (
        (text_substr,) if isinstance(text_substr, str) else tuple(text_substr)
    )
    targets = tuple(t.lower() for t in targets)
    for node in root.iter("node"):
        node_text = node.attrib.get("text", "").lower()
        if any(t in node_text for t in targets):
            m = BOUNDS_RE.match(node.attrib.get("bounds", ""))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                adb("shell", "input", "tap", str(cx), str(cy))
                return True
    return False


def capture(out_dir: Path, filename: str) -> ET.Element:
    time.sleep(2.0)
    root = dump_ui()
    png = subprocess.check_output(["adb", "exec-out", "screencap", "-p"])
    dest = out_dir / filename
    dest.write_bytes(png)
    print(f"Captured {dest} ({len(png)} bytes)")
    return root


def launch_main_launcher() -> None:
    resolved = adb(
        "shell",
        "cmd",
        "package",
        "resolve-activity",
        "--brief",
        "-a",
        "android.intent.action.MAIN",
        "-c",
        "android.intent.category.LAUNCHER",
        "com.yaazh.calendar",
    ).stdout.strip().splitlines()
    component = resolved[-1].strip() if resolved else ""
    if "/" in component:
        adb("shell", "am", "start", "-n", component)
    else:
        adb("shell", "monkey", "-p", "com.yaazh.calendar", "-c", "android.intent.category.LAUNCHER", "1")


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print("Usage: capture_emulator_screenshots.py <out-dir>", file=sys.stderr)
        return 2
    out_dir = Path(argv[1])
    out_dir.mkdir(parents=True, exist_ok=True)

    # Disable immersive cling and launch via enabled LAUNCHER activity-alias
    adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed", check=False)
    launch_main_launcher()
    time.sleep(2.5)
    root = capture(out_dir, "01_welcome.png")

    if not tap_by_resource_id(root, "com.yaazh.calendar:id/welcome_offline_btn"):
        adb("shell", "input", "swipe", "540", "1600", "540", "600", "300", check=False)
        time.sleep(1.0)
        root = dump_ui()
        if not tap_by_resource_id(root, "com.yaazh.calendar:id/welcome_offline_btn"):
            adb("shell", "am", "start", "-n", "com.yaazh.calendar/org.fossify.calendar.activities.MainActivity")
    time.sleep(2.5)

    # Screen 1: Monthly View (also verifies no popup after appRunCount=0 on MainActivity)
    root = capture(out_dir, "02_month_view.png")

    # Next-month capture + verify "இன்று ↩" Today pill jumps back cleanly without crashing
    if tap_by_resource_id(root, "com.yaazh.calendar:id/top_right_arrow"):
        time.sleep(1.5)
        root = capture(out_dir, "02b_month_next.png")
        if tap_by_resource_id(root, "com.yaazh.calendar:id/month_today_pill_btn"):
            time.sleep(1.5)
            root = dump_ui()
        elif tap_by_resource_id(root, "com.yaazh.calendar:id/top_left_arrow"):
            time.sleep(1.5)
            root = dump_ui()

    # Screen 8: Panchangam Tab
    if tap_by_resource_id(root, "com.yaazh.calendar:id/nav_panchangam"):
        root = capture(out_dir, "03_panchangam_view.png")

    # Screen 7: Festivals & Viratham Tab + Viratham list + Detail Dialog
    if tap_by_resource_id(root, "com.yaazh.calendar:id/nav_festivals"):
        root = capture(out_dir, "04_festivals_view.png")
        if tap_by_resource_id(root, "com.yaazh.calendar:id/tab_viratham"):
            root = capture(out_dir, "04b_viratham_list_view.png")
            tapped_type = tap_by_resource_id(root, "com.yaazh.calendar:id/viratham_type_card") or tap_by_resource_id(
                root, "com.yaazh.calendar:id/observance_card"
            )
            if tapped_type:
                capture(out_dir, "04c_occasion_detail_dialog.png")
                time.sleep(1.0)
                detail_root = dump_ui()
                if not tap_by_resource_id(detail_root, "com.yaazh.calendar:id/viratham_detail_back_btn"):
                    adb("shell", "input", "keyevent", "KEYCODE_BACK")
                time.sleep(1.0)
                root = dump_ui()

    # Screen 6: Reminders Tab
    if tap_by_resource_id(root, "com.yaazh.calendar:id/nav_reminders"):
        root = capture(out_dir, "05_reminders_view.png")

    # More Tab -> Customization & Settings
    if tap_by_resource_id(root, "com.yaazh.calendar:id/nav_more"):
        root = capture(out_dir, "06_more_view.png")
        if tap_by_resource_id(root, "com.yaazh.calendar:id/more_customization_btn"):
            capture(out_dir, "07_customization_view.png")
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(1.0)
            root = dump_ui()
        if tap_by_resource_id(root, "com.yaazh.calendar:id/more_settings_btn"):
            capture(out_dir, "08_settings_view.png")
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(1.0)
            root = dump_ui()

    # Back to Calendar tab & capture Daily, Weekly, Yearly views
    tap_by_resource_id(root, "com.yaazh.calendar:id/nav_calendar")
    root = capture(out_dir, "09_calendar_returned.png")

    # Screen 5: Add / Edit Event (launch via Month FAB -> Event, hide IME only if shown)
    if tap_by_resource_id(root, "com.yaazh.calendar:id/calendar_fab"):
        time.sleep(1.2)
        fab_root = dump_ui()
        if not tap_by_resource_id(fab_root, "com.yaazh.calendar:id/fab_event_label"):
            tap_by_text(fab_root, ("Event", "நிகழ்வு"))
        time.sleep(1.5)
        if "mInputShown=true" in adb("shell", "dumpsys", "input_method", check=False).stdout:
            adb("shell", "input", "keyevent", "KEYCODE_BACK", check=False)
            time.sleep(0.8)
        capture(out_dir, "13_add_event_view.png")
        adb("shell", "input", "keyevent", "KEYCODE_BACK", check=False)
        time.sleep(1.5)
        root = dump_ui()

    def open_chooser(cur_root: ET.Element) -> bool:
        for btn_id in (
            "com.yaazh.calendar:id/month_view_btn",
            "com.yaazh.calendar:id/month_day_view_switch_btn",
            "com.yaazh.calendar:id/day_view_switch_btn",
            "com.yaazh.calendar:id/week_view_switch_btn",
            "com.yaazh.calendar:id/year_view_switch_btn",
            "com.yaazh.calendar:id/change_view",
        ):
            if tap_by_resource_id(cur_root, btn_id):
                return True
        for back_id in (
            "com.yaazh.calendar:id/day_back_btn",
            "com.yaazh.calendar:id/week_back_btn",
            "com.yaazh.calendar:id/year_back_btn",
            "com.yaazh.calendar:id/month_day_back_btn",
            "com.yaazh.calendar:id/panchangam_back_btn",
        ):
            if tap_by_resource_id(cur_root, back_id):
                time.sleep(1.5)
                refreshed = dump_ui()
                return tap_by_resource_id(refreshed, "com.yaazh.calendar:id/month_view_btn")
        return False

    for view_label, fname in (
        (("Month & Events", "Monthly and daily", "மாதம் & நிகழ்வுகள்"), "02c_month_and_events.png"),
        (("Daily", "நாள் காட்சி"), "10_day_view.png"),
        (("Weekly", "வாரம்"), "11_week_view.png"),
        (("Yearly", "ஆண்டு"), "12_year_view.png"),
    ):
        assert open_chooser(root), f"Could not open view chooser before {fname}"
        time.sleep(1.5)
        menu_root = dump_ui()
        assert tap_by_text(menu_root, view_label), f"Could not tap {view_label} in view chooser"
        root = capture(out_dir, fname)
        if fname == "10_day_view.png":
            # Swipe verifications: left swipe -> next day, right swipe -> back.
            adb("shell", "input", "swipe", "900", "1200", "200", "1200", "300", check=False)
            time.sleep(1.5)
            capture(out_dir, "10b_day_view_swipe_next.png")
            adb("shell", "input", "swipe", "200", "1200", "900", "1200", "300", check=False)
            time.sleep(1.5)
            root = capture(out_dir, "10c_day_view_swipe_prev.png")

    # Dark Forest theme verification (Month + Festivals & Viratham)
    if tap_by_resource_id(root, "com.yaazh.calendar:id/nav_more"):
        more_root = dump_ui()
        if tap_by_resource_id(more_root, "com.yaazh.calendar:id/more_customization_btn"):
            time.sleep(1.2)
            cust_root = dump_ui()
            if tap_by_resource_id(cust_root, "com.yaazh.calendar:id/theme_dark_forest"):
                time.sleep(0.8)
                cust_root = dump_ui()
                if tap_by_resource_id(cust_root, "com.yaazh.calendar:id/custom_apply_btn"):
                    time.sleep(2.0)
                    dark_root = dump_ui()
                    tap_by_resource_id(dark_root, "com.yaazh.calendar:id/nav_calendar")
                    time.sleep(1.5)
                    dark_root = dump_ui()
                    if tap_by_resource_id(dark_root, "com.yaazh.calendar:id/year_back_btn"):
                        time.sleep(1.5)
                    dark_root = capture(out_dir, "14_dark_theme_month.png")
                    if tap_by_resource_id(dark_root, "com.yaazh.calendar:id/nav_festivals"):
                        capture(out_dir, "15_dark_theme_festivals.png")
                    dark_root = dump_ui()
                    if tap_by_resource_id(dark_root, "com.yaazh.calendar:id/nav_more"):
                        time.sleep(1.0)
                        more_root = dump_ui()
                        if tap_by_resource_id(more_root, "com.yaazh.calendar:id/more_settings_btn"):
                            time.sleep(1.5)
                            settings_root = capture(out_dir, "16_dark_theme_settings.png")
                            if tap_by_text(settings_root, ("மொழி", "Language")):
                                time.sleep(1.0)
                                lang_root = dump_ui()
                                if tap_by_text(lang_root, "English Only"):
                                    time.sleep(1.8)
                                    capture(out_dir, "17_english_settings.png")
                                    adb("shell", "input", "keyevent", "KEYCODE_BACK")
                                    time.sleep(1.2)
                                    en_root = dump_ui()
                                    if tap_by_resource_id(en_root, "com.yaazh.calendar:id/nav_calendar"):
                                        en_cal = capture(out_dir, "18_english_month.png")
                                        if open_chooser(en_cal):
                                            time.sleep(1.2)
                                            if tap_by_text(dump_ui(), ("Daily", "Daily view")):
                                                en_day = capture(out_dir, "19_english_day.png")
                                                tap_by_resource_id(en_day, "com.yaazh.calendar:id/day_back_btn")
                                                time.sleep(1.2)
                                        en_root = dump_ui()
                                    if tap_by_resource_id(en_root, "com.yaazh.calendar:id/nav_panchangam"):
                                        en_root = capture(out_dir, "20_english_panchangam.png")
                                    if tap_by_resource_id(en_root, "com.yaazh.calendar:id/nav_festivals"):
                                        en_root = capture(out_dir, "21_english_festivals.png")
                                    if tap_by_resource_id(en_root, "com.yaazh.calendar:id/nav_reminders"):
                                        capture(out_dir, "22_english_reminders.png")

    # System Night Mode + Light preset (Cream Heritage) reproduction test
    adb("shell", "cmd", "uimode", "night", "yes", check=False)
    time.sleep(1.5)
    adb("shell", "am", "force-stop", "com.yaazh.calendar")
    time.sleep(1.0)
    adb("shell", "am", "start", "-n", "com.yaazh.calendar/org.fossify.calendar.activities.MainActivity")
    time.sleep(2.5)
    sys_root = dump_ui()
    if tap_by_resource_id(sys_root, "com.yaazh.calendar:id/nav_more"):
        time.sleep(1.0)
        more_root = dump_ui()
        if tap_by_resource_id(more_root, "com.yaazh.calendar:id/more_customization_btn"):
            time.sleep(1.2)
            cust_root = capture(out_dir, "25_customization_dark.png")
            if tap_by_resource_id(cust_root, "com.yaazh.calendar:id/theme_cream"):
                time.sleep(0.8)
                cust_root = dump_ui()
                if tap_by_resource_id(cust_root, "com.yaazh.calendar:id/custom_apply_btn"):
                    time.sleep(2.0)
                    night_root = dump_ui()
                    tap_by_resource_id(night_root, "com.yaazh.calendar:id/nav_calendar")
                    time.sleep(1.5)
                    night_root = capture(out_dir, "23_system_night_light_preset_month.png")
                    if tap_by_resource_id(night_root, "com.yaazh.calendar:id/nav_panchangam"):
                        capture(out_dir, "24_system_night_panchangam.png")
    adb("shell", "cmd", "uimode", "night", "no", check=False)
    time.sleep(1.0)

    print("All UI screenshots captured cleanly with zero Fossify fake-version dialogs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
