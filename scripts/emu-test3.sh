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

# ---------- WiFi QR Code Generator ----------
M=wifiqr; P=com.suit.wifiqrcodegenerator
run_app $M $P; shot wifi_0_empty
tap_id ssid; adb shell input text "Corner%sCafe%sGuest"; tap_id password; adb shell input text "latte2026"
tap_id showPassword; hide_kb; tap_id make; sleep 2; hide_kb; shot wifi_1_qr
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4; shot wifi_2_reopened
tap_id share; sleep 3; shot wifi_3_share; adb shell input keyevent 4; sleep 1
dark yes; sleep 2; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; shot wifi_4_dark; dark no; check $M $P

# ---------- Copy Text from Image ----------
M=copytext; P=com.suit.copytextfromimage
# The text reader comes from Play services: let it download once (network on just for this app).
adb shell svc wifi enable; adb shell svc data enable
run_app $M $P; shot copy_0_empty; sleep 40
adb push scripts/ocr-sample.png /data/local/tmp/ocr.png >/dev/null
adb shell "cat /data/local/tmp/ocr.png | run-as $P sh -c 'mkdir -p cache/photos; cat > cache/photos/photo.jpg'"
adb shell am start -a android.intent.action.SEND -t image/png --eu android.intent.extra.STREAM "content://$P.files/photos/photo.jpg" -n $P/.MainActivity >/dev/null
sleep 25; shot copy_1_result
tap_id copy; sleep 1; shot copy_2_copied
dark yes; sleep 3; shot copy_3_dark; dark no
# Chinese reader is unbundled (downloads via Play services): just make sure choosing it doesn't crash.
tap_id script; sleep 1; tap_text "chinese"; sleep 6; shot copy_4_chinese; check $M $P
adb shell svc wifi disable; adb shell svc data disable

# ---------- Medical ID ----------
M=medicalid; P=com.suit.medicalid
run_app $M $P; shot medical_0_empty
adb shell am force-stop $P
adb shell "run-as $P sh -c 'mkdir -p shared_prefs; cat > shared_prefs/medical_id.xml'" <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="name">Alex Morgan</string>
    <string name="birth">March 12, 1958</string>
    <string name="blood">O+</string>
    <string name="allergies">Penicillin (rash, swelling)&#10;Bee stings</string>
    <string name="conditions">Type 2 diabetes&#10;High blood pressure</string>
    <string name="medications">Metformin 500 mg twice a day&#10;Lisinopril 10 mg</string>
    <string name="contact1Name">Sam Morgan (son)</string>
    <string name="contact1Phone">+1 555 0142</string>
    <string name="contact2Name">Dr. Patel</string>
    <string name="contact2Phone">+1 555 0199</string>
    <string name="notes">Wears reading glasses. 178 cm, 82 kg</string>
    <boolean name="donor" value="true" />
</map>
XML
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5; shot medical_1_card
adb shell input swipe 540 1400 540 500 300; sleep 1; tap_id lockscreen; sleep 2; shot medical_2_switch
adb shell cmd statusbar expand-notifications; sleep 2; shot medical_3_shade; adb shell cmd statusbar collapse; sleep 1
adb shell locksettings set-disabled false >/dev/null 2>&1; adb shell input keyevent 26; sleep 2; adb shell input keyevent 26; sleep 3; shot medical_4_lockscreen
adb shell input keyevent 82; adb shell wm dismiss-keyguard >/dev/null 2>&1; sleep 2
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3
adb shell input swipe 540 1400 540 300 300; sleep 1; tap_id edit; sleep 2; shot medical_5_edit
adb shell input swipe 540 1400 540 400 300; sleep 1; shot medical_6_edit_more
dark yes; sleep 2; adb shell input keyevent 4; sleep 1
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; shot medical_7_dark; dark no
# reboot-style refresh path
adb shell am broadcast -a android.intent.action.MY_PACKAGE_REPLACED -n $P/.BootReceiver >/dev/null 2>&1; sleep 1
check $M $P

# ---------- Translations (Android 13+ per-app language) ----------
if [ "$API" -ge 33 ]; then
  lang_shot() {
    adb shell cmd locale set-app-locales $1 --locales $2 >/dev/null 2>&1
    adb shell am force-stop $1; adb shell monkey -p $1 -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
    shot $3
    adb shell cmd locale set-app-locales $1 --locales "" >/dev/null 2>&1; adb shell am force-stop $1
  }
  for L in es-MX ja-JP ar-SA iw-IL de-DE; do
    lang_shot com.suit.wifiqrcodegenerator $L lang_wifi_$L
    lang_shot com.suit.copytextfromimage $L lang_copy_$L
    lang_shot com.suit.medicalid $L lang_medical_$L
  done
  adb logcat -d -b crash | grep -E "com.suit.(wifiqr|copytext|medicalid)" && echo "  CRASH in translations" >> $REPORT
fi

cat $REPORT
if grep -q -E "CRASH|NOT RUNNING" $REPORT; then echo "Some apps crashed"; exit 1; fi
