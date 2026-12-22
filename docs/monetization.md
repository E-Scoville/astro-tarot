# Monetization plan — Astro Tarot

In the app, "Your Sky" is now labelled "Your birth chart". The code and this
document keep the original name.

Status: wired up and live. Play Billing 9.1.0 is a real dependency, the
real `PlayBillingManager` implementation is written, and `MainActivity`
constructs and drives it (connection lifecycle, purchase flow, restore).
The pieces:

- `app/src/main/java/com/astrotarot/data/EntitlementStore.kt` — persists the
  single boolean entitlement (`fullSkyUnlocked`) via `SharedPreferences`,
  exposed as a `StateFlow<Boolean>`.
- `app/src/main/java/com/astrotarot/billing/BillingManager.kt` — the
  `BillingManager` interface and a `NoopBillingManager` stub kept around as
  the rollback path (see its doc comment) if the real integration ever
  needs to be pulled.
- `app/src/main/java/com/astrotarot/billing/PlayBillingManager.kt` — the
  real implementation, backed by `com.android.billingclient:billing`.
- `app/src/main/java/com/astrotarot/MainActivity.kt` — the composition
  root: constructs `PlayBillingManager(applicationContext)`, drives its
  `startConnection()`/`endConnection()` lifecycle, and wires the spread
  picker, history cap, and Your Sky section to `fullSkyUnlocked`,
  `purchaseFullSky()`, and `restorePurchases()`.

The gate covers three things now, not two: the two premium spreads, the
uncapped history window, and (new) the "Your Sky" premium natal layer — see
[Free vs. premium gate](#free-vs-premium-gate) below.

## Recommended model: one-time unlock, not a subscription

**"Full Sky" — a single one-time purchase**, not a subscription, not a
recurring "premium" tier.

Why not a subscription:

- **The content doesn't renew.** A subscription is justified when the app
  keeps producing new value over time (new content drops, a live service, a
  data feed). Astro Tarot's premium content — two additional spreads and
  uncapped history depth — is fixed. There's nothing new to keep paying for
  month to month, so a subscription would be charging for a treadmill, not a
  service.
- **Trust matters more than ARPU here.** This app deals in personal
  reflection and (for some users) real anxiety about the future. A
  recurring charge that a user forgets about and later feels tricked by is
  exactly the kind of resentment that turns into 1-star reviews and chargebacks
  for an app in this category. A one-time purchase has no "did I mean to
  keep paying for this" moment.
- **Simplicity sells better at this size.** This is a small, personal app,
  not a venture-scale subscription business. A single $5.99 unlock is a
  purchase decision people can make in the app in ten seconds; a
  subscription requires them to trust a business relationship, which is a
  much higher bar for a tarot app made by an indie developer.
- **It matches the free tier's ethic.** The free tier is generous and
  functional on its own (see below) — the paid unlock is "give me more of a
  thing I already like," which is the honest pitch a one-time purchase
  makes. A subscription implicitly threatens "and it goes away if you
  stop paying," which is a worse pitch for content someone may return to
  sporadically over years.

## Pricing

- **List price: $5.99** (USD; adjust proportionally for other storefronts'
  price tiers via Play Console's price templates — do not hand-convert).
- **Introductory price: $3.99–$4.99** for an initial launch window (Play
  Console supports an introductory-price schedule on managed products;
  target roughly the first 4–8 weeks or first N redemptions, whichever the
  console allows for one-time products at implementation time).
- No further discounting beyond the intro price. No "sale" cadence, no
  countdown pricing — see [Ethical guardrails](#ethical-guardrails).

## Free vs. premium gate

The gate is drawn at **spread complexity and history depth**, never at
reading quality or honesty (see guardrails). Concretely, referencing the
spreads defined in `engine/src/main/kotlin/com/astrotarot/engine/domain/model/Spread.kt`:

### Free
- **Card of the Moment** spread (single card).
- **Three Angles** spread.
- Full card meanings for every card drawn in a free reading — free readings
  are never truncated or teased. If a card is drawn, its full meaning is
  shown.
- **Rolling recent history**: a capped window of the most recent saved
  readings (e.g. the most recent N — exact N is a product decision at
  gate-implementation time, not fixed by this doc) stays visible and
  restorable. Older readings age out of the *visible* list but are not
  deleted (see below).

### Premium (Full Sky unlock)
- **Seven Planets** spread.
- **Twelve Houses** spread.
- **Uncapped history**: every saved reading remains visible and restorable,
  not just the recent window.
- **Your Sky**: the premium natal layer (see `NatalStore` and the
  "Your Sky" section of `WelcomeScreen`) that weights a reading's draw
  against the reader's own birth chart. It sits behind the same
  `fullSkyUnlocked` gate as the two premium spreads — while locked, its
  only tap routes to the unlock flow, same as a locked spread.

  Your Sky is bundled into Full Sky rather than sold or gated separately
  because it's the compounding anchor for the unlock: spreads and history
  depth are "more of the same good thing," but Your Sky changes what every
  future reading *is* — once a reader has entered their birth data, every
  reading they take afterward (free or premium spread alike) is richer for
  having unlocked it. That makes the one-time purchase pay off more over
  time rather than being a single flat upgrade, without introducing a
  second purchase decision or a subscription.

### Date range: not gated (decision)
An earlier draft of this doc proposed capping the free date range to a
bounded window around "now" (e.g. ±366 days), with the Full Sky unlock
removing the bound. That gate was implemented once, removed, then
deliberately **not** reinstated after review. Reasoning:

- **The app already promises it, unconditionally.** The in-app "How does
  this work?" info screen has a section titled *"Readings Across Time"*
  stating "the sky can be read at any moment — past, present, or future,"
  with no premium caveat. The store listing (`docs/store-listing.md`) has a
  dedicated *"Read across time"* section and a planned screenshot captioned
  *"Draw for now, or for any date"* — again unqualified. The README
  describes "present, historical, or future dates" as a core mechanism, not
  a premium add-on. A date cap would make one screen of the app (the picker)
  silently contradict what two other screens of the same app (info screen,
  store listing) tell the user it does.
- **This is worse than a missing-messaging problem.** The original
  complaint that surfaced this issue was "no messaging explaining the cap" —
  fixable with a label. But here the app's *own* onboarding copy already
  makes an unqualified promise; capping the feature means either walking
  back that promise (a worse user-facing change than adding a label) or
  living with an internal contradiction between the info screen and the
  picker. Neither is an acceptable trade for one paywall lever.
- **"Read across time" is closer to the app's core identity than a nice-to-
  have.** Unlike spread count or history depth (both legitimately
  "more of a good thing"), unrestricted date range is sold as *the*
  differentiator alongside the weighted-draw mechanic itself — it's in the
  tagline material, not a footnote. Gating it risks feeling like the core
  pitch was bait-and-switched, which is the exact resentment pattern this
  doc's [Ethical guardrails](#ethical-guardrails) exist to avoid.
- **The remaining gates are enough on their own.** Two additional spreads
  (Seven Planets, Twelve Houses — 2x and 3x the card count of the free
  spreads) plus uncapped history depth are a substantial, legitimately
  premium bundle without needing a third lever. Adding date-range back in
  would be gilding, not filling a gap.

If this is revisited later (e.g. adding a genuinely new date-gated feature
like natal-chart overlays), the marketing copy above would need to change
*first*, in the same commit, so the app never promises more than the free
tier delivers.

### Important non-gates
- Data is never deleted to enforce the free cap — `FileReadingHistoryStore`
  (`app/src/main/java/com/astrotarot/data/ReadingHistoryStore.kt`) already
  keeps its collection uncapped and eviction-free by design; the free-tier
  cap is a **display/restore** limit enforced at the UI layer, not a storage
  limit. A later purchase (or a `restorePurchases()` call) immediately
  reveals previously-hidden history with no data loss in between.
- Nothing about reading *content* — which cards are drawn, what a card
  means, whether an aspect is flagged — is ever gated. Gating is strictly
  about which spreads are offered and how much history is reachable. Date
  range is never gated at all (see above).

## Ethical guardrails

These are constraints on the product, not just marketing copy, because this
app sits in a category (fortune-telling-adjacent, personal reflection) where
manipulative monetization is common and does real harm:

- **Never gate a bad-news reading.** The free tier must never show a partial
  or obscured reading and demand payment to "see the rest" when a card or
  aspect reads as difficult. If a card is drawn, its full meaning is shown,
  full stop — regardless of whether that meaning is comforting or not. A
  paywall that appears more often on hard readings than easy ones (even as
  an emergent effect of some other mechanic) is a bug to fix immediately.
- **No fake scarcity.** No countdown timers, no "only N unlocks left," no
  "price goes up at midnight" banners that aren't literally true on a fixed,
  published schedule. The intro price above is a real, time-bounded intro
  price — not a manufactured urgency device.
- **No anxiety notifications.** No push notifications built to create fear
  or FOMO about a reading, a card, a transit, or a purchase ("Mercury
  retrograde starts in 1 hour — unlock now"). Any notification this app
  ever sends must be something the user opted into for its informational
  value, not something engineered to spike anxiety in order to convert.
- **No dark patterns in the purchase flow itself.** A visible, honest
  "Restore purchases" path (backed by `BillingManager.restorePurchases()`)
  must always be reachable near the paywall — no forcing a repurchase, no
  hiding restore behind support contact.
- **Refund/entitlement asymmetry favors the user.** As noted in
  `BillingManager.restorePurchases()`'s TODO, an empty or failed purchase
  query (e.g. offline) must never revoke an existing local entitlement.
  Entitlement is only removed on an explicit, verified refund/revocation
  signal from Play, never inferred from absence.

## Wiring checklist

All of the following is **done**:

1. ~~Add the dependency.~~ **Done.** `app/build.gradle.kts` depends on Play
   Billing 9.1.0 (`com.android.billingclient:billing`), via the version
   catalog entry in `gradle/libs.versions.toml`.
2. ~~Write `PlayBillingManager`.~~ **Done.**
   `app/src/main/java/com/astrotarot/billing/PlayBillingManager.kt` is the
   real implementation of the `BillingManager` interface: BillingClient
   init + `startConnection()`/`endConnection()` lifecycle,
   `queryProductDetails` for the one-time product, `launchBillingFlow`,
   acknowledgement via `acknowledgePurchase`, and persistence via
   `EntitlementStore.setFullSkyUnlocked(true)`. `NoopBillingManager` in
   `BillingManager.kt` remains in the codebase as the rollback path, not as
   the active implementation.
3. **Create the managed product in Play Console**: a one-time (in-app,
   non-consumable) product for "Full Sky," priced per the
   [Pricing](#pricing) section above, with the introductory price schedule
   configured for the launch window. Record its product id somewhere both
   this doc and `PlayBillingManager` can reference (e.g. as a constant next
   to the `BillingManager` interface). (Store-side setup — not tracked by
   this repo's build.)
4. ~~Swap the composition root.~~ **Done.**
   `app/src/main/java/com/astrotarot/MainActivity.kt` constructs
   `PlayBillingManager(applicationContext)` and drives
   `startConnection()`/`endConnection()` from its lifecycle, alongside the
   existing `SoundManager` lifecycle wiring.
5. ~~Gate the spread picker.~~ **Done.** `WelcomeScreen`'s
   `SpreadPickerDialog` reads `fullSkyUnlocked` and disables/badges the
   Seven Planets and Twelve Houses spread options when it's `false`,
   routing to `purchaseFullSky(activity)` on tap.
6. ~~Gate the history cap.~~ **Done.** `WelcomeScreen` applies the
   rolling-recent-window (`FREE_HISTORY_WINDOW`) display cap over
   `ReadingHistoryStore`/`FileReadingHistoryStore` history when
   `fullSkyUnlocked` is `false`, and lifts it immediately once it becomes
   `true`.
7. ~~Gate the date range picker~~ — **done, deliberately, by not gating it.**
   `showDateTimePicker()` in
   `app/src/main/java/com/astrotarot/ui/screens/WelcomeScreen.kt` casts for
   any date with no bound, for everyone, regardless of `fullSkyUnlocked`. See
   [Date range: not gated (decision)](#date-range-not-gated-decision) above
   before reintroducing this — the marketing copy would need to change
   first.
8. ~~Add a "Restore purchases" affordance~~ — **done.** Reachable near the
   paywall UI in `WelcomeScreen`, wired to
   `BillingManager.restorePurchases()`.
9. ~~Gate "Your Sky."~~ **Done.** The premium natal layer (see
   [Free vs. premium gate](#free-vs-premium-gate)) is gated behind
   `fullSkyUnlocked` exactly like the two premium spreads.
10. **Test purchase flows** with Play Console's license testing /
    sandboxed test accounts before shipping, including the cancel path and
    the offline-restore-must-not-revoke case called out in
    [Ethical guardrails](#ethical-guardrails). (Ongoing — retest before each
    release that touches billing.)
