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
# the unit switch: New York starts in °F by itself; a tap overrides, Auto goes back; the choice survives a restart
tap_id unitC; sleep 1; shot wx_3_other_unit; ui_texts 12
adb shell am force-stop $P; start_demo $P --es demo "New\ York,\ US"; sleep 2; shot wx_3b_kept_after_restart; ui_texts 12
tap_id unitF; sleep 1; shot wx_3c_f; ui_texts 12
tap_id unitAuto; sleep 1; shot wx_3d_auto_us; ui_texts 12
adb shell am force-stop $P; start_demo $P --es demo "Paris,\ FR"; sleep 2; shot wx_3e_auto_fr; ui_texts 12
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
adb shell input tap 540 500; sleep 2; tap_text "Got it"; sleep 2; shot rl_2_full
adb shell input tap 540 500; sleep 2
adb shell input swipe 1000 1500 500 1500 300 2>/dev/null; sleep 1; shot rl_3_changed; ui_texts 6
adb shell input tap 540 500; sleep 2; shot rl_4_deep_red
crashcheck $P
fi

# ---------- Compass with Coordinates ----------
if want compasscoords; then
P=com.suit.compasswithcoordinates
adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1
run_app compasscoords $P; adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1; sleep 8; shot cp_1_start; ui_texts 12
adb emu sensor set magnetic-field 10:30:-40 >/dev/null 2>&1; sleep 3; shot cp_2_turned; ui_texts 4
swipe_up; shot cp_3_coordinates; tap_text "Copy"; sleep 1
dark yes; sleep 2; shot cp_4_dark; dark no
crashcheck $P
fi

# ---------- Color Picker from Camera ----------
if want colorpicker; then
P=com.suit.colorpickerfromcamera
run_app colorpicker $P; sleep 5; shot col_1_live; ui_texts 10
sleep 3; ui_texts 4
# flashlight button: only there when the camera has a flash
tap_any "Flashlight"; sleep 2; shot col_1b_light_on; tap_any "Flashlight"; sleep 1; shot col_1c_light_off
tap_text "Freeze"; sleep 1; shot col_2_frozen; ui_texts 8
tap_text "Copy HEX"; sleep 1
dark yes; sleep 3; shot col_3_dark; dark no
adb logcat -d | grep -i "colorpicker\|CameraDevice" | grep -i "exception\| E " | head -8 >> $REPORT
crashcheck $P
fi

# ---------- Extra Dim ----------
if want extradim; then
P=com.suit.extradim
layers() { adb shell dumpsys window windows | grep "Window{" | grep "$P" | grep -vc MainActivity; }
run_app extradim $P
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; sleep 1
shot ed_1_off; ui_texts 6
tap_id onSwitch; sleep 3; shot ed_2_on
echo "  dark layers while on (expect 1): $(layers)" >> $REPORT
adb shell input keyevent 3; sleep 3; shot ed_3_home_dimmed
adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 4; shot ed_4_settings_dimmed
adb shell input tap 540 900; sleep 3; echo "  after a tap under the dark layer:" >> $REPORT; ui_texts 5
adb shell input keyevent 3; sleep 100
echo "  dark layers after 100 s in the background (expect 1): $(layers)" >> $REPORT
echo "  service alive (expect 1 or more): $(adb shell dumpsys activity services $P | grep -c DimService)" >> $REPORT
shot ed_5_still_dimmed
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
adb shell input swipe 300 590 900 590 400; sleep 2; shot ed_6_darker; ui_texts 4
tap_id onSwitch; sleep 3; shot ed_7_off
echo "  dark layers after switching off (expect 0): $(layers)" >> $REPORT
adb shell appops set $P SYSTEM_ALERT_WINDOW deny; adb shell am force-stop $P
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
tap_id onSwitch; sleep 2; shot ed_8_needs_permission; ui_texts 8
dark yes; sleep 2; shot ed_9_dark; dark no
adb logcat -d | grep -i "extradim" | grep -i "exception\|not allowed" | head -8 >> $REPORT
crashcheck $P
fi

# ---------- eSIM Checker ----------
if want esimchecker; then
P=com.suit.esimchecker
run_app esimchecker $P; shot es_0_real; ui_texts 16
swipe_up; tap_text "Copy result"; sleep 2; shot es_0c_copied
echo "  clipboard length (expect >0): $(adb shell cmd clipboard get-primary-clip 2>/dev/null | wc -c)" >> $REPORT
tap_text "Open SIM settings"; sleep 4; shot es_0b_settings
echo "  after Open SIM settings, on top: $(adb shell dumpsys activity activities | grep -m1 -i 'topResumedActivity\|mResumedActivity' | tr -s ' ')" >> $REPORT
adb shell input keyevent 4; sleep 2
start_demo $P --es demo yes; shot es_1_yes; ui_texts 16
start_demo $P --es demo no; shot es_2_no; ui_texts 8
start_demo $P --es demo off; shot es_3_off; ui_texts 8
start_demo $P --es demo old; ui_texts 5
start_demo $P --es demo wifi; shot es_5_wifi; ui_texts 8
dark yes; start_demo $P --es demo yes; shot es_4_dark; dark no
crashcheck $P
fi

# ---------- 64 Bit Checker ----------
if want bit64checker; then
P=com.suit.bit64checker
run_app bit64checker $P; shot b64_0_real; ui_texts 18; swipe_up
echo "  emulator says: abilist=$(adb shell getprop ro.product.cpu.abilist | tr -d '\r') abilist32=$(adb shell getprop ro.product.cpu.abilist32 | tr -d '\r')" >> $REPORT
tap_text "Copy result"; sleep 2; shot b64_0c_copied
start_demo $P --es demo 64; shot b64_1_64; ui_texts 18
start_demo $P --es demo mixed; shot b64_2_mixed; ui_texts 10
start_demo $P --es demo 32; shot b64_3_32; ui_texts 10
start_demo $P --es demo 64only; shot b64_5_64only; ui_texts 10
dark yes; start_demo $P --es demo 64; shot b64_4_dark; dark no
crashcheck $P
fi

# ---------- Flashlight (the remake of Simple Flashlight) ----------
if want flashlight; then
P=$(echo "${PROPS:-}" | sed -n 's/.*-PflashlightAppId=\([^ ]*\).*/\1/p'); P=${P:-com.suit.flashlight}
A=$P/com.suit.flashlight.MainActivity
torch() { echo "  torch ($1): $(adb shell dumpsys media.camera 2>/dev/null | grep -i -m2 'torch' | tr -s ' ' | tr '\n' ';')" >> $REPORT; }
echo "  camera flash on this emulator: $(adb shell dumpsys media.camera 2>/dev/null | grep -i -m1 'flash.info.available' | tr -s ' ')" >> $REPORT
run_app flashlight $P; shot fl_1_open; ui_texts 12; torch "after opening"
echo "  installed as: $(adb shell dumpsys package $P | grep -m1 versionName | tr -d ' ') $(adb shell dumpsys package $P | grep -m1 versionCode | tr -s ' ')" >> $REPORT
echo "  permissions asked for: $(adb shell dumpsys package $P | grep -c 'android.permission')" >> $REPORT
tap_any "Turn off"; sleep 2; shot fl_2_after_button; ui_texts 6; torch "after the button"
tap_any "Turn on"; sleep 2; ui_texts 3
tap_text "SOS"; sleep 3; shot fl_3_sos; ui_texts 6
tap_text "Strobe"; sleep 3; shot fl_4_strobe; ui_texts 8
tap_text "Steady"; sleep 2; ui_texts 4
adb shell input keyevent 3; sleep 3; torch "after Home, steady light"
adb shell am broadcast -n $P/com.suit.flashlight.ToggleWidget -a com.suit.flashlight.TOGGLE >/dev/null 2>&1; sleep 2; torch "after the home-screen button"
adb shell am start -n $A >/dev/null 2>&1; sleep 4; shot fl_5_back; ui_texts 4
swipe_up; tap_text "Screen light"; sleep 3; shot fl_6_screen_white
tap_any "Warm"; sleep 1; shot fl_7_screen_warm
tap_any "Red"; sleep 1; shot fl_8_screen_red
tap_any "Close"; sleep 2; ui_texts 4
tap_id auto_on; sleep 1; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_9_auto_off_restart; ui_texts 4; torch "restart with auto-on switched off"
tap_id auto_on; sleep 1
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot fl_10_landscape; ui_texts 4
adb shell settings put system user_rotation 0; sleep 2
dark yes; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_11_dark; dark no
adb shell cmd locale set-app-locales $P --locales iw >/dev/null 2>&1; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_12_hebrew; ui_texts 8
adb shell cmd locale set-app-locales $P --locales en >/dev/null 2>&1
crashcheck $P
fi

# ---------- Clock with Seconds: Hindi (added Dec 17) ----------
if want app; then
P=com.ClockwithSeconds.gigim.basicclockwithseconds
run_app app $P; shot cl_1_english; ui_texts 6
adb shell cmd locale set-app-locales $P --locales hi-IN >/dev/null 2>&1
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
shot cl_2_hindi; ui_texts 6
adb shell input keyevent 82; sleep 2; shot cl_3_hindi_menu; ui_texts 6; adb shell input keyevent 4
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
crashcheck $P
fi

cat $REPORT
