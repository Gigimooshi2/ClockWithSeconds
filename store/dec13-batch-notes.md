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

STATUS Dec 13 ~18:40: Weather Near Me SENT FOR REVIEW (29 changes; category Weather; contact gigimooshi2@gmail.com; 178 countries; release 1 (1.0)).
Remaining Play setup per app (invisiblechar, extradim, compasscoords, colorpicker), in this order of pages:
 1. /store-listings -> click button containing "ברירת מחדל" -> default/edit: S.texts(short, full); "שמור כטיוטה"; import translations; S.lib(0) icon, S.lib(1) feature,
    S.lib(2) screenshots (find hidden file input after each, upload); "שמור כטיוטה"; S.next(); S.radio('אני לא רוצה') (no AI labels); S.save().
 2. app-content pages with S.auto(): privacy-policy, ads-declaration, testing-credentials, government-apps, finance, health, ad-id-declaration,
    target-audience-content (then S.save() once more), trader-status (S.radio('כן, סטטוס') + save).
 3. content rating: app-content/content-rating-overview -> click "מענה לשאלון" -> S.rate1(); S.rate2(); S.save(); S.next(); S.save().
 4. data safety: app-content/data-privacy-security -> click button containing "ייבוא" -> find file input -> upload data_safety.csv -> S.ds().
 5. store-settings: S.cat('<Hebrew category>') ; contact: click last "עריכה", click email field (900,181 in 1548x784 frame), type email, Tab, click Save (305,762).
 6. tracks/production: S.countries(); click "יצירת גרסה חדשה"; find AAB file input; upload /home/claude/up/aab/<mod>.aab; set textarea notes; S.next(); S.save().
 7. /publishing: S.send().
Categories: invisiblechar כלים, extradim כלים, compasscoords מפות וניווט, colorpicker אומנות ועיצוב.
Compass needs the new precise-location declaration (may show as an error at release review).
Asked the user (18:40) for OK to add location/camera lines to the privacy policy page.
AI-label question on listing step 2: chose "no labels" as in earlier batches; tell the user.
Trader status: answered "yes, business status applies" (account default); tell the user.
STATUS ~19:05: Invisible Character SENT FOR REVIEW too. Helpers now in suitH: S.fin() (finish listing), S.rel1()/S.rel2() (release), S.send().
Order of calls per app is as listed above; refs for file inputs: import dialog ref_595, icon ref_610, feature ref_662, screenshots found fresh, CSV found fresh, AAB found fresh.
Still to do: extradim, compasscoords, colorpicker.
STATUS ~19:25: Extra Dim SENT FOR REVIEW (check the result line of S.send in the session; if unsure, open /publishing for the app). Still to do: compasscoords, colorpicker.
STATUS ~19:50: Extra Dim and Compass with Coordinates SENT FOR REVIEW. Compass needed the location declaration
(app-content/background-location-permissions): ticked "ניווט" and "שיתוף מיקום באופן חד-פעמי", wrote the reason text, saved; no video was demanded.
User said YES (18:45) to adding location/camera lines to the privacy policy page -> still to do (Google Sites editor in Chrome).
User says they are getting Gmail messages -> check Chrome Gmail u/0 for what they are (IARC notices expected).
Still to do: colorpicker (4974449539497350272); re-check weather app-content overview for a location declaration; privacy page; final checks; cleanup (remove suitH from localStorage, close tab).

FINAL STATUS Dec 13 ~20:20: all five created apps sent for review. Weather Near Me + Invisible Character already live on Play; Extra Dim published per Console;
Compass + Color Picker in review. Privacy policy page updated and published (user said yes). suitH removed from localStorage, Chrome tab closed.
Red Light Screen waits for next week's app-creation slot: kit in /home/claude/up/redlight and store/kits-dec13/redlight, bundle /home/claude/up/aab/redlight.aab
(rebuild from CI if the workspace is gone: batch6.yml with mods=redlight, then sign).
Not verified on a real phone: any of the six. Known limits: Weather shows hours in the phone's time zone even for a typed far-away city;
Extra Dim has no quick-settings tile and relies on Android keeping the overlay service alive (held for 100 s in tests).

Dec 13 ~22:10, Weather Near Me 1.1 (versionCode 2), branch claude/jolly-wozniak-izuyvq: °C / °F / Auto switch, automatic unit by place.
Tested on emulators (API 26 and 34, batch6.yml run 49156608121). NOT on Play yet: the cloud session that made it has no upload key and no
Play Console. To release: merge the branch, build the bundle (batch6.yml, mods=weathernearme), sign with the upload key, upload as release 2.
A sideload copy (package com.suit.weathernearme.beta, "Weather Near Me beta", own key) is in Gigimooshi2/test-app, apps/weather-near-me/ on the same branch name.

Dec 14 ~02:15: Color Picker from Camera 1.1 (flashlight button, from branch claude/jolly-wozniak-5xp8im) and Weather Near Me 1.1
(unit switch, from branch claude/jolly-wozniak-izuyvq) are merged into main, built and tested (batch6.yml run 49180256365, API 26 and 34, no crashes)
and SIGNED with the upload key: /home/claude/up/aab/colorpicker-v2.aab and /home/claude/up/aab/weathernearme-v2.aab (versionCode 2 each).
NOT on Play yet: the owner's Chrome was not reachable at night. To publish an update (owner's Chrome only):
 /app/<id>/tracks/production -> "יצירת גרסה חדשה" -> find the AAB file input -> upload the v2 bundle -> notes "<en-US>...</en-US>" -> "הבא" -> "שמירה"
 -> /app/<id>/publishing -> "שליחת N שינויים לבדיקה" -> confirm.
 colorpicker id 4974449539497350272, notes: "Added a flashlight button for dark places."
 weathernearme id 4973697824955647393, notes: "New °C / °F / Auto switch." (publish only after the owner says yes; the Wish request named Color Picker only)
Follow-up scheduled in the session for Dec 14 09:30 local to try again.

## Dec 14 – Color Picker from Camera 1.1 (flashlight) sent to Play
- Chrome on the Mac became reachable at the 12:30 follow-up.
- Production track -> "יצירת גרסה חדשה" -> uploaded `colorpicker-v2.aab` (versionCode 2, "2 (1.1)"),
  notes `<en-US>Added a flashlight button for dark places.</en-US>`, next, save.
  Only warning: no deobfuscation file (expected, map is stripped). Supported devices unchanged (12,708 phones).
- `/publishing` -> "שליחת שינוי אחד (1) לבדיקה" -> confirmed -> "השינויים בבדיקה" (quick checks first, then main review).
- Managed publishing is off, so it goes live by itself once Google approves.
- Weather Near Me 1.1 (`weathernearme-v2.aab`) NOT published: waiting for the owner's yes.
- Dec 14, about 11:06 UTC: Console says "העדכון לאפליקציה פורסם"; production track active release is 2 (1.1). Color Picker 1.1 is out.
- Dec 14, about 11:20 UTC: owner said "always yes" to Weather Near Me 1.1. Uploaded `weathernearme-v2.aab` ("2 (1.1)"),
  notes "New °C / °F / Auto switch.", saved, sent for review ("השינויים בבדיקה"). Only warning: no deobfuscation file.
- Owner said to schedule Red Light Screen: follow-up set for Dec 21 12:30 Israel time (creation limit reset).
- Dec 14, about 12:15 UTC: Weather Near Me 1.1 is LIVE (production active release 2 (1.1), nothing left in review).

## Dec 14 – eSIM Checker and 64 Bit Checker (owner: "Do the recommendation ye"; NFC Checker skipped)
- Modules: esimchecker -> com.suit.esimchecker, bit64checker -> com.suit.bit64checker. Tools in /home/claude/tr7 (copy in scripts/dec14-tools).
- AdMob (created Dec 14): esimchecker app 5428973847 / banner 3466135428; bit64checker app 9864197824 / banner 4859108146.
  AdMob console frame was 1412x795 this time: Android (892,100), "No" (892,338), continue (1142,410), name (752,176), add (1110,268),
  done (1140,368), banner "בחר" (1276,566), unit name (832,342), create (1094,668).
- Play: not created yet (weekly creation limit). To be created with Red Light Screen on Dec 21.
- Dec 14, 14:15 UTC: both checkers built (run 49282718575), tested on API 26 and 34 (no crashes; every answer shown through the test-only
  `demo` extra: eSIM yes|off|no|old|wifi, 64 Bit 64|64only|mixed|32), signed: /home/claude/up/aab/esimchecker.aab, bit64checker.aab.
  Kits in /home/claude/up/<module>/ and store/kits-dec13/<module>/ (4 screenshots each, API 34, demo data with "Example Phone").
  Sheet rows 260 (eSIM Checker) and 272 (64 Bit Checker) set to "Built" (rev 28). NFC Checker (row 259) left as is; asked the owner.
  Follow-ups: Dec 21 12:30 Red Light Screen, Dec 21 13:30 the two checkers (Israel time).

## Dec 15 – first paid campaign (Military Time Converter) through Maya / ROAS Master
- Maya = WhatsApp ad agent of Boost Media (Ofer, the owner's dad), +972 50-601-5622. Account opened Dec 15 (free month, Growth plan; terms accepted by the owner's yes).
- Google Ads account 705-350-4958 (gigimooshi2@gmail.com, ocid 291896384). Primary card now Mastercard ending 5935; closed 7003 removed.
- Google Play developer account linked to Google Ads (request sent from Ads, approved in Play Console -> linked-accounts) at 11:55.
- Campaign "App installs - Military Time Converter - US", id 24633191906, app campaign, installs, 20 ILS/day, United States,
  ad group "Military Time Converter - General" (id 203875025498), 5 English headlines + 4 English descriptions, no images/videos.
- Conversion action: Google Play "download" for Military Time Converter (Android), primary (created in Ads -> Goals -> Conversions wizard).
- Activation: campaign card approved 13:48 (owner's yes). Maya's ad-group card failed ("Not a SEARCH campaign (channel 7) [SAFETY_BLOCK]"),
  so the ad group was enabled directly in Google Ads at 14:10. State 14:10: campaign and ad group active, ad in Google review, nothing spent.
- Rules: never type verification codes or card details; activation/budget cards only with the owner's yes.

## Dec 15 (23:55) – Simple Flashlight (old app), checked before the remake arrives via Wish
- Play app id 4975580282231748826, package com.SimpleFlashLight.gigim.SimpleFlashLight, last update 21 Feb 2020.
- Status: removed by Google on 15 Apr 2024 (Data safety form missing; warning 12 Mar 2024). Also not available to new users on newer Android (old target API).
  The policy page says there are unsent changes that may fix part of it (not touched).
- Play App Signing is on. Registered UPLOAD key SHA-1: D9:69:BC:D0:A1:52:23:C3:EA:0F:F2:47:3E:E0:92:BA:AA:6E:DE:69.
  Our SUIT upload key (upload-key.jks) SHA-1: 2C:2C:4B:A8:55:7F:68:47:09:DD:C6:8B:B7:71:6C:0F:39:AA:90:FF -> does NOT match.
  So an update to the old listing needs the 2020 keystore or an upload-key reset ("בקשה לאיפוס" on the app's keymanagement page;
  the certificate upload is an owner step: Claude does not upload .pem through the browser).
- Owner (Dec 15, 23:55): "please update the app when wish finds you" -> when the Wish relay with the remake arrives, build it and publish it as an update.
- Other sessions' unmerged branches seen: claude/jolly-wozniak-2wvfg0 (Speaker Test 1.3), claude/jolly-wozniak-0hrxae (Teeth Brushing Timer 1.3).

## Dec 17 – maintenance run
- Updates sent for review: Teeth Brushing Timer 1.3 (code 4) and Speaker Test Left Right 1.3 (code 4). Both came from other sessions'
  branches (jolly-wozniak-0hrxae, -2wvfg0), merged into main; batch6 run 50051277143 (unit tests + bundles) and emulator run 50051280353
  green, no crash. Signed: up/aab/teethtimer-v4.aab, up/aab/speakertest-v4.aab. batch6 now runs each module's unit tests.
- The weekly limit on new apps no longer blocked on Dec 17 (4 days after Dec 13). Created, fully set up and SENT FOR REVIEW (29 changes each):
  Red Light Screen 4976307586314002937 (com.suit.redlightscreen), eSIM Checker 4975749931120644912, 64 Bit Checker 4973426893176406755.
  Category Tools, contact gigimooshi2@gmail.com, 178 countries, 17 translations, ads = yes, ad ID = yes (advertising), audience 18+,
  IARC all "no", data safety from up/data_safety.csv, release 1 (1.0).
  The two scheduled tasks for Dec 21 (trig_01N8MRELdL1T4yCLhNVSJ9vs, trig_01GZrgmB5VPmAaxrm6q27hbE) are now redundant: nothing left for them to do.
- If a release form is left before the bundle finishes processing, the bundle is not attached: reopen releases/1/prepare and use
  "הוספה מהספרייה" (add from library), tick the bundle, "הוספה לגרסה".
- Countries tab on a new app: tracks/production?tab=countryAvailability -> "הוספה של מדינות / אזורים" -> first checkbox (select all) -> "שמירה".
- Play app list on Dec 17: 33 apps. 26 in production; drafts never published: Analog Clock with Seconds and Flip Clock with Seconds
  (owner decided to skip), Timer with Seconds, Moon Phase Today, Hebrew Date Today (reason not recorded: ask before publishing);
  removed: Simple Flashlight (update waiting for the new upload key, valid from Dec 18 00:39), Star Catcher.
- Maya research for all 26 live apps: store/research/maya-ad-research-dec17.md.

## Dec 17 (17:10-17:40) – the three Dec 1 drafts published (owner: "feel free to publish things, that's a part of maintenance")
- Timer with Seconds 4975063011776842384, Moon Phase Today 4975226469780731931, Hebrew Date Today 4972071611778233899: SENT FOR REVIEW
  (12 changes each). Analog Clock and Flip Clock stay unpublished (owner's earlier decision to skip them).
- What had been missing since Dec 1: only the last step of the store listing (page 2 of the listing form: AI-label answer + "שמירה").
  Content rating, declarations, countries (178) and a draft release were already there.
- The draft releases held the Dec 1 build 1 (1.0). Replaced by today's build of main, 3 (1.2) (batch6 run 50084596587, unit tests + bundles
  green; emulator run 50051280353 of the same code green): up/aab/timer-v3.aab, moonphase-v3.aab, hebrewdate-v3.aab. In the release form:
  upload the new bundle, then row "1 (1.0)" -> more_vert -> "הסרה של app bundle" -> "הסרה", set the release name to "3 (1.2)".
- These three listings are English only (no translations imported), unlike the Dec 13+ apps.
- scripts/dec17-tools/play-helper.js is the page helper used today (set in localStorage as suitH, eval per call, removed at the end).

## Dec 17 (evening): account-risk follow-ups

- Clock with Seconds Hindi title changed from "Clock with Seconds: सेकंड घड़ी" to "सेकंड वाली घड़ी" (owner: titles in one language only). Review restarted with the change.
- Medical ID: "not a medical device ... consult a healthcare professional" sentence added to the full description in English and the 17 translations (store/kits-dec7/medicalid-translations-dec17.txt); 18 changes sent for review.
- App content "needs attention" tab checked for 11 apps (Clock with Seconds, Simple Flashlight, Speaker Test, Teeth Brushing Timer, Military Time, Medical ID, Headphone Alarm, Extra Dim, Bingo Caller, Stopwatch, Weather Near Me): nothing pending (so no trader-status declaration waiting there).
- 16 KB page size: all 34 signed bundles in the workspace contain 0 native .so libraries.
- Comparable accounts (AppBrain, Dec 17): Multi Purpose Calculators 235 apps since Aug 2024; ToolToolNam about 130 apps since Jan 2021; LemonClip 23 apps since 2012; Techno Coders 27 apps since 2022; KTW Apps 13 since 2018; Toolkit 22 utility apps launched Nov 2026.

## Dec 17 (18:30): owner decisions after the risk research

- Medical ID: owner said "remove this app entirely". Unpublished in Play Console (Advanced settings -> App availability -> Unpublished, saved 18:3x). Not deleted (deletion is permanent; waiting for the owner's yes). The 18 description changes sent earlier today are still listed as in review. Module and kit stay in the repo.
- Bingo Caller: "school" removed from the full description in English and the 17 translations; 18 changes sent for review.
- New apps continue under the "no twins" rule.
- Teeth Brushing Timer banner: owner doubts it is needed; left as is.
- Dec 17 18:40: owner said "delete" for Medical ID. The 18 description changes were withdrawn from review (deletion is blocked while changes are in review). Delete dialog opened; it asks for the developer account's registration transaction ID (owner only: search "developer registration fee" in the account owner's email) and the package name com.suit.medicalid (filled in). Waiting for the owner. After deletion: 7 days to restore, package name can never be reused. App Ideas sheet row 234 set to "Removed" (new dropdown option), rev 32.
- Dec 17 18:50: Medical ID DELETED in Play Console (owner: "delete", then asked for the transaction ID). The ID comes from the owner's 23 Oct 2018 "Developer Registration Fee" receipt (Google Payments email); Play accepts it only without the leading digits, i.e. the part starting with "registration-". The ID itself is deliberately not written here. Restore possible until Dec 24, 2026 (Advanced settings -> App availability -> restore). Module medicalid stays in the repo but must not be shipped again.
