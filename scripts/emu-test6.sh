#!/usr/bin/env bash
# Dec 13 batch: installs each app on the emulator, uses it, takes screenshots and checks for crashes.
source scripts/emu-lib.sh

# ---------- Weather Near Me ----------
if want weathernearme; then
P=com.suit.weathernearme
run_app weathernearme $P; adb shell am force-stop $P
start_demo $P --es demo "New\ York,\ US"; sleep 2; shot wx_1_demo; ui_texts 12
swipe_up; shot wx_2_days
adb shell input swipe 540 600 540 1500 300; sleep 1
tap_text "°F" || true; tap_text "°C" || true; sleep 1; shot wx_3_other_unit; ui_texts 6
dark yes; start_demo $P --es demo "New\ York,\ US"; shot wx_4_dark; dark no
adb shell am force-stop $P
# the real thing: a location fix and the live forecast
net_on
adb emu geo fix -74.00 40.71 >/dev/null 2>&1; adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 30
adb emu geo fix -74.00 40.71 >/dev/null 2>&1; sleep 10
shot wx_5_live; ui_texts 12
tap_id city; sleep 1; adb shell input text "Paris"; adb shell input keyevent 66; sleep 15; hide_kb
shot wx_6_city; ui_texts 12
adb logcat -d | grep -i "weathernearme" | grep -i "exception\| E " | head -10 >> $REPORT
net_off
crashcheck $P
fi

cat $REPORT
