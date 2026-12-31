#!/usr/bin/env bash
# Emulator smoke test: launches every screen of FluidLens on a booted emulator, captures
# screenshots, exercises the main gestures, and fails on a crash (FATAL EXCEPTION / dead process).
# Every adb call is wrapped in a timeout so a wedged emulator fails fast instead of hanging.
set -u
PKG=com.lovesick44.fluidlens
LAUNCHER=com.google.android.apps.nexuslauncher
APK=app/build/outputs/apk/debug/app-debug.apk
OUT=smoke-out
mkdir -p "$OUT/screens"
step() { echo "[$(date +%T)] $*"; }
shot() {
  timeout 60 adb exec-out screencap -p > "$OUT/screens/$1.png" 2>/dev/null
  step "shot $1 -> $(stat -c%s "$OUT/screens/$1.png" 2>/dev/null || echo 0) bytes"
}
logs() {
  timeout 60 adb logcat -d -v threadtime > "$OUT/logcat-$1.txt" 2>&1
  timeout 20 adb logcat -c >/dev/null 2>&1
  step "logs $1"
}
quiet() {
  # Keep the emulator's own launcher ANR popups out of the screenshots: the launcher is slow on
  # SwiftShader and is never needed by this test.
  timeout 20 adb shell am force-stop "$LAUNCHER" >/dev/null 2>&1
  timeout 20 adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1
  timeout 15 adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
}
launch() {
  timeout 20 adb logcat -c >/dev/null 2>&1
  quiet
  timeout 30 adb shell am force-stop "$PKG" >/dev/null 2>&1
  timeout 60 adb shell am start -W -n "$PKG/.MainActivity" --es screen "$1" > "$OUT/launch-$1.txt" 2>&1
  # Wait until the app has actually drawn frames (software-GPU emulator can be slow to first frame).
  local n=0 fr=0
  while [ "$n" -lt 30 ]; do
    fr=$(timeout 15 adb shell dumpsys gfxinfo "$PKG" 2>/dev/null | grep -m1 'Total frames rendered' | awk '{print $NF}')
    case "$fr" in ''|*[!0-9]*) fr=0 ;; esac
    if [ "$fr" -ge 8 ]; then break; fi
    sleep 1
    n=$((n+1))
  done
  step "launched $1 (frames=$fr, waited ${n}s)"
  sleep 2
  quiet
}

step "start"
quiet
timeout 30 adb shell wm size > "$OUT/wm-size.txt" 2>&1
timeout 30 adb shell wm density >> "$OUT/wm-size.txt" 2>&1
timeout 180 adb install -r "$APK" > "$OUT/install.txt" 2>&1 || { echo "INSTALL FAILED"; cat "$OUT/install.txt"; exit 1; }
step "installed"

crash=0
for s in timeline albums search settings detail; do
  launch "$s"
  shot "$s"
  sleep 2
  shot "$s-b"
  logs "$s"
  if ! timeout 20 adb shell pidof "$PKG" >/dev/null 2>&1; then
    echo "CRASH: process not running on $s"
    crash=1
  fi
done

# Gestures. Swipes run in the background so the screenshot is taken while the finger is still down
# (scrubber bubble / selection bead only exist mid-gesture).
launch detail
timeout 30 adb shell input swipe 540 1700 540 800 400 >/dev/null 2>&1
sleep 3
shot detail-sheet
logs detail-sheet

launch timeline
(timeout 30 adb shell input swipe 1060 1500 1060 500 3000 >/dev/null 2>&1 &)
sleep 1.8
shot timeline-scrub
sleep 3
logs timeline-scrub

launch search
timeout 30 adb shell input tap 540 190 >/dev/null 2>&1
sleep 1
timeout 30 adb shell input text "co" >/dev/null 2>&1
sleep 3
shot search-typed
logs search-typed

launch albums
(timeout 30 adb shell input swipe 270 900 270 900 3000 >/dev/null 2>&1 &)
sleep 1.6
shot albums-longpress
sleep 3
logs albums-longpress
if ! timeout 20 adb shell pidof "$PKG" >/dev/null 2>&1; then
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
step "done crash=$crash"
exit $crash
