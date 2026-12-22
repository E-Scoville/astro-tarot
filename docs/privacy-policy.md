# Privacy Policy — AstroTarot

**Effective date:** 9 September 2026
**Contact:** [CONTACT EMAIL — see note below]

<!--
  NOTE (not part of the published policy): choose a contact address you're
  willing to expose publicly (Play requires a reachable contact). A dedicated
  alias such as privacy@astrotarot.app is preferable to a personal inbox.
  Replace both [CONTACT EMAIL] placeholders before hosting this file, then
  delete this comment.
-->


This policy describes what AstroTarot ("the app") collects, why, and how you
can remove it. AstroTarot has no user accounts, no analytics, no
advertising, and no third-party data sharing of any kind. Everything below
reflects the app's actual behavior as implemented — it is not a template.

## Summary

- No account or sign-in. No analytics or crash-reporting SDKs. No ads.
- Location data is used only to calculate an astrological chart and is
  stored **only on your device**, inside your own reading history.
- If you use the optional birth chart feature, your birth date, time, and
  place are stored **only on your device**, kept separate from your reading
  history, and excluded from Android's device backup.
- The app never sends your location, your readings, or any personal data to
  a server that we or anyone else operates. We do not have a server.
- The only information the app itself sends off your device is a place name you
  voluntarily type when searching for a city or your birthplace, which is sent to your
  device's built-in geocoding service to look up its coordinates. Your
  actual saved location and readings are never included in that request.
- If you buy the optional Full Sky unlock, Google Play handles the payment. The
  app only learns whether you own it.
- You can delete any or all of your data at any time from within the app,
  or by clearing the app's storage in Android settings.

## What the app collects and why

### Location (fine or coarse)

AstroTarot asks for the `ACCESS_FINE_LOCATION` and/or `ACCESS_COARSE_LOCATION`
permission so it can calculate the positions of the planets, houses, and
aspects for the place where you're taking a reading. This is the core
mechanism of the app — a reading anchored to Tokyo produces a different
chart than one anchored to Denver.

Location is optional. You can:

- grant location permission and use your device's current GPS position,
- decline it and search for a place by name instead, or
- decline it and enter latitude/longitude manually.

Whichever method you use, the resulting coordinates are used **on-device**
to run the offline ephemeris calculation and are then saved, along with the
reading itself, in your local reading history (see below). They are never
transmitted to us or to any third party.

### Reading history

Each reading you save — the date, time, and coordinates it was drawn for,
the cards, and the sky (planetary positions and aspects) at that moment — is
written to a single file in the app's private storage on your device. This
history persists until you delete individual readings or clear the app's
data; nothing is uploaded.

This file is **excluded from Android's device backup** (both cloud backup and
device-to-device transfer), so readings do not move to a new phone and no copy
of them is made in your Google Account.

### Your birth chart (optional)

If you turn on the optional "Your birth chart" feature, the app asks for your birth
date, time, and place (exact latitude/longitude, the birth instant, and the
timezone you entered it in) so it can compute your natal chart **on-device**
and weight readings against it. This is entirely optional — the app works
fully without it, and it is off until you explicitly enter your birth data
and enable it.

Your birth data is:

- stored **only on your device**, in its own local storage separate from
  your reading history;
- never transmitted anywhere, apart from the place name if you search for your
  birthplace (see below) — it is used solely to run the same on-device
  ephemeris calculation described above, against your birth moment instead
  of (or alongside) a reading's moment;
- **excluded from Android's device backup** (both cloud backup and
  device-to-device transfer), because it is unusually sensitive. This exclusion is enforced at the OS level via the
  app's backup rules, not left to your own backup settings.

You can delete your birth data at any time with **"Forget my birth data"**
in the "Your birth chart" section of the app, which immediately and permanently
removes it from local storage. Clearing the app's storage in Android
settings (see [Data retention and deletion](#data-retention-and-deletion))
also removes it, along with everything else.

### Place-name search (optional)

If you search by name for a city or for your birthplace, instead of using
GPS or manual coordinates, the app sends the text you typed to your
device's built-in geocoding service (Android's `Geocoder` API) to resolve it
to a latitude/longitude. This is the only network request the app itself
makes; purchases go through Google Play (see below). Only the search text you typed is sent — never your GPS location,
your saved coordinates, or any reading data. This lookup is skipped
entirely if you use GPS or enter coordinates by hand.

### Purchases (optional)

The Full Sky unlock is sold through Google Play, which processes the payment
under Google's own privacy policy. The app never sees your card or payment
details. It asks Google Play whether you own the unlock, and stores that answer
on your device.

## What the app does not do

- It does not collect your name, email, or any account identifier — there
  is no account.
- It does not include analytics, telemetry, or crash-reporting libraries.
- It does not include advertising libraries or ad identifiers.
- It does not sell, rent, or share any data with third parties, because it
  does not transmit data to any server it operates in the first place.
- It does not use your data for any purpose beyond generating and saving
  the reading you asked for.

## Data retention and deletion

You control your data directly:

- **Delete a single reading:** remove it from within the app's reading
  history screen.
- **Delete your birth data:** use "Forget my birth data" in the "Your birth chart"
  section of the app.
- **Delete all app data:** on Android, go to Settings → Apps → AstroTarot →
  Storage & cache → Clear storage (wording varies by Android version). This
  permanently removes the reading history file and any other on-device app
  data immediately.
- **Uninstalling the app** removes all of its local data from your device.

Because AstroTarot has no server, there is no remote copy for us to delete
on your behalf beyond what is described above — deleting the data on your
device (or letting Android's backup age out per your own Google Account
settings) is the complete deletion process.

## Children's privacy

AstroTarot does not knowingly collect personal information from children
and has no mechanism to collect any personal information from anyone, since
it has no accounts and no server-side collection.

## Changes to this policy

If this policy changes, the effective date above will be updated and the
revised policy will be posted at the same URL.

## Contact

Questions about this policy or the app's data handling can be sent to
[CONTACT EMAIL].
