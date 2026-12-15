# Flashlight 2.0: getting "Simple Flashlight" back on Google Play

Written 15 Dec 2026 by the cloud session that remade the app (branch `claude/jolly-wozniak-9fzrfk`
here and in `Gigimooshi2/test-app`, where `apps/flashlight/` has the phone's APK and the two bundles).

## Where things stand

- Old listing: **Simple Flashlight**, package `com.SimpleFlashLight.gigim.SimpleFlashLight`, last update
  21 Feb 2020, **removed by Google on 15 Apr 2024** because the Data safety form was missing (warning
  12 Mar 2024). As read from Play Console by the SUIT session on 15 Dec 2026.
- The old source is in no repository. The remake is module `flashlight` here: new code, no ads, no
  permission, no internet. 10 checks pass (`gradle :flashlight:testDebugUnitTest`, Robolectric). Not yet
  run on an emulator or a phone by this session: `scripts/emu-test6.sh` has no flashlight part.
- **The original signing key is not here.** This repository holds no keys, and the cloud session has
  none. Nothing was signed for Play. Two unsigned bundles are built (in test-app, `apps/flashlight/`):
  - `flashlight-2.0-old-package-unsigned.aab`: package `com.SimpleFlashLight.gigim.SimpleFlashLight`,
    versionCode 100, for the old listing.
  - `flashlight-2.0-new-package-unsigned.aab`: package `com.suit.flashlight`, versionCode 100, for a
    new listing if the old one cannot be updated.

## Which way: old listing or new app

Open the old app in Play Console, **Test and release > App integrity > Play app signing** (Hebrew console:
"תקינות האפליקציה"):

1. **Play app signing is on, and the upload key is the SUIT upload key**: sign the old-package bundle
   with it and upload. Done.
2. **Play app signing is on, but the upload key is one from 2020 that is lost**: on that page,
   "Request upload key reset", and give it the certificate of the SUIT upload key
   (`keytool -export -rfc -keystore <upload key> -alias <alias> -file upload_certificate.pem`).
   Google answers by email, and the new key works about two days later. Then as in 1.
3. **Play app signing is off** (the app is signed with a key of the owner's from 2020): only that
   keystore can update it. If the owner still has the file from 2020 (an Android Studio `.jks`), sign
   with it. If it is lost, the old listing cannot be updated by anyone: publish the new-package
   bundle as a new app, and leave the old one removed.

If Play refuses versionCode 100 as not higher than the old one, rebuild with a higher number:

    gradle :flashlight:bundleRelease -PflashlightAppId=com.SimpleFlashLight.gigim.SimpleFlashLight -PflashlightVerCode=<number>

## Data safety answers (no data collected)

`store/kits-dec15/flashlight/data_safety.csv` is the import file: the template of the earlier kits with
every answer cleared and the first one set to false. It was not tried in Play Console; if the import
objects, answer by hand, which is one question:

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |

With "No", Play asks nothing more (no encryption, deletion or data type questions) and the store page
reads "No data collected" and "No data shared with third parties". This is true of the app: no
internet permission, no ads SDK, no analytics; its only stored data are its own settings on the phone.

Privacy policy link (Play asks for one from every app): the SUIT page, `https://sites.google.com/view/suit-apps`.
The page's text is about apps with ads; a line for Flashlight would be right: "Flashlight shows no ads
and collects no data." Editing that page needs the owner's OK, as before.

## The other declarations (App content)

| Page | Answer |
|---|---|
| Ads | **No, my app does not contain ads** (the other SUIT apps say yes; this one differs) |
| App access | All functionality is available without special access |
| Content rating (IARC) | Category Utility; every question No. Expect "Everyone" / PEGI 3 |
| Target audience | The same age groups as the other SUIT apps |
| Advertising ID | **No**, the app does not use an advertising ID (the manifest has no `AD_ID` permission) |
| Government apps, Financial features, Health, News | No / none |
| Permissions declarations | None are asked for: the app requests no permission at all |

## Target SDK and policy fixes, and what the build already does

- **Target API level**: the 2020 build targeted an old Android, which is also why it was "unavailable to
  new users on newer Android versions". 2.0 targets API 36 (Android 16), minSdk 24, like the other SUIT
  apps. Uploading it clears that.
- **Camera permission**: old flashlight apps asked for CAMERA. 2.0 uses the torch API, which needs no
  permission, so the manifest declares none (only `camera.flash` as an optional feature, so phones
  without a flash can still install it for the screen light).
- **Data safety**: above.
- **Removed status**: an app removed for a missing declaration comes back by fixing the declaration and
  sending a compliant update for review. The "policy changes waiting to be sent for review" that the
  console shows go out in the same "Send for review".
- **Strobe**: the listing text carries a line of caution about flashing light.
- 64-bit, foreground services, exact alarms, background location: not applicable (no native code, no
  services).

## Listing

- Texts (English): `store/listings.json`, key `flashlight`. No translations of the listing were made.
- `store/kits-dec15/flashlight/`: `icon-512.png`, `feature.png` (1024x500), four screenshots
  (1233x2400, drawn by the checks, not taken on a phone).
- Category: Tools.

## What the owner still has to do in Play Console

1. Look at App integrity (above) to learn which of the three cases it is. This decides old listing or new app.
2. Upload the signed bundle as a new production release; notes: `<en-US>Rebuilt from scratch: light at once, SOS, strobe, screen light, home-screen button. No ads.</en-US>`
3. App content: Data safety (import the CSV or answer No), Ads = No, and the rest of the table.
4. Publishing overview: "Send changes for review" ("שליחת השינויים לבדיקה").

## 16 Dec 2026, 00:05-00:25: what the SUIT session did (branch merged into main)

- **The old package is `com.SimpleFlashLight.gigim.SimpleFlashLight`** (capital L twice), read from Play Console. The spelling
  with a small l, used above at first, is another package and Play would refuse it. Old version codes: 1, 2, 3 (2.1, the
  live one until the removal), 5 (5.0). The build for the old listing is versionCode 100, versionName **6.0**
  (`-PflashlightVerName=6.0`), so it does not read as a step back from 2.1 and 5.0.
- CI: `batch6.yml` has a new input `props`; run 49659146822 with `mods=flashlight` and
  `props=-PflashlightAppId=com.SimpleFlashLight.gigim.SimpleFlashLight -PflashlightVerCode=100 -PflashlightVerName=6.0`.
  Bundle 39 KB, the 10 unit checks pass, emulator test green on API 26 and 34, no crash:
  - API 34 (emulator has a flash): opens "On"; the button gives Off and On; SOS, Strobe (speed row), Steady; the home-screen
    button's broadcast turns it off; Hebrew is mirrored right; with "turn on when the app opens" off it opens Off. 0 permissions.
  - API 26 (no flash): "This phone has no flash. Use the screen light."; the button opens the screen light.
  - Not checked by the test: the screen light's colour buttons (Android's own "Viewing full screen" tip covered them), and
    whether a real torch shines (no emulator can tell). The owner's phone has the preview build of the same code.
- Signed with the SUIT upload key: workspace `up/aab/simpleflashlight-v100.aab`.
- **Upload tried and refused by Play** (draft release 3 of the production track, which existed empty since 2020):
  "signed with the wrong key", wants SHA1 D9:69:BC:D0:..., got 2C:2C:4B:A8:... The package name was accepted.
- **Upload-key reset**: the dialog on `/keymanagement` is open in the owner's Chrome with the reason "I lost my upload key"
  chosen. Left for the owner: choose the certificate file (`~/Downloads/ClockWithSeconds-signing/upload_certificate.pem`, the
  SUIT upload key's certificate) and press "שליחת הבקשה". Not sent yet as of 00:25. Google mails when the new key starts to work.
- App content shows **7 declarations to fill**: Data safety, Financial features, Health apps, Privacy policy, App access,
  Advertising ID, Government apps. Not filled yet: the Mac stopped answering at 00:12.
- Still to do after the reset is approved: upload the bundle to draft release 3, notes, the 7 declarations (+ check Ads = No),
  store listing from `store/kits-dec15/flashlight/` if the owner says yes, send for review.

### 16 Dec 2026, 00:22: the owner's answers (in chat)
- "I allow you": Claude may choose the certificate file in the upload-key reset form and press "שליחת הבקשה" itself.
  This covers the public certificate of the SUIT upload key only (`up/flashlight/suit_upload_certificate.pem`), for this
  one form. Key files (.jks) and passwords still never go through the browser.
- "yes": replace the old Simple Flashlight store page (texts, icon, feature graphic, screenshots) with the kit in
  `store/kits-dec15/flashlight/` and `store/listings.json` (key `flashlight`) when the update is sent for review.
- Chrome on the Mac did not answer between 00:12 and 00:25 (the desktop app did), so none of this is done yet.

### 16 Dec 2026, 00:26-00:45: Play setup done except the key
- Chrome had been closed on the Mac; the owner reopened it. The reset dialog was opened again (reason "I lost my upload key").
  **Claude's upload tool refuses every .pem file**, so the certificate was NOT attached; the dialog is left open in the tab
  "חתימה על אפליקציות | Simple Flashlight" for the owner: choose `~/Downloads/ClockWithSeconds-signing/upload_certificate.pem`,
  press "שליחת הבקשה". Do not rename the file to get around the tool.
- App content, all saved ("ready to send for review"): Data safety = no data collected / not shared; privacy policy
  https://sites.google.com/view/suit-apps; Financial features = none; Health = none; Government = No; Advertising ID = No;
  App access = no restricted parts; **Ads changed from Yes to No** (the 2020 build had ads). Target audience was already
  13-15, 16-17, 18+ (left as it was). Content rating from Feb 2020 left as it was.
- Store listing (owner said yes), saved: title kept "Simple Flashlight"; short "Bright flashlight that turns on the moment
  you open it. No ads, no permissions." (79 chars; the kit's text was 81); full text from listings.json; new icon, feature
  graphic and phone screenshots 1-4 in that order; old ones removed from the slots; AI labels: none. English only.
- `/publishing` shows "שליחת 10 שינויים לבדיקה". **Not sent**: these answers describe the new build, and the listing still
  holds the 2020 build (with ads) until the new bundle is in. Send only after the bundle is uploaded to draft release 3.
- Next, once the upload key SHA-1 on `/keymanagement` is 2C:2C:4B:A8...: upload `up/aab/simpleflashlight-v100.aab` to draft
  release 3 (`tracks/4698919694083981271/releases/3/prepare`), name "100 (6.0)", notes
  `<en-US>Rebuilt from scratch: light at once, SOS, strobe, screen light, home-screen button. No ads.</en-US>`, then send for review.

### 16 Dec 2026, 00:39: upload-key reset requested by the owner
- The owner attached the certificate (a copy was put at `~/Downloads/FLASHLIGHT-upload_certificate.pem`) and sent the request.
- Play Console, `/keymanagement`: "מפתח ההעלאה החדש עובר עיבוד וייכנס לתוקף בתאריך 18 בדצמבר 2026 בשעה 0:39."
- Follow-up scheduled for 18 Dec 09:30 (Israel): upload the bundle to draft release 3 and send all changes for review.
