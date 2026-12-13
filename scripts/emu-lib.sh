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
ui_texts() {  # write the first texts on screen into the report (so results can be read without the picture)
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  python3 - "${1:-14}" <<'PY' >> $REPORT
import re,sys
x=open('/tmp/ui.xml',encoding='utf-8').read()
t=[m for m in re.findall(r'<node [^>]*?text="([^"]+)"',x)][:int(sys.argv[1])]
print('  screen: '+' | '.join(t))
PY
}
net_on() { adb shell svc wifi enable; adb shell svc data enable; sleep 8; }
net_off() { adb shell svc wifi disable; adb shell svc data disable; sleep 2; }
crashcheck() {  # package
  if adb logcat -d -b crash | grep -q "$1"; then echo "  CRASH:" >> $REPORT; adb logcat -d -b crash | head -50 >> $REPORT; else echo "  OK (no crash)" >> $REPORT; fi
  adb shell am force-stop $1
}
