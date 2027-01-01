#!/usr/bin/env bash
# Emulator smoke test: launches every screen of FluidLens on a booted emulator, captures
# screenshots, exercises the main gestures, and fails on a crash (FATAL EXCEPTION / ANR / dead
# process). Every adb call is wrapped in a timeout so a wedged emulator fails fast.
set -u
PKG=com.lovesick44.fluidlens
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
  timeout 10 adb shell cat /proc/meminfo > "$OUT/meminfo-$1.txt" 2>&1
  step "logs $1"
}
quiet() {
  timeout 20 adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1
  timeout 15 adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
}
launch() {
  # If the emulator died, stop here instead of burning minutes on timeouts.
  if ! timeout 15 adb get-state >/dev/null 2>&1; then
    echo "DEVICE LOST before $1"
    crash=1
    exit 1
  fi
  timeout 20 adb logcat -c >/dev/null 2>&1
  quiet
  timeout 30 adb shell am force-stop "$PKG" >/dev/null 2>&1
  timeout 60 adb shell am start -W -n "$PKG/.MainActivity" --es screen "$1" > "$OUT/launch-$1.txt" 2>&1
  # Wait until the app has actually drawn frames (software-GPU emulator can be slow to first frame).
  local n=0 fr=0
  while [ "$n" -lt 30 ]; do
    fr=$(timeout 15 adb shell dumpsys gfxinfo "$PKG" 2>/dev/null | grep -m1 'Total frames rendered' | awk '{print $NF}')
    case "$fr" in ''|*[!0-9]*) fr=0 ;; esac
    if [ "$fr" -ge 6 ]; then break; fi
    sleep 1
    n=$((n+1))
  done
  step "launched $1 (frames=$fr, waited ${n}s)"
  sleep 2
  quiet
}
alive() {
  if ! timeout 20 adb shell pidof "$PKG" >/dev/null 2>&1; then
    echo "DEAD PROCESS after $1"
    crash=1
  fi
}

step "start"
quiet
timeout 30 adb shell wm size > "$OUT/wm-size.txt" 2>&1
timeout 30 adb shell wm density >> "$OUT/wm-size.txt" 2>&1
# Gesture coordinates are screen-relative so the script works on any AVD profile.
SIZE=$(grep -o '[0-9]\+x[0-9]\+' "$OUT/wm-size.txt" | tail -1)
SW=${SIZE%x*}; SH=${SIZE#*x}
[ -n "${SW:-}" ] && [ -n "${SH:-}" ] || { SW=720; SH=1280; }
step "screen ${SW}x${SH}"
timeout 180 adb install -r "$APK" > "$OUT/install.txt" 2>&1 || { echo "INSTALL FAILED"; cat "$OUT/install.txt"; exit 1; }
step "installed"

# Launcher: confirm the adaptive Fluid Lens icon is installed and renders (home screen + app drawer).
timeout 30 adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1
sleep 3
shot launcher-home
timeout 30 adb shell input swipe $((SW / 2)) $((SH * 82 / 100)) $((SW / 2)) $((SH * 30 / 100)) 300 >/dev/null 2>&1
sleep 2
shot launcher-apps
timeout 30 adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1
sleep 1

# Continuous logcat to a host-side file so the device's last words survive an emulator death.
(timeout 1500 adb logcat -v threadtime > "$OUT/logcat-stream.txt" 2>&1 &)

# FluidLens shows no demo photos: grant the runtime media permissions so the run lands on real
# (fixture) gallery content instead of the permission gate.
for p in READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_VISUAL_USER_SELECTED; do
  timeout 20 adb shell pm grant "$PKG" "android.permission.$p" >/dev/null 2>&1
done
# "All files access" (MANAGE_EXTERNAL_STORAGE) cannot be granted with pm grant; it is an appop.
# Grant it so real copy / move / merge on disk work in the smoke run and the permission banner stays hidden.
timeout 20 adb shell appops set --uid "$PKG" MANAGE_EXTERNAL_STORAGE allow >/dev/null 2>&1
timeout 20 adb shell appops set "$PKG" MANAGE_EXTERNAL_STORAGE allow >/dev/null 2>&1
step "granted media permissions + all files access ($(timeout 15 adb shell appops get "$PKG" MANAGE_EXTERNAL_STORAGE 2>/dev/null | tr -d '\r\n'))"

# Push the tiny synthetic fixture gallery (real JPEG/MP4 files, CI only) and wait for MediaStore to index it.
SAMPLES=scripts/smoke-samples
timeout 30 adb shell mkdir -p /sdcard/Pictures/Coastline /sdcard/Pictures/NightBloom /sdcard/Pictures/Terracotta /sdcard/Movies/Ambient >/dev/null 2>&1
for d in Coastline NightBloom Terracotta; do
  timeout 90 adb push "$SAMPLES/$d/." "/sdcard/Pictures/$d/" >/dev/null 2>&1
done
timeout 90 adb push "$SAMPLES/clips/." /sdcard/Movies/Ambient/ >/dev/null 2>&1
timeout 30 adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null 2>&1
n=0
indexed=0
while [ "$n" -lt 24 ]; do
  indexed=$(timeout 20 adb shell content query --uri content://media/external/images/media --projection _id 2>/dev/null | grep -c '_id')
  case "$indexed" in ''|*[!0-9]*) indexed=0 ;; esac
  [ "$indexed" -ge 9 ] && break
  sleep 2
  n=$((n+1))
done
step "media images indexed: $indexed (waited ${n} polls)"
vindexed=$(timeout 20 adb shell content query --uri content://media/external/video/media --projection _id 2>/dev/null | grep -c '_id')
step "media videos indexed: ${vindexed:-0}"

crash=0

# ---- Real file operations: copy, move, merge (selection bar -> round glyph buttons -> sheets) ----
# Long-press the first Pics tile to select it, then Copy (right-most round button in the top bar).
launch pics
timeout 30 adb shell input swipe $((SW * 16 / 100)) $((SH * 22 / 100)) $((SW * 16 / 100)) $((SH * 22 / 100)) 1200 >/dev/null 2>&1
sleep 2
shot pics-select
# Selection top bar, right to left: Copy (~91% across), Move (~78%), Select all (~65%); all on the
# same row as the cancel-count pill, ~8% down.
timeout 30 adb shell input tap $((SW * 91 / 100)) $((SH * 8 / 100)) >/dev/null 2>&1
sleep 2
shot pics-dest
# First destination folder row ("Movies", sorted first) sits ~42% down the screen (the sheet
# floats above the dock).
timeout 30 adb shell input tap $((SW * 50 / 100)) $((SH * 42 / 100)) >/dev/null 2>&1
sleep 1
shot pics-copied
sleep 3
step "images after copy: $(timeout 20 adb shell content query --uri content://media/external/images/media --projection _data 2>/dev/null | grep -c 'Row:')"
alive pics

# Move: select the first tile again, Move button (~78% across, ~8% down), same first destination row.
launch pics
timeout 30 adb shell input swipe $((SW * 16 / 100)) $((SH * 22 / 100)) $((SW * 16 / 100)) $((SH * 22 / 100)) 1200 >/dev/null 2>&1
sleep 2
timeout 30 adb shell input tap $((SW * 78 / 100)) $((SH * 8 / 100)) >/dev/null 2>&1
sleep 2
shot pics-move-dest
timeout 30 adb shell input tap $((SW * 50 / 100)) $((SH * 42 / 100)) >/dev/null 2>&1
sleep 3
shot pics-moved
step "images after move: $(timeout 20 adb shell content query --uri content://media/external/images/media --projection _data 2>/dev/null | grep -c 'Row:')"
logs pics-ops
alive pics

# Merge: two albums selected (long-press first card 1 of 4, tap the second card); with 4 actions the
# buttons right to left are Copy (~91%), Move (~78%), Merge (~65%), Select all (~52%), all ~8% down.
# Confirm the prompt with the default name (round tick button, ~87% across, ~74% down).
launch albums
timeout 30 adb shell input swipe $((SW * 26 / 100)) $((SH * 30 / 100)) $((SW * 26 / 100)) $((SH * 30 / 100)) 1200 >/dev/null 2>&1
sleep 2
timeout 30 adb shell input tap $((SW * 74 / 100)) $((SH * 30 / 100)) >/dev/null 2>&1
sleep 2
shot albums-select
timeout 30 adb shell input tap $((SW * 65 / 100)) $((SH * 8 / 100)) >/dev/null 2>&1
sleep 2
shot albums-merge-prompt
timeout 30 adb shell input tap $((SW * 87 / 100)) $((SH * 74 / 100)) >/dev/null 2>&1
sleep 3
shot albums-merged
sleep 2
timeout 30 adb shell ls /sdcard/Pictures > "$OUT/files-pictures.txt" 2>&1
step "pictures folders after merge: $(tr '\n' ' ' < "$OUT/files-pictures.txt")"
step "images after merge: $(timeout 20 adb shell content query --uri content://media/external/images/media --projection _data 2>/dev/null | grep -c 'Row:')"
logs albums-ops
alive albums

# ---- Screenshot tour of every tab and overlay ----
# Home: hero card, stat pills, recent pills, quick links, top bar.
launch home
shot home
logs home
alive home

# Pics: grid + top bar, filter chip sheet, then scrubber drag captured mid-gesture.
launch pics
shot pics
timeout 30 adb shell input tap $((SW * 79 / 100)) $((SH * 7 / 100)) >/dev/null 2>&1
sleep 2
shot pics-filter
# Tap the filter icon again to fold the chip sheet away before scrubbing.
timeout 30 adb shell input tap $((SW * 79 / 100)) $((SH * 7 / 100)) >/dev/null 2>&1
sleep 1
(timeout 30 adb shell input swipe $((SW * 97 / 100)) $((SH * 78 / 100)) $((SW * 97 / 100)) $((SH * 38 / 100)) 3000 >/dev/null 2>&1 &)
sleep 1.8
shot pics-scrub
sleep 3
logs pics
alive pics

# Videos: list + tapping the first card pours into the mock player.
launch videos
shot videos
timeout 30 adb shell input tap $((SW / 2)) $((SH * 29 / 100)) >/dev/null 2>&1
sleep 3
shot player
logs videos
alive videos

# Albums: initial + long-press captured mid-gesture (selection bead).
launch albums
shot albums
(timeout 30 adb shell input swipe $((SW * 25 / 100)) $((SH * 30 / 100)) $((SW * 25 / 100)) $((SH * 30 / 100)) 3000 >/dev/null 2>&1 &)
sleep 1.6
shot albums-longpress
sleep 3
logs albums
alive albums

# Moments: the creative fifth tab (month in colour card + moment cards).
launch moments
shot moments
logs moments
alive moments

# Search overlay: initial + typed query.
launch search
shot search
timeout 30 adb shell input tap $((SW / 2)) $((SH * 19 / 100)) >/dev/null 2>&1
sleep 1
timeout 30 adb shell input text "co" >/dev/null 2>&1
sleep 3
shot search-typed
logs search
alive search

# Detail overlay: initial + tap to reveal auto-hiding chrome + swipe-up info sheet.
launch detail
shot detail
timeout 30 adb shell input tap $((SW / 2)) $((SH * 55 / 100)) >/dev/null 2>&1
sleep 1
shot detail-chrome
# Tap once more to let the chrome hide (it auto-hides on a real session), then pour the info
# sheet up. Keeping the bottom slideshow controls off screen during the sheet's entrance keeps
# the SwiftShader emulator's software GPU from stalling on six live glass layers at once.
timeout 30 adb shell input tap $((SW / 2)) $((SH * 55 / 100)) >/dev/null 2>&1
sleep 2
timeout 30 adb shell input swipe $((SW / 2)) $((SH * 75 / 100)) $((SW / 2)) $((SH * 35 / 100)) 400 >/dev/null 2>&1
sleep 3
shot detail-sheet
logs detail
alive detail

# Settings overlay: gear-only pill opens this.
launch settings
shot settings
logs settings
alive settings

pkill -f "logcat -v threadtime" >/dev/null 2>&1 || true
sleep 1
if grep -l "FATAL EXCEPTION" --exclude=logcat-stream.txt "$OUT"/logcat-*.txt >/dev/null 2>&1; then
  echo "FATAL EXCEPTION found:"
  grep -h -A 12 "FATAL EXCEPTION" --exclude=logcat-stream.txt "$OUT"/logcat-*.txt | head -60
  crash=1
fi
if grep -A 3 "FATAL EXCEPTION" "$OUT/logcat-stream.txt" 2>/dev/null | grep -q "Process: $PKG"; then
  echo "FATAL EXCEPTION (stream) in $PKG:"
  grep -B 2 -A 14 "FATAL EXCEPTION" "$OUT/logcat-stream.txt" | head -60
  crash=1
fi
if grep -l "ANR in .*fluidlens" "$OUT"/logcat-*.txt >/dev/null 2>&1; then
  echo "ANR found:"
  grep -h "ANR in .*fluidlens" "$OUT"/logcat-*.txt | head -10
  crash=1
fi
grep -h -i -E "RuntimeShader|AGSL|RenderEffect|Skia|shader|Fatal signal" "$OUT"/logcat-*.txt 2>/dev/null | sort | uniq -c | sort -rn | head -25 > "$OUT/shader-notes.txt" 2>/dev/null
echo "--- shader notes ---"
cat "$OUT/shader-notes.txt" 2>/dev/null
ls -la "$OUT/screens"
step "done crash=$crash"
exit $crash
