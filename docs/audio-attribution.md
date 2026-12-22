# Audio assets — provenance & licensing

Bundled audio in `app/src/main/res/raw/`. Retrieved 2026-09-11.

> **Action for the owner:** confirm each license on its source page before a
> public release. CC0 and the Pixabay Content License require **no** attribution,
> so nothing here obligates an in-app credit — but if any asset is ever swapped
> for a **CC-BY** one, that one *does* require visible in-app attribution.

## Ambient bed — `ambient_bed.ogg`

- **Track:** "Too Brief A Time To Be Anything" (track 02) — HoliznaCC0
- **Album:** *Space / Sleep / Meditation*
- **Source:** Free Music Archive — https://freemusicarchive.org/music/holiznacc0/space-sleep-meditation
- **License:** CC0 1.0 Universal (public domain dedication) — no attribution required
- **Processing:** a 128 s segment (from 5:00) was extracted and turned into a
  seamless 120 s loop via an 8 s tail→head crossfade (`acrossfade`), encoded to
  OGG Vorbis q4 (stereo, 48 kHz, ~1.7 MB). Played on loop at low volume
  (`AMBIENT_VOL` in `SoundManager`), and only while the app is on screen.

## Reveal chime — `sfx_reveal.ogg`

- **Sound:** "clear bell chime" (id 487898) — contributor *universfield*
- **Source:** Pixabay (filename pattern `universfield-clear-bell-chime-487898`)
- **License:** Pixabay Content License (free for commercial use, no attribution) — **verify on the asset page**
- **Processing:** leading silence trimmed, raised 10 dB on 2026-12-22, encoded OGG Vorbis q5 (stereo, ~1.9 s, 21 KB).
- Replaces the synthesized 528 Hz reveal chime when present.

## Card flip — `sfx_flip.ogg`

- **Sound:** "flipcard" (id 91468) — Freesound Community
- **Source:** Pixabay / Freesound Community (filename `freesound_community-flipcard-91468`)
- **License:** Pixabay Content License / Freesound Community (typically CC0) — **verify on the asset page**
- **Processing:** leading silence trimmed, raised 8 dB on 2026-12-22, mono, OGG Vorbis q5 (~0.63 s, 10 KB).
- Replaces the synthesized flip whoosh when present.

## Levels

Compared by loudest 300 ms, against the typical level of the bed:

| | Before 2026-12-22 | Now |
|---|---|---|
| Chime | 5.7 dB below the bed | 5.9 dB above |
| Flip | 13.9 dB below the bed | 2.9 dB below |

The two effects were recorded very quietly, so their files were raised and the
bed was turned down slightly. Change `AMBIENT_VOL`, `FLIP_GAIN` and
`REVEAL_MAX_GAIN` together, or the balance shifts.

## Not bundled (downloaded, held in reserve)

- `freesound_community-chime-sound-7143.mp3` — a second, softer chime. Not
  currently used; a candidate for the future "why this card" reward sting or an
  alternative reveal. Left in Downloads, not committed.

## How the fallback works

`SoundManager` loads each SFX by resource name via `getIdentifier`; if a
`res/raw` file is absent it falls back to runtime synthesis. All three runtime
names (`ambient_bed`, `sfx_flip`, `sfx_reveal`) are listed in
`res/raw/keep.xml` so the release resource shrinker doesn't strip them.
