#!/usr/bin/env bash
# Installs the minified release APK on the running emulator and checks that it starts and stays up.
set -euo pipefail

APP_ID=io.github.tester947.colorflow
adb uninstall "$APP_ID" >/dev/null 2>&1 || true
adb install "$1"
adb logcat -c
adb shell am start -W -n "$APP_ID/.MainActivity"
sleep 15
mkdir -p emulator
adb exec-out screencap -p > emulator/release.png
adb logcat -d > emulator/logcat.txt
if grep -A20 'FATAL EXCEPTION' emulator/logcat.txt | grep "$APP_ID"; then
    echo "::error::The release build crashed"
    grep -A40 'FATAL EXCEPTION' emulator/logcat.txt
    exit 1
fi
adb shell pidof "$APP_ID" || { echo "::error::The release build is not running"; exit 1; }
adb shell dumpsys package "$APP_ID" | grep -E 'versionCode|versionName'
echo "The release build starts"
