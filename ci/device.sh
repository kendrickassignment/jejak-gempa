#!/usr/bin/env bash
set -euo pipefail

mkdir -p evidence
adb install-multiple -r -t app/build/outputs/apk/debug/app-debug.apk favorite/build/outputs/apk/debug/favorite-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell wm size 1080x2424
adb shell wm density 420

collect() {
    adb logcat -d -s AndroidRuntime:E LeakCanary:D TestRunner:I > evidence/runtime.log || true
    for screen in recovery home landscape detail favorite night; do
        adb exec-out run-as id.jejakgempa cat "cache/$screen.png" > "evidence/$screen.png" || true
    done
}
trap collect EXIT
adb shell am instrument -w -r id.jejakgempa.test/androidx.test.runner.AndroidJUnitRunner | tee evidence/instrumentation.txt
grep -Eq 'OK \([1-9][0-9]* tests?\)' evidence/instrumentation.txt
