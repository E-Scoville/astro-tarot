# Getting Astro Tarot onto Google Play

Checked against Google's published rules on 22 December 2026. Google's wording in
the Play Console wins wherever it differs from this page.

## Already in the code

- App icon, plus the two listing graphics in `docs/store-assets/` (512 x 512 icon
  and 1024 x 500 feature graphic).
- Android version target (API 36), which is what Google requires of new apps since
  31 August 2026.
- Purchase library 9.1.0. Google stopped accepting version 7 on 31 August 2026.
- Release builds that shrink the app, and sign it once a key exists.
- `keystore.properties`, `*.jks` and `*.keystore` are ignored by git.

## Your steps, slowest first

### 1. Open a developer account

Sign up at https://play.google.com/console/signup and finish the identity check.
Also set up a payments profile, which selling the unlock requires.

### 2. Line up 12 testers

A personal account opened after 13 November 2023 has to run a closed test with at
least 12 people opted in for 14 days in a row before it can publish. If someone
leaves and rejoins, their 14 days start again, so recruit a few spares. Each
tester needs an Android phone and a Google account.

### 3. Make the signing key

In Android Studio:

1. Build > Generate Signed App Bundle or APK > Android App Bundle > Next.
2. Under "Key store path", choose **Create new**. Save it *outside* the project
   folder, for example `C:/Users/you/keys/astrotarot-upload.jks`.
3. Use the alias `upload`, a validity of 25 years or more, and strong passwords.
4. Save the file and both passwords in a password manager, plus one offline copy.

Accept **Play App Signing** when Google offers it. Google then holds the main key
and can replace yours if it is ever lost.

### 4. Build the file Google takes

The same Android Studio wizard finishes by building the bundle (choose `release`).

To do it from a terminal instead, copy `keystore.properties.example` to
`keystore.properties`, fill it in, and run `gradlew.bat :app:bundleRelease` (on
Mac or Linux, `./gradlew :app:bundleRelease`). The result is
`app/build/outputs/bundle/release/app-release.aab`.

Every upload needs a higher `versionCode` in `app/build.gradle.kts` than the last.

### 5. Upload to internal testing, then add the purchase

1. Create the app in the Play Console and upload the bundle to **Internal testing**.
2. Create a one-time product with the ID `full_sky_unlock`. It has to match exactly,
   because the app looks it up by that name. The planned price is $5.99 (see
   `docs/monetization.md`).
3. Add your own Google account as a license tester, so test purchases are free.

### 6. Try the internal-testing install on your phone

Shrinking can break things that work in Android Studio, so check this version:

- [ ] All card images appear, including in Twelve Houses.
- [ ] Bronze temple is the sound set at first, and each planet's voice lands with its thread.
- [ ] The background music plays on for two minutes with no click or gap.
- [ ] In a Twelve Houses draw, the bowls overlap without turning to mud.
- [ ] Settings > Sound set: each choice plays a few notes, and is still chosen after reopening the app.
- [ ] Music stops when you leave the app, and stays off if a podcast was playing.
- [ ] A saved reading is still there after closing and reopening the app.
- [ ] The daily reminder arrives and opens the app.
- [ ] Buying, cancelling and restoring the unlock all behave.
- [ ] The new icon looks right on the home screen, themed icons included.

### 7. Host the privacy policy

Replace both `[CONTACT EMAIL]` markers in `docs/privacy-policy.md`, update the
date, and delete the note at the top. The address will be public, so a separate
one is better than your personal inbox. Then put the page at a public web address,
such as GitHub Pages.

### 8. Confirm the sound licences

Open the two Pixabay pages named in `docs/audio-attribution.md` and check that the
licence still allows commercial use.

### 9. Fill in the Play Console forms

- **Category:** Lifestyle or Entertainment, your call.
- **Ads:** none. **Children:** not the target audience.
- **Data safety:** location, birth details and readings never leave the phone, so
  Google doesn't count them as collected. The one judgement call is place search,
  which sends the typed place name to Android's lookup service. The cautious answer
  is to declare *Approximate location* as collected, optional, for app
  functionality, and not shared.
- **App access:** tell reviewers which features sit behind the paid unlock.
- **Screenshots:** at least two. Take them once the new design is in the app.

### 10. Closed test, then production

Move the build to **Closed testing**, invite the 12 or more testers, and wait out the
14 days. Then choose **Apply for production** on the Dashboard. Google says it usually
reviews applications within seven days.

## Rule sources

- [Testing requirement for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- [Target API level](https://developer.android.com/google/play/requirements/target-sdk)
- [Purchase library deadlines](https://developer.android.com/google/play/billing/deprecation-faq)
- [Data safety form](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
