# Dec 13 batch: working notes

Apps (module -> package):
- weathernearme -> com.suit.weathernearme (TOP PRIORITY; MET Norway forecast; user accepted MET terms Dec 13 17:31)
- invisiblechar -> com.suit.invisiblecharacter
- extradim -> com.suit.extradim (minSdk 26; overlay, no foreground service)
- compasscoords -> com.suit.compasswithcoordinates (FINE location: Play has a new precise-location declaration, deadline Jan 27 2027)
- colorpicker -> com.suit.colorpickerfromcamera (CAMERA)
- redlight -> com.suit.redlightscreen

Tools: /home/claude/tr6 (scaffold.py, parts.py, *_ui.py, gfx6.py, listing6.py, listing_weather.py, listing_b6.py, listing_c6.py).
Kits: /home/claude/up/<module>/ (icon-512.png, feature.png, translations.txt, short.txt, full.txt); copies in store/kits-dec13/.
CI: workflow batch6.yml, run with
  gh api repos/Gigimooshi2/ClockWithSeconds/actions/workflows/batch6.yml/dispatches -X POST -f ref=main -f 'inputs[mods]=<modules>'
Test script: scripts/emu-test6.sh (helpers in scripts/emu-lib.sh). Logs -> /tmp/ci12/extract.py <log> <outdir>.

Still to do per app: AdMob app + banner IDs into /home/claude/tr5/common.py ADS, rebuild, sign, Play Console setup, send for review.
Privacy policy page (sites.google.com/view/suit-apps) does not yet mention weather location, compass location or camera: needs the user's OK to edit.
Weather data safety: approximate location also for "app functionality".

AdMob (pub-3328090379611973, created Dec 13): app id / banner unit
- weathernearme 1827524195 / 8692315442
- invisiblechar 8745779623 / 5455457212
- redlight 3082389402 / 9456226061
- compasscoords 1635952507 / 8819987151
- colorpicker 5516981054 / 3376088783
- extradim 4203899389 / 2890817713

Play app IDs (created Dec 13):
- weathernearme 4973697824955647393
- invisiblechar 4976435909645334088
- extradim 4975588466629803570
- compasscoords 4974386022691621929
- colorpicker 4974449539497350272
- redlight: NOT created. Play said the weekly limit for creating new apps is reached; try again next week (package com.suit.redlightscreen was shown as available).
Create-app form now asks for the package name too. Helper JS is in localStorage key suitH on play.google.com (S.mk(name, pkg) fills and clicks Create; the page then reloads).

Play Console flow learned Dec 13 (Hebrew UI, tab viewport 1512x799):
- Store listing editor: /app/<id>/store-listings/default/edit (first time: on /store-listings click the button whose label contains "ברירת מחדל").
  S.texts(short, full) sets the texts; click "שמור כטיוטה". Translations: click "ייבוא קובץ", find the hidden file input, file_upload translations.txt,
  wait ~15 s, click "ייבוא 17 תרגומים".
  Graphics: S.lib(0) icon / S.lib(1) feature / S.lib(2) phone screenshots opens the asset side panel; find its hidden file input and file_upload
  ONE slot's files; they attach to that slot automatically. Then "שמור כטיוטה".
- Signed bundles ready in /home/claude/up/aab/<module>.aab (2.3 MB, from commit with real AdMob IDs).
- Weather Near Me listing: texts, 17 translations, icon and feature graphic are in (draft). Screenshots, the rest of setup and release still to do.
