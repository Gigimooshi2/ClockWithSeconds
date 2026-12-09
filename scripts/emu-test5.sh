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
tap_key() {  # tap the LAST view whose text matches (the key, not a score showing the same number)
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 - "$1" <<'PY'
import re,sys
want=sys.argv[1].lower(); x=open('/tmp/ui.xml',encoding='utf-8').read(); out=''
for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if m.group(1).lower()==want:
        a,b,c,d=map(int,m.group(2,3,4,5)); out='%d %d'%((a+c)//2,(b+d)//2)
print(out)
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; else echo "  (could not find key '$1')" >> $REPORT; fi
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


API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
echo "API level $API" >> $REPORT

start_demo() {  # package, extra flags: restart the app with a test-only extra
  adb shell am force-stop $1; adb shell am start -n $1/.MainActivity $2 $3 $4 >/dev/null 2>&1; sleep 5
}
swipe_up() { adb shell input swipe 540 1500 540 500 400; sleep 2; }
want() { [ -z "$ONLY" ] && return 0; case " $ONLY " in *" $1 "*) return 0;; *) return 1;; esac; }
ONLY="${ONLY:-}"

# ---------- Julian Date Today ----------
if want juliandate; then
M=juliandate; P=com.suit.juliandatetoday
run_app $M $P; shot jul_0_today
tap_id pick; sleep 2; shot jul_1_picker; tap_text "OK"; sleep 1; shot jul_2_picked
tap_id input; sleep 1; adb shell input text 26064; sleep 1; hide_kb; shot jul_3_typed
dark yes; sleep 2; shot jul_4_dark; dark no; check $M $P
fi

# ---------- Cribbage Board ----------
if want cribbage; then
M=cribbage; P=com.suit.cribbageboard
run_app $M $P; shot crib_0_start
for n in 24 16 12 8 15 12; do tap_key $n; done
tap_id panel1; for n in 20 14 16 24; do tap_key $n; done
tap_id panel0; sleep 1; shot crib_1_midgame
tap_key "↶"; sleep 1; shot crib_2_undo
tap_id playersBtn; sleep 1; shot crib_3_confirm; tap_text "New game"; sleep 1
tap_key 10; tap_key 6; tap_id panel1; tap_key 12; tap_key 2; tap_id panel2; tap_key 7; tap_key 15; sleep 1; shot crib_4_three
tap_id panel0; for i in 1 2 3 4; do tap_key 29; done; sleep 1; shot crib_5_win
tap_text "New game"; sleep 1; tap_id targetBtn; sleep 1; shot crib_6_to61
tap_id targetBtn; tap_id playersBtn; sleep 1
dark yes; sleep 2; shot crib_7_dark; dark no; check $M $P
fi

# ---------- Bingo Caller ----------
if want bingocaller; then
M=bingocaller; P=com.suit.bingocaller
run_app $M $P; shot bingo_0_start
for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14; do tap_id next; done; sleep 1; shot bingo_1_called
tap_id every; tap_id every; tap_id every; tap_id every; tap_id autoSwitch; sleep 11; shot bingo_2_auto; tap_id autoSwitch
tap_id balls; sleep 1; shot bingo_3_confirm; tap_text "New game"; sleep 1
for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18; do tap_id next; done; sleep 1; shot bingo_4_90
dark yes; sleep 2; shot bingo_5_dark; dark no; tap_id balls; sleep 1; tap_text "New game"; check $M $P
fi

# ---------- Chovihar and Navkarsi Time ----------
if want chovihar; then
M=chovihar; P=com.suit.choviharnavkarsitime
run_app $M $P; shot chov_0_first
tap_id city; sleep 2; shot chov_1_cities; tap_text "Mumbai"; sleep 2; shot chov_2_mumbai
tap_id nextDay; sleep 1; shot chov_3_tomorrow; tap_id date; sleep 1
tap_id city; sleep 2; adb shell input text ahm; sleep 2; hide_kb; shot chov_4_search; tap_text "Ahmedabad"; sleep 2; shot chov_5_ahmedabad
tap_id city; sleep 2; tap_text "Mumbai"; sleep 1
dark yes; sleep 2; shot chov_6_dark; dark no; check $M $P
fi

# ---------- Headphone Alarm ----------
if want headphonealarm; then
M=headphonealarm; P=com.suit.headphonealarm
run_app $M $P
# an emulator system app sometimes crashes at boot and its dialog covers the screen
if adb shell dumpsys window | grep -q "Application Error"; then tap_text "Close app"; sleep 2; fi
shot ha_0_start
tap_id time; sleep 2; shot ha_1_picker; tap_text "OK"; sleep 2; shot ha_2_on
# a second alarm at another time, then a third that is deleted again
tap_text "Add alarm"; sleep 2; tap_any "9"; sleep 1; tap_any "30"; sleep 1; tap_text "OK"; sleep 2; shot ha_2b_two
echo "  system alarms with two on: $(adb shell dumpsys alarm | grep -c "$P/.AlarmReceiver")" >> $REPORT
tap_text "Add alarm"; sleep 2; tap_text "OK"; sleep 2; shot ha_2c_three
tap_text "Delete"; sleep 2; shot ha_2d_confirm; tap_key "Delete"; sleep 2; shot ha_2e_deleted
tap_id repeat; tap_id test; sleep 1; shot ha_3_test; sleep 6
echo "  alarm set: $(adb shell dumpsys alarm | grep -c "$P")" >> $REPORT
# ring alarm 2 now (alarm 1 was the one deleted above; the receiver is not exported, so this needs the root shell)
adb shell am broadcast -n $P/.AlarmReceiver -a com.suit.headphonealarm.RING --ei id 2 >/dev/null 2>&1; sleep 4; shot ha_4_ringing
echo "  ringing service: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT
tap_id snooze; sleep 3; shot ha_5_snoozed
echo "  after snooze, alarms: $(adb shell dumpsys alarm | grep -c "$P")" >> $REPORT
# real alarm path from the background: go home, jump the clock to 8 seconds before the snooze ends
adb shell input keyevent 3; sleep 2
NOW=$(adb shell date +%s | tr -d '\r'); adb shell "date @$((NOW+292))" >> $REPORT 2>&1 || adb shell "date -s @$((NOW+292))" >> $REPORT 2>&1
sleep 25; shot ha_6_background_ring
echo "  ringing after clock jump: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT
adb shell dumpsys notification | grep -A3 "pkg=$P" | head -8 >> $REPORT
adb shell cmd statusbar expand-notifications >/dev/null 2>&1; sleep 2; shot ha_7_notification
tap_text "Stop"; sleep 3; adb shell cmd statusbar collapse >/dev/null 2>&1; sleep 1
echo "  ringing after Stop: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4; shot ha_8_after
dark yes; sleep 2; shot ha_9_dark; dark no
if adb logcat -d -b crash | grep -q "$P"; then echo "  CRASH:" >> $REPORT; adb logcat -d -b crash | head -60 >> $REPORT; else echo "  OK (no crash)" >> $REPORT; fi
adb logcat -d | grep -i "headphonealarm\|ForegroundService" | grep -i "exception\| E \|not allowed\|denied" | head -20 >> $REPORT
adb shell am force-stop $P
fi

# ---------- Hindi screen for Chovihar (restarts Android, so it runs last) ----------
if want chovihar; then
P=com.suit.choviharnavkarsitime
adb shell "setprop persist.sys.locale hi-IN; stop; sleep 5; start" >/dev/null 2>&1; sleep 60
adb shell svc wifi disable; adb shell svc data disable
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 10; shot chov_7_hindi
adb shell am force-stop $P
fi

cat $REPORT
