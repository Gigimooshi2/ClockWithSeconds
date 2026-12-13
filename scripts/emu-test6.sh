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

# ---------- Invisible Character ----------
if want invisiblechar; then
P=com.suit.invisiblecharacter
run_app invisiblechar $P; shot ic_1_start; ui_texts 12
adb shell input swipe 200 1010 800 1010 300 2>/dev/null; tap_text "Braille blank"; sleep 1
tap_text "Copy"; sleep 1; shot ic_2_copied; ui_texts 12
echo "  clipboard length (expect >0): $(adb shell cmd clipboard get-primary-clip 2>/dev/null | wc -c)" >> $REPORT
tap_id test; sleep 1; adb shell input text "ab"; sleep 1; hide_kb; shot ic_3_test; ui_texts 14
dark yes; sleep 2; shot ic_4_dark; dark no
crashcheck $P
fi

# ---------- Red Light Screen ----------
if want redlight; then
P=com.suit.redlightscreen
run_app redlight $P; shot rl_1_controls; ui_texts 6
adb shell input tap 540 500; sleep 2; shot rl_2_full
adb shell input tap 540 500; sleep 2
adb shell input swipe 900 1500 300 1500 300 2>/dev/null; sleep 1; shot rl_3_changed; ui_texts 6
crashcheck $P
fi

# ---------- Compass with Coordinates ----------
if want compasscoords; then
P=com.suit.compasswithcoordinates
adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1
run_app compasscoords $P; adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1; sleep 8; shot cp_1_start; ui_texts 12
adb emu sensor set magnetic-field 10:30:-40 >/dev/null 2>&1; sleep 3; shot cp_2_turned; ui_texts 4
tap_text "Copy"; sleep 1
dark yes; sleep 2; shot cp_3_dark; dark no
crashcheck $P
fi

# ---------- Color Picker from Camera ----------
if want colorpicker; then
P=com.suit.colorpickerfromcamera
run_app colorpicker $P; sleep 5; shot col_1_live; ui_texts 10
sleep 3; ui_texts 4
tap_text "Freeze"; sleep 1; shot col_2_frozen; ui_texts 8
tap_text "Copy HEX"; sleep 1
adb logcat -d | grep -i "colorpicker\|CameraDevice" | grep -i "exception\| E " | head -8 >> $REPORT
crashcheck $P
fi

# ---------- Extra Dim ----------
if want extradim; then
P=com.suit.extradim
wins() { adb shell dumpsys window windows | grep -c "Window{.*$P}"; }
apk=$(ls extradim/build/outputs/apk/debug/*.apk | head -1); echo "== extradim ($P)" >> $REPORT
adb install -r -g "$apk" >> $REPORT 2>&1; adb logcat -c
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 6
shot ed_1_no_permission; ui_texts 10
tap_text "Dim the screen"; sleep 2; shot ed_2_asks
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell am force-stop $P
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
tap_text "Dim the screen"; sleep 3; shot ed_3_on; ui_texts 6
echo "  windows of the app while on (expect 2: screen + dark layer): $(wins)" >> $REPORT
adb shell input keyevent 3; sleep 3; shot ed_4_home_dimmed
adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 4; shot ed_5_settings_dimmed
adb shell input tap 540 900; sleep 3; echo "  after a tap under the dark layer:" >> $REPORT; ui_texts 5
adb shell input keyevent 3; sleep 100
echo "  dark layer still there after 100 s in the background (expect 1): $(wins)" >> $REPORT
echo "  service alive: $(adb shell dumpsys activity services $P | grep -c DimService)" >> $REPORT
shot ed_6_still_dimmed
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
tap_text "Dim the screen"; sleep 3; shot ed_7_off
echo "  windows after switching off (expect 1): $(wins)" >> $REPORT
adb logcat -d | grep -i "extradim" | grep -i "exception\| E \|not allowed" | head -8 >> $REPORT
crashcheck $P
fi

cat $REPORT
