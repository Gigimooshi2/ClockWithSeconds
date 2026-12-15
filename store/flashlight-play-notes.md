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
