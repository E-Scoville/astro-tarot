# astro-tarot

An Android tarot app that draws from the real sky. Instead of a plain shuffle,
each card carries a weight derived from the actual positions of the planets
at the moment (and place) of your reading — the sky sets the odds, not a
coin flip.

## How it works

An offline ephemeris calculator computes planet positions, houses, and aspects
for any place and time (GPS, searched location, or manual coordinates;
present, historical, or future dates). Each card in the Rider–Waite–Smith deck
is weighted by its astrological correspondences — ruling planet or sign for
the Major Arcana, decans for the numbered minors, degree ranges for the
courts, elements for the aces — plus bonuses from active aspects.

The reading itself is a **weighted-random draw**: cards favored by the current
sky are far more likely to be pulled, but the draw is never rigged to a
single deterministic outcome. A card can still arrive despite low planetary
weight; the lower its weight, the higher the odds it lands **reversed** — a
probability roll, tagged with the retrograde planet or tension aspect that
best explains the resistance.

## Structure

- **`engine/`** — pure Kotlin module: ephemeris calculator, aspect
  calculation, card weighting, and spread logic. No Android dependencies;
  fully unit-tested.
- **`app/`** — Jetpack Compose UI in an Art Nouveau style: spread picker
  (single card, Three Angles, Seven Planets, Twelve Houses), tap-to-reveal
  card lore, planetary influence display, and persistent reading history.

## Building

Standard Gradle Android build: `./gradlew :app:assembleDebug`. Tests:
`./gradlew :engine:test :app:testDebugUnitTest`.

Publishing: see [docs/release-steps.md](docs/release-steps.md).
