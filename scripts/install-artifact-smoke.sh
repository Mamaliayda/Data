#!/usr/bin/env bash
set -euo pipefail
mkdir -p test-reports
adb logcat -c
trap 'adb logcat -d -v threadtime > test-reports/logcat.txt; adb logcat -b crash -d > test-reports/crash.txt' EXIT
adb shell getprop ro.build.version.sdk | tee test-reports/device-api.txt
adb shell getprop ro.product.cpu.abilist | tee test-reports/device-abis.txt
adb shell getconf PAGE_SIZE | tee test-reports/page-size.txt
# Install the downloaded artifact, NOT a fresh build signed in this job.
sha256sum downloaded-apk/app-debug.apk | tee test-reports/installed-apk-sha256.txt
adb install --no-streaming downloaded-apk/app-debug.apk 2>&1 | tee test-reports/install.txt
grep -q '^Success' test-reports/install.txt
adb shell am start -W -n ir.renpy.tool/.MainActivity | tee test-reports/launch.txt
sleep 8
adb shell pidof ir.renpy.tool | tee test-reports/pid.txt
adb shell dumpsys package ir.renpy.tool > test-reports/package.txt
adb logcat -b crash -d > test-reports/crash.txt
if grep -q 'FATAL EXCEPTION' test-reports/crash.txt; then exit 1; fi
# Installation/launch receipt is emitted to API-readable annotations too.
echo "::notice::Downloaded APK installed and launched on Android API $1; $(cat test-reports/installed-apk-sha256.txt)"
# Existing bridge instrumentation builds its own debug APK, so keep its result
# separate from the already recorded downloaded-artifact installation evidence.
if [ "$1" = 30 ]; then
  adb uninstall ir.renpy.tool
  ./gradlew connectedDebugAndroidTest --stacktrace
fi
