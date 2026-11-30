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

xy_of() {  # print center of the first view whose text (or content-desc) matches
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  python3 - "$1" <<'PY'
import re,sys
want=sys.argv[1].lower(); x=open('/tmp/ui.xml',encoding='utf-8').read()
for attr in ('text','content-desc'):
    for m in re.finditer(r'<node [^>]*?'+attr+r'="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
        if m.group(1).lower()==want:
            a,b,c,d=map(int,m.group(2,3,4,5)); print((a+c)//2,(b+d)//2); sys.exit()
PY
}
tap_any() { local xy; xy=$(xy_of "$1"); if [ -n "$xy" ]; then adb shell input tap $xy; else echo "  (could not find '$1')" >> $REPORT; fi; }
tap_id() {  # tap a view by its resource id (e.g. tsInput)
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 - "$1" <<'PY'
import re,sys
want=':id/'+sys.argv[1]; x=open('/tmp/ui.xml',encoding='utf-8').read()
for m in re.finditer(r'<node [^>]*?resource-id="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if m.group(1).endswith(want):
        a,b,c,d=map(int,m.group(2,3,4,5)); print((a+c)//2,(b+d)//2); break
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; else echo "  (could not find id '$1')" >> $REPORT; fi
}
hide_kb() {  # press Back only if the keyboard is open (otherwise Back would leave the app)
  if adb shell dumpsys input_method | grep -q "mInputShown=true"; then adb shell input keyevent 4; sleep 1; fi
}
dark() { adb shell cmd uimode night "$1" >/dev/null 2>&1; sleep 2; }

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
run_app $M $P; shot clock_1; center_tap; sleep 2; shot clock_2_24h; center_tap; check $M $P

M=stopwatch; P=com.suit.stopwatchwithmilliseconds
run_app $M $P; shot stopwatch_1; SS=$(xy_of start); adb shell input tap $SS; sleep 1; LP=$(xy_of lap)
sleep 2; adb shell input tap $LP; sleep 2; adb shell input tap $LP; sleep 1.5; adb shell input tap $LP; sleep 1; shot stopwatch_2_running
adb shell input tap $SS; sleep 1; shot stopwatch_3_stopped; dark yes; sleep 1; shot stopwatch_4_dark; dark no; check $M $P

M=timer; P=com.suit.timerwithseconds
run_app $M $P; shot timer_1; TS=$(xy_of start); adb shell input tap $TS; sleep 3; shot timer_2_running; adb shell input tap $TS; sleep 1; shot timer_3_paused
dark yes; sleep 2; shot timer_4_dark; dark no; tap_text reset; check $M $P

M=analogclock; P=com.suit.analogclockwithseconds
run_app $M $P; shot analog_1; dark yes; sleep 2; shot analog_2_dark; center_tap; sleep 1; shot analog_3_dark_nodigital; center_tap; dark no; check $M $P

M=worldclock; P=com.suit.worldclockwithseconds
run_app $M $P; shot worldclock_1; tap_text "+ add city"; sleep 2; shot worldclock_2_add; adb shell input keyevent 4; sleep 1
dark yes; sleep 2; shot worldclock_3_dark; dark no; check $M $P

M=flipclock; P=com.suit.flipclockwithseconds
run_app $M $P; sleep 2; shot flipclock_1; center_tap; sleep 2; shot flipclock_2_24h
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 4; shot flipclock_3_landscape
adb shell settings put system user_rotation 0; sleep 2; check $M $P

M=hebrewdate; P=com.suit.hebrewdatetoday
run_app $M $P; shot hebrew_1; tap_text "convert another date"; sleep 2; tap_any "previous month"; sleep 1; tap_text 1; sleep 1; tap_text ok; sleep 2; shot hebrew_2_converted
tap_text "it's after sunset"; sleep 1; shot hebrew_3_sunset; dark yes; sleep 2; shot hebrew_4_dark; dark no; check $M $P

M=moonphase; P=com.suit.moonphasetoday
run_app $M $P; shot moon_1; tap_text "pick a date"; sleep 2; tap_any "next month"; sleep 1; tap_text 24; sleep 1; tap_text ok; sleep 2; shot moon_2_full
tap_text "pick a date"; sleep 2; tap_text 16; sleep 1; tap_text ok; sleep 2; shot moon_3_other; check $M $P

M=speakertest; P=com.suit.speakertestleftright
run_app $M $P; tap_text left; sleep 1; shot speaker_1; tap_text right; sleep 1; shot speaker_2_right; tap_text "sweep left ↔ right"; sleep 1; shot speaker_3_sweep
dark yes; sleep 2; tap_text both; sleep 1; shot speaker_4_dark; dark no; check $M $P

M=unixtime; P=com.suit.unixtimestampconverter
run_app $M $P; shot unix_1; tap_id useNow; sleep 1; hide_kb; shot unix_2_converted
adb shell input swipe 540 1400 540 600 300; sleep 1; shot unix_3_date; dark yes; sleep 2; shot unix_4_dark; dark no; check $M $P

M=militarytime; P=com.suit.militarytimeconverter
run_app $M $P; shot military_1; adb shell input swipe 540 1400 540 700 300; sleep 1; tap_id militaryInput; adb shell input text 1945; sleep 1; hide_kb; shot military_2_converted
adb shell input swipe 540 1500 540 300 300; sleep 1; shot military_3_chart; dark yes; sleep 2; shot military_4_dark; dark no; check $M $P

M=bigcalc; P=com.suit.bigbuttoncalculator
run_app $M $P; shot calc_1; for k in b1 b2 b5 b0 bMul b3 bEq; do tap_id $k; sleep 0.4; done; sleep 1; shot calc_2_result
for k in bClear b8 bDiv b0 bEq; do tap_id $k; sleep 0.4; done; sleep 1; shot calc_3_divzero
for k in bClear b2 b0 b0 bAdd b1 b5 bPercent; do tap_id $k; sleep 0.4; done; dark yes; sleep 2; shot calc_4_dark; dark no; check $M $P

M=teethtimer; P=com.suit.teethbrushingtimer
run_app $M $P; shot teeth_1; tap_id start; sleep 5; shot teeth_2_running; sleep 28; shot teeth_3_zone2; tap_id start; sleep 1
dark yes; sleep 2; shot teeth_4_dark; dark no; tap_id reset; check $M $P

M=daysbetween; P=com.suit.daysbetweendates
run_app $M $P; shot days_1; tap_id includeEnd; sleep 1; tap_id addDays; adb shell input text 100; sleep 1; hide_kb; shot days_2_add
tap_id label; adb shell input text Vacation; sleep 1; hide_kb; shot days_3_label; dark yes; sleep 2; shot days_4_dark; dark no; check $M $P

# ---- Translations: open apps in other languages (per-app language, Android 13+)
echo "== translations" >> $REPORT
lang_shot() {  # package, locale, screenshot name
  adb shell cmd locale set-app-locales $1 --locales $2 >/dev/null 2>&1
  adb shell am force-stop $1; adb shell monkey -p $1 -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
  shot $3
  adb shell cmd locale set-app-locales $1 --locales "" >/dev/null 2>&1; adb shell am force-stop $1
}
lang_shot com.ClockwithSeconds.gigim.basicclockwithseconds es-MX lang_clock_es
lang_shot com.ClockwithSeconds.gigim.basicclockwithseconds iw-IL lang_clock_he
lang_shot com.ClockwithSeconds.gigim.basicclockwithseconds ja-JP lang_clock_ja
lang_shot com.ClockwithSeconds.gigim.basicclockwithseconds ar-SA lang_clock_ar
lang_shot com.suit.stopwatchwithmilliseconds de-DE lang_stopwatch_de
adb shell cmd locale set-app-locales com.suit.bigbuttoncalculator --locales es-MX >/dev/null 2>&1
adb shell am force-stop com.suit.bigbuttoncalculator; adb shell monkey -p com.suit.bigbuttoncalculator -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
for k in b8 bDiv b0 bEq; do tap_id $k; sleep 0.4; done; sleep 1; shot lang_calc_es
adb shell cmd locale set-app-locales com.suit.bigbuttoncalculator --locales "" >/dev/null 2>&1
check_all_crashes_note="translations checked"

# ---- Widgets: use each app's "Add widget to home screen" menu option, then photograph the home screen ----
echo "== widgets" >> $REPORT
add_widget() {  # module package
  adb shell monkey -p $2 -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
  adb shell input keyevent KEYCODE_MENU; sleep 1
  local xy; xy=$(xy_of "add widget to home screen")
  if [ -z "$xy" ]; then echo "  $1: no menu item" >> $REPORT; adb shell input keyevent 4; return; fi
  adb shell input tap $xy; sleep 3
  local ok=""
  for try in 1 2; do
    for label in "add to home screen" "add automatically" "add"; do
      xy=$(xy_of "$label"); if [ -n "$xy" ]; then adb shell input tap $xy; ok=1; break; fi
    done
    [ -n "$ok" ] && break; sleep 2
  done
  [ -n "$ok" ] && echo "  $1: widget added" >> $REPORT || { echo "  $1: no pin dialog" >> $REPORT; shot widget_dialog_$1; }
  sleep 2; adb shell am force-stop $2
  if adb logcat -d -b crash | grep -q "$2"; then echo "  $1: CRASH" >> $REPORT; adb logcat -d -b crash | head -30 >> $REPORT; fi
}
adb logcat -c
add_widget app com.ClockwithSeconds.gigim.basicclockwithseconds
add_widget analogclock com.suit.analogclockwithseconds
add_widget worldclock com.suit.worldclockwithseconds
add_widget stopwatch com.suit.stopwatchwithmilliseconds
adb shell input keyevent KEYCODE_HOME; sleep 3; shot widgets_home_1
add_widget timer com.suit.timerwithseconds
add_widget hebrewdate com.suit.hebrewdatetoday
add_widget speakertest com.suit.speakertestleftright
adb shell input keyevent KEYCODE_HOME; sleep 3; shot widgets_home_2
adb shell input swipe 900 1000 150 1000 300; sleep 2; shot widgets_home_3
adb shell input swipe 900 1000 150 1000 300; sleep 2; shot widgets_home_4
add_widget flipclock com.suit.flipclockwithseconds
add_widget moonphase com.suit.moonphasetoday
add_widget unixtime com.suit.unixtimestampconverter
add_widget militarytime com.suit.militarytimeconverter
add_widget bigcalc com.suit.bigbuttoncalculator
add_widget teethtimer com.suit.teethbrushingtimer
add_widget daysbetween com.suit.daysbetweendates
adb shell input keyevent KEYCODE_HOME; sleep 3; shot widgets_home_5
for i in 6 7 8 9; do adb shell input swipe 900 1000 150 1000 300; sleep 2; shot widgets_home_$i; done

cat $REPORT
if grep -q -E "CRASH|NOT RUNNING" $REPORT; then echo "Some apps crashed"; exit 1; fi
