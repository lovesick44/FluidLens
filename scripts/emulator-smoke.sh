#!/usr/bin/env bash
# Emulator smoke test: launches every screen of FluidLens on a booted emulator, captures
# screenshots, exercises the main gestures, and fails on a crash (FATAL EXCEPTION / dead process).
set -u
PKG=com.lovesick44.fluidlens
APK=app/build/outputs/apk/debug/app-debug.apk
OUT=smoke-out
mkdir -p "$OUT/screens"

# Keep the emulator's own launcher ANR/crash popups out of the screenshots.
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1
adb shell settings put secure show_first_crash_dialog 0 >/dev/null 2>&1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
adb shell wm size > "$OUT/wm-size.txt" 2>&1
adb shell wm density >> "$OUT/wm-size.txt" 2>&1
adb install -r "$APK" > "$OUT/install.txt" 2>&1 || { echo "INSTALL FAILED"; cat "$OUT/install.txt"; exit 1; }
echo "installed"

shot() { adb exec-out screencap -p > "$OUT/screens/$1.png" 2>/dev/null; echo "shot $1"; }
logs() { adb logcat -d -v threadtime > "$OUT/logcat-$1.txt" 2>&1; adb logcat -c 2>/dev/null; }
launch() {
  adb logcat -c 2>/dev/null
  adb shell am force-stop "$PKG" 2>/dev/null
  adb shell am start -W -n "$PKG/.MainActivity" --es screen "$1" > "$OUT/launch-$1.txt" 2>&1
  sleep 6
}

crash=0
for s in timeline albums search settings detail; do
  launch "$s"
  shot "$s"
  sleep 2
  shot "$s-b"
  logs "$s"
  if ! adb shell pidof "$PKG" >/dev/null 2>&1; then
    echo "CRASH: process not running on $s"
    crash=1
  fi
done

# Gestures: detail sheet pour-up, timeline scrubber drag, search typing, albums long-press.
launch detail
adb shell input swipe 540 1700 540 800 300 2>/dev/null
sleep 3
shot detail-sheet
logs detail-sheet

launch timeline
adb shell input swipe 1060 1300 1060 600 500 2>/dev/null
sleep 3
shot timeline-scrub
logs timeline-scrub

launch search
adb shell input tap 540 190 2>/dev/null
sleep 1
adb shell input text "co" 2>/dev/null
sleep 3
shot search-typed
logs search-typed

launch albums
adb shell input swipe 270 900 270 900 900 2>/dev/null
sleep 3
shot albums-longpress
logs albums-longpress
if ! adb shell pidof "$PKG" >/dev/null 2>&1; then
  echo "CRASH: process not running after gestures"
  crash=1
fi

if grep -l "FATAL EXCEPTION" "$OUT"/logcat-*.txt >/dev/null 2>&1; then
  echo "FATAL EXCEPTION found:"
  grep -h -A 12 "FATAL EXCEPTION" "$OUT"/logcat-*.txt | head -60
  crash=1
fi
grep -h -i -E "RuntimeShader|AGSL|RenderEffect|Skia|shader" "$OUT"/logcat-*.txt 2>/dev/null | sort | uniq -c | sort -rn | head -25 > "$OUT/shader-notes.txt" 2>/dev/null
echo "--- shader notes ---"
cat "$OUT/shader-notes.txt" 2>/dev/null
ls -la "$OUT/screens"
exit $crash
