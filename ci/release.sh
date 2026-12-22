#!/usr/bin/env bash
set -euo pipefail
# Replace only the test installation on the disposable Actions emulator.
test "$GITHUB_ACTIONS" = true
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
adb uninstall id.jejakgempa.test
adb uninstall id.jejakgempa
adb install-multiple "$RUNNER_TEMP/app.apk" "$RUNNER_TEMP/favorite.apk"
adb logcat -c
mkdir -p evidence
trap 'adb logcat -d -s AndroidRuntime:E > evidence/release-runtime.log' EXIT
# No fixtures and no existing database. Only a real pinned response can populate this UI.
for attempt in 1 2 3; do
  adb shell am start -W -S -n id.jejakgempa/.MainActivity
  for poll in {1..10}; do
    sleep 2
    adb shell uiautomator dump /sdcard/release.xml >/dev/null || continue
    adb exec-out cat /sdcard/release.xml > evidence/release.xml
    if grep -Eq 'text="[1-9][0-9]* laporan"' evidence/release.xml &&
       grep -Fq 'text="Sinkron ' evidence/release.xml &&
       grep -Fq 'content-desc="Magnitudo ' evidence/release.xml; then
      adb exec-out screencap -p > evidence/release.png
      echo "Pinned BMKG reports rendered by R8 release on attempt $attempt" | tee evidence/release.txt
      exit 0
    fi
    if grep -q 'FATAL EXCEPTION' <(adb logcat -d -s AndroidRuntime:E); then exit 1; fi
    if grep -q 'Gagal memperbarui' evidence/release.xml; then break; fi
  done
done
echo "::error::Optimized application did not display live BMKG reports"
exit 1
