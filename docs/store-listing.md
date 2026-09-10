# Play Store Listing Kit — AstroTarot

Working draft for the Play Console listing. All copy here is meant to be
accurate to the app's actual mechanism (weighted-random draw keyed to real
planetary positions) — see `README.md` for the technical description and
`docs/privacy-policy.md` for the data story. Nothing below should overclaim
determinism, prediction, or fate.

## Positioning statement

For astrology-literate tarot readers who want their draws to mean something
beyond a shuffle, AstroTarot is an offline, private tarot app whose card
weights are computed from the real sky at the moment of the reading —
because the odds should come from the actual heavens, not a random-number
generator with no relationship to anything.

## Primary target user

Astrology-literate tarot readers: people who already read cards and already
track transits, and who find a plain shuffle-based tarot app hollow. They
know what a retrograde or a tension aspect is, they'll understand "the sky
sets the odds" without a glossary, and they're the audience most likely to
notice (and reward) an honest mechanism claim over a mystical one.

Secondary: astrology-curious tarot beginners drawn in by the Art Nouveau
presentation, who stay for the "why this card" explanation feature.

## The single sharpest hook

**The sky sets the odds.** Every card is weighted by the real planetary
positions, houses, and aspects for your place and time — computed offline,
on-device, from an actual ephemeris. It's not a deterministic fate machine
and it's not a plain shuffle either: it's tarot with real astrological odds
behind every draw.

## Short description (≤80 chars for Play Console's short-description field)

`Tarot weighted by the real sky. Offline, private, no account needed.`

(79 characters — adjust if Play's counter differs by a character or two.)

## Long description draft

> **AstroTarot — where the sky sets the odds.**
>
> Most tarot apps shuffle a deck at random. AstroTarot doesn't. Every card in
> the Rider–Waite–Smith deck carries a real astrological correspondence — a
> ruling planet, a zodiac sign, a decan, a degree range — and when you draw a
> reading, an offline ephemeris calculates the actual positions of the Sun,
> Moon, and planets for your place and time. Those positions set the weights.
> Cards favored by the current sky are far more likely to come up — not
> guaranteed, weighted. A card can still arrive against the odds, and when it
> does, it's more likely to land reversed, tagged with the retrograde planet
> or tension aspect that explains the resistance.
>
> **How it works**
> - An offline ephemeris computes planet positions, houses, and aspects for
>   any place and time — no internet connection required to draw a reading.
> - Each card is weighted by its real astrological correspondences plus
>   bonuses from active planetary aspects.
> - Cards are drawn by weighted sample, not a flat shuffle and not a fixed
>   formula — the sky sets the odds, it doesn't script the outcome.
> - Tap any card to see exactly which planet or aspect pulled it toward you,
>   or pushed it in reversed.
>
> **Read across time**
> Draw for right now, or anchor a reading to any date and time — a birthday,
> an anniversary, a moment you're curious about. Past readings show what the
> sky was actually doing then; future ones show the planetary climate ahead,
> not a fixed fate.
>
> **Spreads**
> Single card, Three Angles, Seven Planets, and Twelve Houses — spreads built
> around real chart structure, not arbitrary card counts.
>
> **Private by design**
> No account, no login, no ads, no analytics, no third-party data sharing.
> Your location is used only to compute the chart and is stored in your own
> reading history, on your device. The only network request the app ever
> makes is an optional place-name lookup if you type in a location instead of
> using GPS — full details in our privacy policy.
>
> **Art Nouveau design**
> A hand-tuned Art Nouveau interface built for the deck's public-domain
> 1909 Rider–Waite–Smith imagery, with tap-to-reveal card lore and a
> persistent reading history you control.
>
> AstroTarot isn't fortune-telling and it isn't a coin flip either. It's
> tarot with the actual sky behind the odds.

## ASO keyword angles

Group by intent; weave naturally into the short/long description and don't
keyword-stuff.

- **Offline / privacy intent:** offline tarot, no account tarot, private
  tarot app, tarot no ads, tarot no login, no internet tarot
- **Astrology-crossover intent:** astrology tarot, astrology tarot app,
  tarot astrology combined, planetary tarot, transit tarot, natal chart
  tarot, tarot ephemeris
- **Mechanism / differentiator intent:** weighted tarot, tarot reversed
  cards meaning, real sky tarot, tarot houses and aspects
- **Deck / aesthetic intent:** Rider Waite Smith tarot app, Art Nouveau
  tarot, tarot card meanings app
- **Use-case intent:** daily tarot reading, tarot reading by date, past
  reading tarot, tarot spread app

Avoid: "predict the future," "psychic," "fortune telling," "accurate
predictions" — none of these are true of the mechanism and Play's
policy/review teams scrutinize astrology/tarot apps for exactly this kind of
overclaim.

## Screenshot plan (in order)

1. **Identity shot** — Welcome/reading screen in full Art Nouveau dress
   (ornamental border, Gold-on-DimIvory palette) with a drawn card front and
   center. This sells the aesthetic before anything else; most users decide
   in the first screenshot.
2. **The "why this card" moment** — a revealed card with its planetary
   influence badge visible (e.g. "Retrograde ℞" or an aspect symbol),
   annotated with a short caption like *"See exactly which planet called
   this card."* This is the single feature screenshot that differentiates
   from every generic tarot app.
3. **The sky behind the reading** — the chart/planetary-influence display
   (positions, houses, aspects) that a reading is drawn against, captioned
   *"Weighted by the real sky — not a shuffle."*
4. **Spread picker** — showing the four spreads (single card, Three Angles,
   Seven Planets, Twelve Houses) to communicate depth/replayability.
5. **Reading across time** — the date/time picker for past or future
   readings, captioned *"Draw for now, or for any date."*
6. **Reading history** — the persistent history list, captioned to reinforce
   privacy: *"Saved on your device. Never uploaded."*
7. **(Optional) Location entry** — GPS / search / manual entry options,
   captioned *"Works offline. Your location never leaves your phone."*

Feature graphic (1024×500): the Art Nouveau border motif with the tagline
"The sky sets the odds" over a single revealed card.

## Privacy / offline story (for the listing's data-safety-adjacent copy)

- No account or sign-in required, ever.
- No analytics SDKs, no ad SDKs, no crash-reporting network calls.
- Location (fine or coarse) is used only to compute the astrological chart
  for a reading and is saved locally in the on-device reading history —
  never transmitted anywhere.
- The single network-capable feature is optional: searching for a place by
  name uses the device's geocoding service, which sends the typed search
  text (not any saved coordinates) to resolve it to a location. Skip it
  entirely by using GPS or entering coordinates manually.
- Reading history lives in the app's own storage; per Android's default
  backup behavior it may be included in the device's Android backup if the
  user has that enabled at the OS level, which the app does not add,
  disable, or control beyond that OS default (see privacy policy for
  detail).
- Full detail: `docs/privacy-policy.md`, to be hosted at a stable URL and
  linked from the Play Console "Privacy policy" field (required because the
  app requests location permission).

## Open items for the integrator

- Confirm final app category (Lifestyle vs. Entertainment) — affects which
  ASO terms Play weights most.
- Confirm the in-app tagline another agent is setting on the info/welcome
  screen so this listing's hook line matches it verbatim.
- Fill in the privacy policy's hosting URL, contact email, and effective
  date placeholders before submission.
