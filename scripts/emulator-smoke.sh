#!/usr/bin/env bash
set -euo pipefail
mkdir -p test-reports
adb logcat -c
trap 'adb logcat -d -v threadtime > test-reports/logcat.txt; adb logcat -b crash -d > test-reports/crash.txt' EXIT
./gradlew installDebug --stacktrace
adb shell am start -W -n ir.renpy.tool/.MainActivity | tee test-reports/launch.txt
sleep 8
adb shell pidof ir.renpy.tool | tee test-reports/pid.txt
./gradlew connectedDebugAndroidTest --stacktrace
# Instrumentation starts Python and imports bridge/unrpyc, not merely the UI.
adb logcat -b crash -d > test-reports/crash.txt
if grep -q 'FATAL EXCEPTION' test-reports/crash.txt; then
  echo 'Fatal Android crash detected'; exit 1
fi
