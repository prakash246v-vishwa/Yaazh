#!/usr/bin/env bash
set -euo pipefail

BUILD_TOOLS=$(ls -d "${ANDROID_HOME}/build-tools"/* | sort -V | tail -n 1)
RAW_APK=$(ls release-apk/*.apk | head -n 1)
TEMP_APK="${RUNNER_TEMP}/yaazh-emulator-test.apk"
TEMP_KS="${RUNNER_TEMP}/ephemeral-emulator.p12"

cp "$RAW_APK" "$TEMP_APK"
rm -f "$TEMP_KS"
keytool -genkeypair -storetype PKCS12 -keystore "$TEMP_KS" \
  -storepass emulator-test -keypass emulator-test -alias test \
  -keyalg RSA -keysize 2048 -validity 2 -dname "CN=Emulator Test, O=YAAZH, C=IN"
"${BUILD_TOOLS}/apksigner" sign --ks "$TEMP_KS" --ks-pass pass:emulator-test "$TEMP_APK"

adb wait-for-device
adb install -r -g "$TEMP_APK"
adb logcat -c || true

set +e
python3 .github/scripts/capture_emulator_screenshots.py screenshots
SCRIPT_RC=$?
set -e

if [[ $SCRIPT_RC -ne 0 ]]; then
  echo "=== ANDROID CRASH / RUNTIME LOGS ==="
  adb logcat -d -b crash -v time || true
  adb logcat -d AndroidRuntime:E *:S || true
  exit $SCRIPT_RC
fi

python3 .github/scripts/build_contact_sheet.py screenshots screenshots/yaazh_occasion_contact_sheet.png "${GITHUB_SHA:-$(git rev-parse --short=9 HEAD)}"

# Grant widget bind permission so AppWidgetHost binds all YAAZH widgets on the emulator.
adb shell appwidget grantbind --package com.yaazh.calendar --user 0 || true
adb shell appwidget grantbind --package com.yaazh.calendar.debug --user 0 || true

# AUD-11: run instrumentation tests while the emulator introduced by this job is still up.
# Foss flavor is the primary instrumentation flavor (Gplay is compile/JVM-verified in the
# build job); connected test failures fail this job and upload reports via the workflow step.
./gradlew connectedFossDebugAndroidTest --no-daemon

# Pull any rendered widget verification PNGs into screenshots/ for visual inspection.
adb shell ls /sdcard/Android/data/com.yaazh.calendar.debug/files/widgets/ 2>/dev/null | tr -d '\r' | while IFS= read -r f; do
  if [[ -n "$f" && "$f" == *.png ]]; then
    adb pull "/sdcard/Android/data/com.yaazh.calendar.debug/files/widgets/$f" "screenshots/$f" || true
  fi
done
