# Vision — Astro Tarot

Status: strategy document. Nothing here is committed work; it is a map of where
the product could go, grounded in the engine that already exists. Every idea
below is annotated with what it would actually take, and flagged where it would
strain the app's founding ethos (offline, private, no accounts, no AI, honest
mechanism). Pure speculation is labeled as such.

The north star is unchanged: **the sky sets the odds.** Astro Tarot's whole
reason to exist is that it computes the *real* sky and lets it weight a real
deck, on-device, honestly. Every feature we add should make that engine do more
of what only it can do — not bolt on things a hundred other tarot apps already
have.

---

## What the engine can already do (the raw material)

Read before proposing anything, because most of the good ideas are cheap only
because this is already here:

- **A full offline ephemeris** (`engine/.../data/LocalEphemerisCalculator.kt`)
  that computes positions for the Sun, Moon, and eight planets — longitude,
  zodiac sign, Whole-Sign house, and retrograde state — for **any latitude,
  longitude, and instant**, past or future. It is Meeus-based and has no time
  horizon of its own; the "date range" limit in the monetization plan is a
  *product* gate, not an engine one.
- **Ascendant and Midheaven** for any place and time
  (`calculateAscendant` / `calculateMC`).
- **A full aspect calculator** (`engine/.../domain/AspectCalculator.kt`,
  `AspectType` in `Models.kt`) — conjunction, sextile, square, trine, opposition,
  with orbs and harmonious/tension classification.
- **A weighting engine** (`TarotAstrologyEngine`) that scores all 78 cards
  against a set of transits + aspects, tracks the top-contributing planet per
  card, and rolls reversals from a card's standing *within the current sky*.
- **A rich, structured history** (`ReadingHistoryStore` / `ReadingRecord`):
  every saved reading already stores the **entire sky it was drawn against** —
  all positions, all aspects, Ascendant, MC — not just the cards. This is a
  personal astrological dataset sitting on the device, and today the app does
  almost nothing with it beyond re-display.
- **A teaching surface** (`PlanetLore.kt`, `InfoScreen.kt`): tap-to-reveal lore
  for every planet, aspect, and retrograde, written in a consistent "attributed
  to the tradition" voice.

The recurring theme below: the engine can already compute far more than the UI
currently exposes. Most of Part 1 is *surfacing latent capability*, not building
new math.

---

## Part 1 — Product features that deepen the core loop

### The flagship: "Your Sky" — a personal natal layer

**The one bet.** Today every reading is drawn against *the sky right now*. The
single highest-leverage move is to also draw it against *your* sky — the chart
of your birth moment — so a reading becomes the sky as it touches **you**,
which is what astrology actually is in practice.

Why this is the flagship and not just another feature:

- **The engine already does it.** A natal chart is nothing but
  `LocalEphemerisCalculator.calculate(birthLat, birthLon, birthInstant)` — the
  exact call the app makes every reading. Storing one birth moment gives us a
  full natal chart for free. No new astronomy.
- **It unlocks the real mechanism of astrology: transit-to-natal.** The aspect
  calculator already finds angles between planets in a set of positions. Feed it
  *today's planets plus your natal planets together* and it will surface the
  aspects transiting planets are making to your birth chart — transiting Saturn
  square your natal Sun, transiting Jupiter on your natal Moon. Those are the
  contacts a practicing astrologer reads. Folding them into the weight table
  (a natal-contact bonus alongside the existing transit and aspect bonuses)
  turns a generic daily sky into a genuinely personal one. This is a weighting
  extension, not a rewrite.
- **It is a moat no generic tarot app can cross.** "The sky sets the odds"
  becomes "*your* sky sets the odds." Nobody with a shuffle can answer that.
- **It honors the ethos completely.** Birth data is the most sensitive input the
  app will ever hold, and it never has to leave the device — the whole point of
  the offline engine is that this is pure local math. That is a *selling point*,
  not a compromise: "your birth chart never leaves your phone" is a promise the
  competition (cloud astrology apps) structurally cannot make.
- **It renews naturally.** Transits to a fixed natal chart change every single
  day. Unlike the current premium content (two fixed spreads, an uncapped date
  range), a natal reading is legitimately different tomorrow — which is what
  makes it a strong anchor for a second purchase (see Part 2), *without* needing
  a subscription to justify it.

Scope discipline: store exactly one birth moment (date, time, place) with an
honest "unknown birth time" path (no Ascendant/houses, planets only — the
tradition handles this gracefully). Show the natal contacts in the existing
tap-to-reveal reveal panel ("this card was called by transiting Venus crossing
your natal Moon"). Ship the *reading* value before any full birth-chart-wheel
visualization; the wheel is a nice-to-have, the weighting is the product.

### Transit-aware daily draw ("Today's Sky") — quick win

A one-tap "draw for right now, where I am" on the welcome screen, optionally
with a single sentence naming the day's loudest feature straight from the engine
(the tightest aspect, or a station: "Mercury turns retrograde today" — the
`isRetrograde` flag already knows). No new engine work; it is a shortcut over
the existing single-card path plus one honest sentence pulled from data the
reading already computed. Respects the "no anxiety notifications" guardrail
because it states what the sky *is*, not what you should fear.

### "The Sky Right Now" — live mode

A calm, non-reading view of the current chart: where the planets are, what
aspects are live, what is retrograde — the engine's output shown for its own
sake, in the Art Nouveau dress. It reinforces that the numbers are real (you can
watch the Moon change signs), gives astrology-literate users a reason to open the
app on days they do not want a reading, and is a natural home for the natal
overlay once "Your Sky" ships. Pure surfacing of existing computation.

### Ephemeris-driven journaling & pattern insight — quick-ish win, high distinctiveness

The history store already holds every past sky. That means the app can find
*real* patterns in a user's own readings with nothing but local computation and
no AI:

- "**The Tower** has come to you four times — three of them with Saturn in an
  angular house." (Group saved cards by a saved-sky feature.)
- "You draw more reversals when the Moon is waning." (Reversal rate vs. a saved
  sky property.)
- "You keep drawing Cups when Venus is retrograde."

These are honest, verifiable, computed from data the user already owns — the
antithesis of AI-generated horoscope filler. It also gives the reading history a
reason to grow (which quietly strengthens the "uncapped history" premium value).
A short freeform note field per reading (the classic tarot journal) is the small
companion piece and needs no engine at all.

### Teaching moments — turn each draw into an astrology lesson (quick win)

The lore system already explains *what* a planet or aspect is. Extend it so the
reveal for a specific card explains *why this card, in this sky*, in plain terms:
"Mars is in its angular tenth house and rules the Tower — that is why it rose."
The data is already attached to every `WeightedCard` (`primaryInfluence`,
`reversalMarker`); this is a copy/UI layer that converts the app's honesty into
an onboarding for the astrology-curious secondary audience named in the store
listing — the people who "stay for the why-this-card explanation." Nearly free,
and directly grows the addressable audience.

### Ritual & notification hooks — proceed only within the guardrails

There is real, honest value in an *opt-in* "the sky has shifted" nudge — a
planet changing sign, a station, a New/Full Moon — because those are true events,
not manufactured urgency. But the monetization doc's **"no anxiety
notifications"** rule is a hard constraint, and it is correct. Any notification
must state a fact the user asked to know ("The Moon is full tonight"), never
engineer fear or FOMO ("unlock now"). If we cannot build it in that spirit, we
do not build it. Framed right, a quiet almanac-style nudge deepens the ritual
without betraying the ethos.

### Shareable artifacts — quick win, privacy-safe if done locally

Render a finished reading — card, its planetary influence, the Art Nouveau frame
— to an image the user can save or share. Done entirely with on-device rendering
(no upload, no server), it is a growth lever that stays inside the privacy
promise. **Guardrail:** the shareable image must contain only what the user
chose to draw; it must never include birth data or location. Sharing is the
user's deliberate act, not a default.

### A second deck — big bet, gated by art

The weighting engine is deck-agnostic: it keys off each card's astrological
correspondences (`associatedBody`, `associatedSign`, decan/degree ranges), not
its artwork. A second deck is therefore an *asset + correspondence-table*
project, not an engine one. The natural candidate is a **Thoth-tradition deck**,
whose astrological attributions are even more explicit than RWS — a strong fit
for the engine's logic. **The real cost and risk is art:** the current RWS
imagery is public-domain (1909); a Thoth or any modern deck is *not*, so this
means commissioning or licensing original Art Nouveau card art. That is a budget
and timeline decision, not a code one — flagged here honestly as the reason this
is a big bet rather than a quick win.

---

## Part 2 — Monetization streams beyond the one-time unlock

Ground rule inherited from `docs/monetization.md`, and endorsed here: **this app
does not run a subscription.** The reasons in that doc are sound — the content
does not renew in a way that costs us anything (even natal transits are computed
locally, so there is no server, no feed, no recurring cost to fund), and trust is
worth more than ARPU in a reflection/anxiety-adjacent category. Every stream
below is therefore a **one-time purchase** unless explicitly flagged, and each is
rated for fit.

### Strong fit

- **Natal module ("Your Sky") — the flagship as a paid tier.** This is the best
  monetization idea in the document because it is also the best *product* idea.
  It is a genuine, deep, ongoing-value feature (a new personal reading every day)
  that costs the user nothing recurring and costs us nothing to run. Two honest
  ways to price it: fold it into a single richer "Full Sky" unlock as the
  headline reason to buy, **or** ship it as a distinct second one-time unlock for
  users who already bought Full Sky. Recommendation: make it the *anchor* of the
  paid offering — it is a far stronger pitch than "two more spreads."
- **Spread packs — one-time.** New spreads that use chart structure the engine
  already understands (a Lunar-phase spread, a relationship/synastry spread once
  natal exists, a decan spread). Cheap to build (spreads are pure data —
  `Spreads.kt`), and they extend the exact axis (spread complexity) the current
  gate already lives on. Natural, low-risk incremental revenue.

### Reasonable fit

- **Grimoire / print export — one-time unlock.** A "keep this reading forever"
  export: a beautifully typeset PDF of a reading with its chart, or a bound
  export of a stretch of the journal. It suits a reflective user who wants an
  artifact of a meaningful reading, plays to the Art Nouveau craft, and is a
  one-time "unlock export" purchase. Middle-priority: real but not a headline.
- **Additional decks — one-time per deck.** Fits the audience, but see the art
  cost/licensing caveat in Part 1. Only pursue once there is enough of an
  installed base to amortize commissioned art. Big bet, not a quick win.

### Weak fit / approach with caution

- **A "Pro" subscription — do not.** There is no genuinely renewing, cost-bearing
  service here to justify it, and it would directly contradict the trust ethos
  the app is built on. Named here only to close the door deliberately.
- **An honest "supporter" tip — optional, low priority.** A no-strings "buy the
  developer a coffee" that unlocks nothing gated (so it can never read as a dark
  pattern) fits the indie ethos. Small money; include only if it never muddies
  the honest one-time-unlock story.
- **Physical / merch tie-ins (print-on-demand cards, a physical deck) —
  speculative, separate business.** Genuinely appealing given the art, and a
  natural extension of a commissioned deck, but it is a fulfillment/logistics
  business with different economics and risk. Park it as a "someday, if a deck
  lands and the art is ours" idea, explicitly labeled speculation.

---

## Part 3 — Sequencing: quick wins, big bets, and the one flagship

**Quick wins (weeks, mostly surfacing existing computation, no new astronomy):**

1. Teaching-moment copy in the card reveal (grows the astrology-curious
   audience; nearly free).
2. "Today's Sky" one-tap daily draw.
3. Local shareable reading image (privacy-safe growth lever).
4. Reading journal note field + first pattern insights over saved-sky history.
5. "The Sky Right Now" live view.

**Big bets (real investment):**

- **"Your Sky" natal layer** — modest engine work (reuse the ephemeris for the
  birth moment; extend the weight table with transit-to-natal contacts), real
  product and UX design, and the emotional-trust care that sensitive birth data
  demands. This is the one that changes what the app *is*.
- **A second (commissioned) deck** — gated by art budget and licensing, not code.
- **Grimoire/print export** — moderate build, nice margin on a one-time unlock.

**The one flagship I would bet on: "Your Sky" — the personal natal layer.**

It is the rare idea that is simultaneously (a) cheap in engine terms because the
ephemeris already computes birth charts, (b) impossible for any generic tarot app
to copy, (c) a perfect expression of the founding promise — "*your* sky sets the
odds" — (d) fully compatible with offline/no-account/no-AI/privacy, turning the
most sensitive possible input into a privacy *boast* rather than a liability, and
(e) the only feature that gives the paid tier genuine, renewing, honest value
without ever needing a subscription. Everything else on this page is worth doing;
this is the one that decides whether Astro Tarot stays a clever shuffle
alternative or becomes the personal astrology-tarot instrument only this engine
can be.

---

## Post-Your-Sky: what's next (2026-09-10)

"Your Sky" has shipped. The engine now folds transit-to-natal contacts into the
weight table (`calculateNatalAspectBonus` in `TarotAstrologyEngine`, bounded by
`MAX_NATAL_BONUS`), gated behind the Full Sky unlock + an on-device birth chart +
a per-draw toggle (`NatalStore`, wired through `MainActivity`'s
`natalChartProvider`). Also shipped since the last pass: the shareable "why this
card" reveal (`ShareCard.kt`), honest messaging, WebP art, real Play Billing, and
a raft of correctness/UX fixes. The natal anchor is in place. So the question is
no longer "how do we make it personal" — it's "now that it's personal, why does
anyone open it *tomorrow*?"

That question exposes the one structural hole in the whole product.

### The thing I would build next: **"The Daily Sky" — a once-a-day ritual, anchored to Your Sky, with an opt-in almanac notification.**

**Why this and not anything else.** Astro Tarot today has *no reason-to-return
mechanism whatsoever.* There is no WorkManager, no AlarmManager, no notification
channel, not even a `POST_NOTIFICATIONS` permission in the manifest — I checked.
Every session is cold-started by the user deciding, unprompted, to open the app.
For a reflective app that lives or dies on becoming a small daily habit, that is
the single highest-leverage gap on the board. Everything else in this document —
pattern insight, teaching moments, a second deck, more monetization — is a
*depth* play for people who already come back. None of them matter if nobody
comes back.

And here is the part that makes it the right move *specifically now*: **Your Sky
is the feature that finally makes daily return worth it.** The old daily draw was
"the sky, generically." A natal-weighted draw is legitimately different every
single day, because transits to a fixed birth chart change every day — the last
vision pass called this out as the reason Your Sky "renews naturally." We built
the thing whose whole virtue is that it's new tomorrow, and then gave the user no
tomorrow-shaped surface to consume it on. The Daily Sky is the missing other half
of the feature we just shipped. Building the anchor without the loop that spends
it daily leaves most of Your Sky's value on the table.

**What it is, concretely:**

- **A first-class "Today" surface.** One tap on the Welcome screen: *Draw today's
  sky, where I am* — and, for Full Sky owners with birth data, *as it touches
  you*. It's a shortcut over the existing single-card path (`Spreads` +
  `EngineReadingBuilder`), not new astronomy. One draw per day, framed as a
  ritual rather than an infinite slot machine — the once-a-day cadence is itself
  the anti-anxiety design.
- **An honest almanac line, straight from the engine.** The day's loudest true
  fact: a station (`isRetrograde` already knows), a sign ingress, a Moon phase,
  the tightest live aspect — or, for Your Sky owners, *the tightest transit-to-
  natal contact* ("Transiting Venus is crossing your natal Moon today"). The
  `AspectCalculator.calculateTransitNatal` output that already drives the
  weighting is sitting right there, unused for display.
- **An opt-in daily notification, inside the guardrails.** `docs/monetization.md`
  forbids anxiety/FOMO notifications, and that rule stays absolute. The
  notification states a fact the user asked to know — the same almanac line —
  never "unlock now," never a manufactured threat. Local WorkManager computes it
  on-device; no server, no feed, nothing leaves the phone. This is the almanac in
  your pocket, not a growth-hack ping. If it can't be built in that spirit, the
  in-app Today surface ships alone and the notification waits.

**The near-free fix that must ship alongside it — and is quietly the most
important line in this section.** Right now the natal layer is *invisible at the
moment of payoff.* `influenceHeadline()` in `ShareCard.kt` names only the
transiting planet ("☿ Mercury retrograde pulled this card"); it never says the
contact was *to your chart.* The user pays for Your Sky, turns it on, draws — and
the reveal looks identical to the free sky-only draw. The premium weighting is a
silent numeric nudge (`MAX_NATAL_BONUS = 1.5`) with no felt evidence it did
anything. The last vision pass explicitly promised "*this card was called by
transiting Venus crossing your natal Moon*" in the reveal panel — that copy was
never wired. Surfacing the natal contact in the reveal (and the share image) is a
copy/plumbing change, not engine work, and it's what makes both the Daily Sky
*and the purchase itself* feel worth it. **Do this in the same commit as the
Today surface.** A daily ritual that can't show you your own chart being touched
is just the free draw on a timer.

### Why the other big candidates rank below it (and depend on it)

- **History → transit-pattern insight** ("The Tower has come to you four times,
  three with Saturn angular"; "you draw more reversals when the Moon wanes").
  Still the most *distinctive* idea in the document — honest, local, computed
  from data the user already owns (`SavedSky` in `ReadingHistoryStore` already
  persists the entire sky per reading, and still does nothing with it). But it is
  strictly downstream of retention: patterns need a *corpus*, and a corpus needs
  people who draw regularly. Build the loop that grows the history first; the
  insight layer is the reward you unlock on top of it (and a natural second reason
  to keep the daily habit). This is clearly the *second* thing to build.
- **Teaching moments** (turn each reveal into a plain-language "why this card, in
  this sky" lesson). Nearly free, grows the astrology-curious secondary audience,
  and the Daily Sky's almanac line is the perfect delivery vehicle for it — fold
  it into the reveal work above rather than treating it as a separate project.
- **Second deck / spread packs.** Unchanged from last pass: spread packs are cheap
  one-time-purchase data (`Spreads.kt`); a second deck is an art-budget/licensing
  bet, not a code one. Neither addresses the retention hole, so neither is next.
- **Shareable-artifact flywheel.** Already shipped in raw form (`ShareCard`). Its
  growth potential roughly *doubles* the moment the reveal names a natal contact,
  because "the sky crossed *my* Venus today" is far more shareable than a generic
  card — another reason the reveal fix is high-leverage, not cosmetic.

### What's holding the design back

1. **No retention loop** (the whole point of this section).
2. **The invisible natal contact** — the paid feature leaves no fingerprint on the
   experience it powers. Fix in the reveal.
3. **Draw-time recompute of the natal chart.** `natalChartProvider` recomputes the
   full birth chart via `NatalChart.fromBirthData(...)` on every single draw. It's
   correct and cheap enough today, but a daily-ritual cadence and any future
   natal-wheel view argue for computing it once when birth data is set and caching
   it. Minor, but worth noting before the Daily Sky multiplies the call count.

**The one bet: The Daily Sky ritual + the natal-visible reveal, shipped together.**
Your Sky gave the app a personal anchor. The Daily Sky is what turns that anchor
from a feature you bought once into the reason you open the app every morning —
and the reveal fix is what finally lets you *see* the sky touching your chart. One
is the retention loop the product has never had; the other is the paid feature
finally becoming visible. Together they're the difference between a personal
astrology instrument someone owns and one someone *uses.*
