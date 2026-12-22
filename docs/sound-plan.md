# Sound Design Plan — Ambient Bed + SFX Polish

> Kept for background. The files have since been chosen and the levels, stream count and
> chime taper described in §4 have changed. `docs/audio-attribution.md` is current.

**Status:** Plan + plumbing landed. No audio file has been chosen/downloaded yet — that step needs a
human (or a follow-up session with real download access) to audition candidates and commit a file.
I cannot fetch/play/verify audio myself; everything below is research based on public listing pages,
not a listen-through.

## Why we're changing course

The procedurally-generated "crystal bowl" drone (`generateDronePcm()` in `SoundManager.kt`) was already
disabled pending redesign — the owner found it harsh. Rather than re-tune the synth, we're switching the
ambient bed to a **bundled open-license audio file** played on loop via `MediaPlayer`, and tightening up
the SFX layer while we're in here.

---

## 1. Ambient bed — candidates

Target: a calm, mystical, non-intrusive ambient pad or soundscape that loops seamlessly, fits an
Art Nouveau / tarot mood (think: soft drones, distant chimes, warm pads — not "spa app" new-age, not
horror-movie drone). Runtime target ~1–3 min loop, OGG or M4A, aim for < 2–3 MB so it doesn't bloat the APK.

### Top recommendation: HoliznaCC0 — *Space / Sleep / Meditation* collection (Free Music Archive)

- **Source:** https://freemusicarchive.org/music/holiznacc0/space-sleep-meditation
- **License:** **CC0 1.0 Universal** (public domain dedication) — no attribution legally required.
- **Why it's the pick:** HoliznaCC0 is a prolific, well-known CC0 donor on FMA/Bandcamp specifically
  producing long-form ambient/meditation pads (think Structural, an artist who used to be called
  "Kai Engel"-adjacent territory). Tracks in this collection are exactly the "warm sustained pad,
  minimal movement" texture that reads as mystical without being ominous, and CC0 means zero
  attribution/legal overhead — safest possible license for a commercial app.
- **Action item:** audition 2–3 tracks from that FMA album, pick the one with the most "held chord /
  slow shimmer" character (avoid anything with a beat or melody — we want a bed, not a song), trim/loop
  it to a seamless 1–3 min segment, encode to OGG Vorbis (~96–128 kbps) or AAC/M4A.

### Runner-up candidates

1. **Freesound.org — CC0-tagged ambient/drone pool** — https://freesound.org/browse/tags/cc0/
   License: CC0 (per-sound; always verify the individual sound's license tag before use, Freesound mixes
   CC0/CC-BY/CC-BY-NC in the same tag browse). Freesound is community-sourced one-shots and loops rather
   than finished tracks, so this is more of a "build your own pad by layering 2–3 drone loops" option —
   more work, more control.
2. **Freesound — Crystal Bowls pack by easy_thunder** — https://freesound.org/people/easy_thunder/packs/16278/
   and **Tibetan Singing Bowls by the_very_Real_Horst** — https://freesound.org/people/the_very_Real_Horst/packs/12242/
   License: check per-pack (Freesound packs are commonly CC-BY or CC0 — confirm on the pack page before
   using). These are real recorded bowls, which would let us keep the "singing bowl" concept from the old
   synth drone but with an actual instrument instead of harsh FM synthesis. Would need light editing
   (crossfade a few bowl strikes into a sustained loop) rather than being loop-ready out of the box.
3. **Pixabay Music — "Mystic Ambient Loop" search** — https://pixabay.com/music/search/mystic%20ambient%20loop/
   License: Pixabay's content license — free for commercial use, **no attribution required** (per
   Pixabay's standard license terms; reconfirm on the specific track page since Pixabay updates terms
   occasionally). Concrete candidate spotted: **"432 Hz Mystic Tide" by GnosticBliss** (~6:24) — longer
   than we need, but easy to trim to a 1–3 min loop-friendly section. Pixabay tracks are generally
   polished/produced (some lean more "spa" than "mystical tarot"), so audition before committing.
4. **incompetech.com (Kevin MacLeod) — "Mystical" mood category** — https://incompetech.com/music/royalty-free/music.html
   License: **CC-BY 4.0** (or 3.0 for older tracks) — **attribution required**. MacLeod's catalog is huge
   and well-organized by mood/genre; search the "Mystical" and "Meditative" tags. Good fallback if the
   CC0 options above don't fit tonally, but requires an attribution line (see §3 below) — use only if we
   actually prefer a specific MacLeod track enough to accept that overhead.
5. **Freesound — HoliznaCC0's own Freesound uploads** (same artist as #1, cross-posted) — search
   `freesound.org` for "Holizna" — same CC0 terms, sometimes shorter/more loop-ready clips than the FMA
   full tracks.

### Format / placement / attribution mechanics

- **File location:** `app/src/main/res/raw/ambient_bed.<ext>` (OGG preferred for size; M4A/AAC also fine
  — `MediaPlayer` handles both natively). The filename `ambient_bed` is what the new `SoundManager` code
  looks for via `resources.getIdentifier`, so whoever adds the file must name it exactly that (extension
  doesn't matter — `getIdentifier` matches on the resource name, not the file extension).
- **Loop quality:** trim to a true seamless loop (matching waveform phase/amplitude at the splice point,
  or at least fade the last ~1s into the first ~1s at matching levels) — `MediaPlayer.isLooping = true`
  will otherwise produce an audible click/jump at the loop boundary.
- **Attribution record:** whatever is chosen, add `app/src/main/res/raw/ambient_bed_NOTICE.txt` (or a
  `docs/audio-attribution.md`) recording: track title, artist, source URL, license (CC0 needs no credit
  line but should still be recorded for provenance/audit), and date retrieved. If a CC-BY track is chosen
  instead, this file becomes the source of truth for an in-app "Credits"/About screen attribution line
  (out of scope for this pass — flag to the owner if a CC-BY track is picked, since CC-BY obligates
  visible attribution somewhere in the app, not just in a repo doc).

---

## 2. SFX — keep vs. replace

**Recommendation: keep the synthesized flip and reveal one-shots.** They're short (180 ms / 1.8 s),
deliberately tuned to the app's 528 Hz "miracle tone" motif, generate instantly with zero asset/licensing
overhead, and — unlike the drone — nothing in the brief suggests they sound harsh. The main confirmed
defect is the **chime-stacking on large spreads**, which is a mixing/voice-management bug, not a sound-
design problem; fixed in code (§4) rather than by sourcing new assets.

If the owner wants to revisit SFX sourcing later anyway, candidates:

- **Soft card-flip / paper-cloth whoosh:** Freesound tag browse for "card flip" CC0 —
  e.g. search `freesound.org/browse/tags/card-flip/` — most hits are CC-BY or CC-Sampling+; filter to CC0.
- **Shimmer/chime reveal:** Freesound "bell chime" or "wind chime" CC0 tagged sounds, or Pixabay SFX
  search https://pixabay.com/sound-effects/search/chime/ (no-attribution license).

### New distinct cues (additive, no public API change needed beyond new methods)

- **"Why this card" reward sting** — a short (~0.6–1.0 s), brighter/more resolved variant of the reveal
  chime — e.g. add a quick major-third partial on top of the existing 528 Hz reveal chime, faster attack,
  slightly louder — signals "this is the shareable payoff moment," distinct from the per-card reveal so
  it doesn't feel like "just another card flip."
- **"Your Sky" natal panel texture** — a very subtle, low-level one-shot (a soft swell/pad tick, ~0.3–0.5s,
  quiet) rather than a chime — signals a mode/context shift into the astrology panel without competing
  with the reveal chime's identity. Could be synthesized (a short filtered-noise swell, same technique as
  the flip sound but slower/quieter) to avoid any new asset dependency.

Both are described here as a plan; only the chime-stacking fix and file-playback plumbing were
implemented in this pass (see below) to stay within the "safe, confidently-compiling changes" scope.

---

## 3. Licensing quick-reference

| Source | License | Attribution needed? |
|---|---|---|
| HoliznaCC0 (FMA/Freesound/Bandcamp) | CC0 1.0 | No (recommended for safety anyway) |
| Freesound, CC0-tagged sounds | CC0 1.0 (verify per-sound) | No |
| Freesound, CC-BY-tagged packs (bowls etc.) | CC-BY 3.0/4.0 | Yes — credit line |
| Pixabay Music / SFX | Pixabay Content License | No (per Pixabay terms; reverify on picked asset's page) |
| incompetech / Kevin MacLeod | CC-BY 3.0/4.0 | Yes — credit line |

Prefer CC0 sources (HoliznaCC0, CC0-tagged Freesound) to avoid adding an attribution obligation to the
app at all.

---

## 4. Code changes landed in this pass (`SoundManager.kt`)

1. **Bundled ambient-bed playback plumbing** — new internal path using `MediaPlayer` to loop a file from
   `res/raw` if present:
   - Looks up `res/raw/ambient_bed` via `context.resources.getIdentifier("ambient_bed", "raw", packageName)`.
   - If the identifier resolves to 0 (no such resource — i.e. no file has been added yet), playback is
     skipped entirely and every related call becomes a safe no-op. This means the code compiles and runs
     correctly today, before any audio file exists, and will "just work" the moment `ambient_bed.ogg` (or
     `.m4a`) is dropped into `res/raw/`.
   - Wired into the **existing public** `pauseDrone()` / `resumeDrone()` methods (no signature changes —
     MainActivity/ReadingScreen call sites are untouched) plus the existing `muted` setter, so lifecycle
     pause/resume and mute behavior work identically to before, just backed by file playback instead of
     synthesis.
   - Old synth-drone generation (`generateDronePcm`) is left in place but still never invoked (it already
     wasn't being called — the call was commented out) — per instructions, not deleting it, just leaving
     it fully dormant.
   - Volume is low (`AMBIENT_VOL = 0.35f`, quieter than the old `DRONE_VOL = 0.65f` — an ambient bed should
     sit further back in the mix than a foreground drone did) and respects `muted`.
2. **Chime-stacking fix for large spreads** — the SoundPool `playReveal()` path now tracks how many reveal
   chimes have fired within a short rolling window and reduces per-call gain as concurrent/recent chimes
   pile up, so a 12-card spread's overlapping reveals don't sum into a muddy ~68%-amplitude wash. Concurrent
   streams are also implicitly capped by `SoundPool.setMaxStreams(3)` (unchanged), and the gain taper
   means even those 3 concurrent voices sit at sane combined loudness instead of each hitting full gain.
3. Public API surface is unchanged: `playFlip()`, `playReveal()`, `pauseDrone()`, `resumeDrone()`,
   `release()`, and the `muted` property all keep their existing signatures. No new public methods were
   strictly required — the ambient-bed logic reuses the drone lifecycle hooks — so nothing new was added
   to the public surface at all.

## 5. Next steps for the owner

1. Pick one ambient-bed candidate from §1 (HoliznaCC0 track recommended), download it, trim to a seamless
   1–3 min loop, encode to OGG/M4A, and drop it in as `app/src/main/res/raw/ambient_bed.ogg`.
2. Record its title/artist/license/source URL in a `NOTICE` file alongside it (see §1 mechanics).
3. Build and listen — `resumeDrone()`/`pauseDrone()` will pick it up automatically with no further code
   changes.
4. Optionally revisit the SFX sourcing/new-cue ideas in §2 in a follow-up pass.
