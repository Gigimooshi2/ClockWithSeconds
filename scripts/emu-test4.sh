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


API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
echo "API level $API" >> $REPORT

start_demo() {  # package, extra flags: restart the app with a test-only extra
  adb shell am force-stop $1; adb shell am start -n $1/.MainActivity $2 $3 $4 >/dev/null 2>&1; sleep 5
}
swipe_up() { adb shell input swipe 540 1500 540 500 400; sleep 2; }
want() { [ -z "$ONLY" ] && return 0; case " $ONLY " in *" $1 "*) return 0;; *) return 1;; esac; }
ONLY="${ONLY:-}"

# ---------- Widevine Checker ----------
if want widevine; then
M=widevine; P=com.suit.widevinechecker
run_app $M $P; shot wv_0_this_device
start_demo $P --es demo L1; shot wv_1_l1; swipe_up; shot wv_2_l1_details
tap_id copy; sleep 1; shot wv_3_copied
start_demo $P --es demo L3; shot wv_4_l3
dark yes; start_demo $P --es demo L1; shot wv_5_dark; dark no; check $M $P
fi

# ---------- Tola Gram Converter ----------
if want tolagram; then
M=tolagram; P=com.suit.tolagramconverter
run_app $M $P; shot tola_0_start
tap_id key_k2; tap_id key_dot; tap_id key_k5; sleep 1; shot tola_1_typed
tap_text "Gram"; tap_id key_k1; tap_id key_k0; tap_id key_k0; sleep 1; shot tola_2_grams
tap_text "Rate per tola"; tap_id key_k7; tap_id key_k2; tap_id key_k0; tap_id key_k0; tap_id key_k0; sleep 1; shot tola_3_price
tap_text "Rate per tola"; sleep 1; shot tola_4_per_10g
tap_id tolaTen; sleep 1; shot tola_5_ten_gram_tola
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4; shot tola_6_reopened
dark yes; sleep 2; shot tola_7_dark; dark no
check $M $P
fi

# ---------- Camera2 API Level Checker ----------
if want camera2; then
M=camera2; P=com.suit.camera2apilevelchecker
run_app $M $P; shot cam_0_this_device
start_demo $P --ez demo true; shot cam_1_demo; swipe_up; shot cam_2_demo_details; swipe_up; shot cam_3_demo_front
tap_id share; sleep 3; shot cam_4_share; adb shell input keyevent 4; sleep 1
dark yes; start_demo $P --ez demo true; shot cam_5_dark; dark no; check $M $P
fi

# ---------- Pooja Bell ----------
if want poojabell; then
M=poojabell; P=com.suit.poojabell
run_app $M $P; shot bell_0_start
adb shell input tap 540 700; sleep 0.3; shot bell_1_ringing; sleep 2
tap_id kindTemple; sleep 1; shot bell_2_temple
tap_id shake; tap_id minutes; tap_id aarti; sleep 4; shot bell_3_aarti
tap_id aarti; sleep 1; tap_id kindHand; sleep 2; shot bell_4_stopped
check $M $P
fi

# ---------- Hindi screen for Tola Gram (restarts Android, so it runs last) ----------
if want tolagram; then
P=com.suit.tolagramconverter
adb shell "setprop persist.sys.locale hi-IN; stop; sleep 5; start" >/dev/null 2>&1; sleep 60
adb shell svc wifi disable; adb shell svc data disable
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 10; shot tola_8_hindi
adb shell am force-stop $P
adb shell monkey -p com.suit.poojabell -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 8; shot bell_5_hindi
fi

cat $REPORT
