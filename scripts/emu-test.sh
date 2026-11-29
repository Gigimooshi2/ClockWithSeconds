#!/usr/bin/env bash
# Installs each app on the emulator, taps through it, takes screenshots and checks for crashes.
set -u
mkdir -p shots
REPORT=shots/report.txt
: > $REPORT
adb root >/dev/null 2>&1; sleep 2
adb shell setprop persist.sys.timezone America/New_York >/dev/null 2>&1
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 >/dev/null
# No network: keeps ad slots empty in store screenshots (emulators only ever get test ads anyway).
adb shell svc wifi disable; adb shell svc data disable

shot() { adb exec-out screencap -p > "shots/$1.png"; }

tap_text() {  # tap the first view whose text matches (case-insensitive)
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 - "$1" <<'PY'
import re,sys
want=sys.argv[1].lower(); x=open('/tmp/ui.xml',encoding='utf-8').read()
for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if m.group(1).lower()==want:
        a,b,c,d=map(int,m.group(2,3,4,5)); print((a+c)//2,(b+d)//2); break
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; else echo "  (could not find '$1')" >> $REPORT; fi
}

center_tap() { adb shell input tap 540 700; }

run_app() {  # module package
  local mod=$1 pkg=$2
  local apk=$(ls $mod/build/outputs/apk/debug/*.apk | head -1)
  echo "== $mod ($pkg)" >> $REPORT
  adb install -r -g "$apk" >> $REPORT 2>&1
  adb logcat -c
  adb shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 6
}

check() {  # module package
  local mod=$1 pkg=$2
  sleep 1
  if adb logcat -d -b crash | grep -q "$pkg"; then
    echo "  CRASH:" >> $REPORT; adb logcat -d -b crash | head -40 >> $REPORT
  elif [ -z "$(adb shell pidof $pkg)" ]; then
    echo "  NOT RUNNING after test" >> $REPORT
  else
    echo "  OK" >> $REPORT
  fi
  adb shell am force-stop $pkg
}

M=app; P=com.ClockwithSeconds.gigim.basicclockwithseconds
run_app $M $P; shot clock_1; center_tap; sleep 2; shot clock_2_24h; check $M $P

M=stopwatch; P=com.suit.stopwatchwithmilliseconds
run_app $M $P; shot stopwatch_1; tap_text start; sleep 3; tap_text lap; sleep 2; tap_text lap; sleep 1.5; tap_text lap; sleep 1; shot stopwatch_2_running; tap_text stop; sleep 1; shot stopwatch_3_stopped; check $M $P

M=timer; P=com.suit.timerwithseconds
run_app $M $P; shot timer_1; tap_text start; sleep 3; shot timer_2_running; tap_text pause; sleep 1; tap_text reset; check $M $P

M=analogclock; P=com.suit.analogclockwithseconds
run_app $M $P; shot analog_1; center_tap; sleep 1; shot analog_2_nodigital; center_tap; check $M $P

M=worldclock; P=com.suit.worldclockwithseconds
run_app $M $P; shot worldclock_1; tap_text "+ add city"; sleep 2; shot worldclock_2_add; adb shell input keyevent 4; check $M $P

M=flipclock; P=com.suit.flipclockwithseconds
run_app $M $P; sleep 2; shot flipclock_1; center_tap; sleep 2; shot flipclock_2_24h
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 4; shot flipclock_3_landscape
adb shell settings put system user_rotation 0; sleep 2; check $M $P

M=hebrewdate; P=com.suit.hebrewdatetoday
run_app $M $P; shot hebrew_1; tap_text "convert another date"; sleep 2; tap_text ok; sleep 2; shot hebrew_2_converted; check $M $P

M=moonphase; P=com.suit.moonphasetoday
run_app $M $P; shot moon_1; check $M $P

M=speakertest; P=com.suit.speakertestleftright
run_app $M $P; tap_text left; sleep 1; shot speaker_1; tap_text "sweep left ↔ right"; sleep 1; check $M $P

cat $REPORT
if grep -q -E "CRASH|NOT RUNNING" $REPORT; then echo "Some apps crashed"; exit 1; fi
