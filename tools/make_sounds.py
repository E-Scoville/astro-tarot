"""Makes the app's sound sets. Every sound is calculated here, not recorded, so none of
them carries a licence.

    python3 tools/make_sounds.py app/src/main/res/raw

Needs numpy, scipy and ffmpeg. For each set it writes a voice for each planet, upright and
reversed (NAME_mars.ogg, NAME_mars_rev.ogg), a plain voice for cards no planet brought, the
closing chord, and two loops of background. It also writes the paper and thread sounds that
the sets share. The notes the app plays, and the pitch each voice is recorded at, are listed
in SoundSet.kt: change STYLES here and the table there together.
"""
import subprocess, sys, zlib
from multiprocessing import Pool
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve

SR = 48000            # what everything is calculated at
LEAD_IN = .3          # seconds a reversed voice breathes in; REVERSED_LEAD_MS in SoundSet.kt
PLANETS = "sun moon mercury venus mars jupiter saturn uranus neptune pluto".split()

# ---------------------------------------------------------------- small helpers

def rng_for(*key):
    """The same name always gives the same random numbers, so a rerun matches."""
    return np.random.default_rng(zlib.crc32(repr(key).encode()))

def hz(midi): return 440 * 2 ** ((midi - 69) / 12)
def clock(sec): return np.arange(int(sec * SR)) / SR
def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], "band", fs=SR, output="sos"), x)
def lowpass(x, f, order=2): return sosfilt(butter(order, f, "low", fs=SR, output="sos"), x)
def highpass(x, f, order=2): return sosfilt(butter(order, f, "high", fs=SR, output="sos"), x)

def attack(t, sec):
    return np.where(t < sec, .5 - .5 * np.cos(np.pi * np.minimum(t / sec, 1)), 1)

def fade_out(x, sec):
    n = int(sec * SR)
    g = np.cos(np.linspace(0, np.pi / 2, n)) ** 2
    x = x.copy(); x[-n:] *= g if x.ndim == 1 else g[:, None]
    return x

def loudest(x, win=.4):
    """Perceived level (dB) of the loudest moment, bass counted the way ears count it."""
    m = x if x.ndim == 1 else x.mean(1)
    m = np.pad(m, (0, SR // 2))
    k = highpass(m, 60) + .6 * highpass(m, 1700)
    w = int(win * SR); total = np.concatenate([[0], np.cumsum(k ** 2)])
    p = (total[w:] - total[:-w]) / w if len(k) > w else np.array([np.mean(k ** 2)])
    return 10 * np.log10(p.max() + 1e-12)

def phone(x):
    """Roughly what a phone's own speaker lets through."""
    return highpass(x, 380, 3)

def set_level(x, db):
    """Level a sound by the average of full-range and phone-speaker loudness."""
    full = loudest(x); now = max(.5 * full + .5 * loudest(phone(x)), full - 4)   # never drown headphones in bass
    return x * 10 ** ((db - now) / 20)

# ---------------------------------------------------------------- instruments
# Each takes a pitch in Hz and a random generator, and returns one mono note.

def harp(f, r, sec=5, bright=1., damp=1.):
    t = clock(sec); out = np.zeros_like(t)
    where = .27 + r.uniform(-.03, .03)                   # where the finger plucks
    for n in range(1, 28):
        fn = f * n * np.sqrt(1 + 9e-5 * n * n)
        if fn > 15000: break
        a = abs(np.sin(np.pi * n * where)) / n ** (1.75 / bright)
        life = 2.6 * (220 / f) ** .35 / (1 + .16 * n ** 1.25) / damp * r.uniform(.85, 1.15)
        ph = r.uniform(0, .5)
        out += a * np.exp(-t / life) * (np.sin(2 * np.pi * fn * t + ph) +
               .45 * np.sin(2 * np.pi * fn * 1.0006 * t + ph))
    pad = band(r.normal(size=t.size), 500, 2600) * np.exp(-t / .012) * .10
    return (out + pad) * attack(t, .004)

def struck(f, r, partials, sec=8, soft=.012, thud=.15):
    """Bowls, bells and glass: (ratio, strength, seconds to fade, beating in Hz)."""
    t = clock(sec); out = np.zeros_like(t)
    for ratio, a, life, beat in partials:
        fn = f * ratio
        if fn > 15000: continue
        a = a * r.uniform(.85, 1.15); b = beat * r.uniform(.8, 1.2)
        out += a * np.exp(-t / life) * (np.sin(2 * np.pi * (fn - b / 2) * t + r.uniform(0, 1)) +
               .7 * np.sin(2 * np.pi * (fn + b / 2) * t + r.uniform(0, 1)))
    knock = lowpass(r.normal(size=t.size), 900) * np.exp(-t / .02) * thud
    return (out + knock) * attack(t, soft)

BOWL = [(1, 1, 5, .7), (2.76, .55, 3, 1.1), (5.2, .2, 1.4, 1.9), (8.3, .06, .6, 2.7)]
BELL = [(.5, .5, 6, .3), (1, 1, 4.5, .4), (1.25, .2, 2, .5), (1.5, .3, 2.6, .5), (2, .8, 3, .7),
        (3, .4, 1.8, 1), (4.02, .34, 1.3, 1.2), (5.4, .2, .8, 1.6), (6.8, .1, .5, 2)]
CHIME = [(1, 1, 2.4, .5), (2.756, .3, 1, 1.4), (5.404, .1, .4, 2.5)]
CELESTA = [(1, 1, 1.5, .3), (2, .1, .8, .4), (4, .25, .45, .8), (9.1, .04, .1, 2)]
GONG = [(1, 1, 5, .5), (1.52, .4, 4, .8), (2.01, .7, 4, .9), (2.74, .4, 3, 1.3), (3.02, .35, 3, 1),
        (4.1, .3, 2.2, 1.7), (5.43, .2, 1.6, 2.2)]

def bell(f, r, **k): return struck(f, r, BELL, **k)
def bowl(f, r, **k): return struck(f, r, BOWL, **k)
def chime(f, r, **k): return struck(f, r, CHIME, sec=5, soft=.003, thud=.04)
def celesta(f, r, **k): return struck(f, r, CELESTA, sec=4, soft=.003, thud=.12)

def rubbed_glass(f, r, sec=4.5, rise=.22, wander=0., air=.03):
    """A wet finger on the rim of a glass: no strike, only a bloom."""
    t = clock(sec)
    vib = .0016 * np.sin(2 * np.pi * (4.6 + r.uniform(-.4, .4)) * t + r.uniform(0, 6)) * attack(t, 1.2)
    drift = wander * np.sin(2 * np.pi * .37 * t + r.uniform(0, 6))
    ph = 2 * np.pi * np.cumsum(f * (1 + vib + drift)) / SR
    flutter = 1 + .10 * lowpass(r.normal(size=t.size), 7) * np.sqrt(SR / 14)
    s = np.sin(ph) + .22 * np.sin(2 * ph + 1) + .10 * np.sin(3 * ph) + .035 * np.sin(5 * ph)
    s += .35 * np.sin(ph * 1.0023 + 2)
    rub = band(r.normal(size=t.size), f * .97, min(f * 4.2, 15000)) * air
    env = attack(t, rise) * np.exp(-np.maximum(t - rise - .5, 0) / 1.15)
    return (s * np.clip(flutter, .6, 1.4) + rub) * env

def gong(f, r, sec=8):
    """The high ring arrives after the strike, like light spreading."""
    t = clock(sec); body = np.zeros_like(t)
    for i, (ratio, a, life, beat) in enumerate(GONG):
        bloom = attack(t, .01 + .09 * i)
        for side in (-.5, .5):
            body += a * bloom * np.exp(-t / life) * np.sin(
                2 * np.pi * (f * ratio + side * beat) * t + r.uniform(0, 6))
    return body

def later(x, sec, gain=1.): return np.concatenate([np.zeros(int(sec * SR)), x * gain])
def together(*xs):
    out = np.zeros(max(map(len, xs)))
    for x in xs: out[:len(x)] += x
    return out

# ---------------------------------------------------------------- the three styles
# A voice is (note it sits near, how it plays). Each style builds ten from its own materials.

def flicker(play):      # Mercury: two quick grace notes, then the note itself
    return lambda f, r: together(play(f * .5, r) * .4,
        later(play(f * .75, r), .055, .5), later(play(f, r), .115))
def rolled(play, steps):  # Jupiter: a generous spread chord
    return lambda f, r: together(*[later(play(f * k, r), .06 * i, 1 - .1 * i) for i, k in enumerate(steps)])
def scattered(play):    # Uranus: a strike that breaks into fragments
    def go(f, r):
        at = np.cumsum(r.uniform(.07, .19, 5))
        return together(play(f, r), *[later(play(f * k, r), a, .42 * .78 ** i)
            for i, (a, k) in enumerate(zip(at, r.permutation([1.5, 2, 3, 4, .75])))])
    return go
def shadowed(play):     # Pluto: struck once below, answered by a slow rasp
    def go(f, r):
        x = play(f, r); t = np.arange(len(x)) / SR
        rasp = np.tanh(3 * np.sin(2 * np.pi * f * 2 * t + 2 * np.sin(2 * np.pi * .8 * t)))
        rasp = band(rasp, 200, 1100) * attack(t, .9) * np.exp(-t / 2) * .45
        return x + rasp
    return go

STYLES = {
  "glass": dict(     # each planet a different fine material
    voices=dict(
      sun=(60, lambda f, r: together(gong(f, r), harp(f * 2, r) * .5)),
      moon=(74, rubbed_glass),
      mercury=(81, flicker(chime)),
      venus=(69, lambda f, r: together(harp(f, r), later(harp(f * 1.5, r), .11, .5), later(harp(f * 2, r), .22, .55))),
      mars=(52, lambda f, r: together(bowl(f, r, soft=.004, thud=.5), harp(f, r, damp=3) * .5)),
      jupiter=(57, rolled(lambda f, r: harp(f, r, bright=1.15), (1, 1.5, 2, 3))),
      saturn=(45, bell),
      uranus=(79, scattered(chime)),
      neptune=(66, lambda f, r: together(rubbed_glass(f, r, 5.5, .6, .004, .12), rubbed_glass(f * 1.5, r, 5.5, 1.0, .005, .1) * .35)),
      pluto=(45, shadowed(bowl))),
    plain=(67, lambda f, r: harp(f, r, damp=1.4)),
    home=48, chord=(0, 7, 12, 16, 19, 24), roll=harp, bed=(48, 55, 60, 64, 67, 71, 74), room=.34, dark=9000),
  "bronze": dict(    # everything struck or rubbed metal, low and unhurried
    voices=dict(
      sun=(52, gong),
      moon=(69, lambda f, r: together(rubbed_glass(f, r, 5.5, .35), bowl(f, r, soft=.12, thud=0) * .5)),
      mercury=(76, flicker(lambda f, r: struck(f, r, CHIME, sec=5, soft=.006, thud=.05))),
      venus=(64, lambda f, r: bowl(f, r, soft=.03, thud=.03)),
      mars=(45, lambda f, r: together(bowl(f, r, soft=.004, thud=.8), gong(f * 2, r) * .25)),
      jupiter=(50, lambda f, r: together(gong(f, r), later(bowl(f * 1.5, r), .12, .6))),
      saturn=(40, lambda f, r: struck(f, r, [(a if a != 1.25 else 1.2, b, c * 1.3, d) for a, b, c, d in BELL], sec=9)),
      uranus=(74, scattered(lambda f, r: bowl(f, r, soft=.003, thud=.05))),
      neptune=(62, lambda f, r: together(rubbed_glass(f, r, 6, .8, .003, .15), bowl(f / 2, r, soft=.3, thud=0) * .5)),
      pluto=(45, shadowed(lambda f, r: gong(f, r)))),
    plain=(57, lambda f, r: bowl(f, r, soft=.03, thud=.05)),
    home=45, chord=(0, 7, 12, 19), roll=lambda f, r: bowl(f, r, soft=.04, thud=0),
    bed=(45, 52, 57, 60, 64, 67), room=.46, dark=5200),
  "musicbox": dict(  # strings and little steel keys, light and close
    voices=dict(
      sun=(65, rolled(celesta, (.5, 1, 1.5, 2))),
      moon=(77, lambda f, r: together(celesta(f, r), rubbed_glass(f / 2, r) * .5)),
      mercury=(84, flicker(celesta)),
      venus=(72, lambda f, r: together(celesta(f, r), harp(f / 2, r) * .8, later(celesta(f * 1.5, r), .16, .5))),
      mars=(57, lambda f, r: together(harp(f, r, bright=1.4, damp=2), later(harp(f, r, bright=1.4, damp=2), .13, .8))),
      jupiter=(60, rolled(harp, (.5, .75, 1, 1.5, 2))),
      saturn=(48, lambda f, r: together(harp(f, r, sec=6, damp=.6), celesta(f * 4, r) * .22)),
      uranus=(84, scattered(celesta)),
      neptune=(67, lambda f, r: together(*[later(celesta(f, r), .27 * i, .62 ** i) for i in range(5)], rubbed_glass(f / 2, r, 5, .7) * .4)),
      pluto=(48, lambda f, r: together(harp(f, r, bright=.8), harp(f * 2 ** (7 / 12), r, bright=.7) * .5, later(harp(f / 2, r), .3, .7)))),
    plain=(72, lambda f, r: celesta(f, r) * .8),
    home=53, chord=(0, 7, 12, 16, 19, 23, 28), roll=celesta, bed=(53, 57, 60, 64, 67, 72), room=.26, dark=11000),
}

def voice(style, planet, reversed_=False):
    st = STYLES[style]; midi, play = st["voices"][planet] if planet else st["plain"]
    r = rng_for(style, planet, 0)
    if reversed_ and midi - 12 >= 50: midi -= 12
    x = lowpass(play(hz(midi), r), st["dark"])
    level = -20 if planet else -25
    if midi < 62: x = x + (.8 if reversed_ else 1.4) * phone(x)      # so low notes survive a phone speaker
    if reversed_:                                   # darker, softer, still in tune
        x = lowpass(x, 1500 if midi < 60 else 1900); level = -24
    x = set_level(x, level)
    if reversed_:                                   # the note is drawn in before it speaks
        n = int(LEAD_IN * SR); x = np.concatenate([x[:n][::-1] * np.linspace(0, 1, n) ** 2 * .5, x])
    return x

# ---------------------------------------------------------------- paper, thread, room

def paper(take, soft=1.):
    """A card lifted, turned and laid on silk."""
    r = rng_for("paper", take); t = clock(.8); n = r.normal(size=t.size)
    turn = r.uniform(.15, .19)
    def hump(c, w): return np.exp(-((t - c) / w) ** 2)
    out = band(n, 700, 2300) * hump(turn, .075) * .8 + band(n, 2400, 6500) * hump(turn + .05, .05) * .35
    out += band(n, 250, 800) * hump(turn - .04, .09) * .6
    creases = np.zeros_like(t); at = (r.uniform(.05, .3, 14) * SR).astype(int)
    creases[at] = r.normal(size=14)
    out += band(creases, 1800, 7000) * 1.6
    land = np.maximum(t - .35, 0) * (t > .35)
    out += (t > .35) * (np.sin(2 * np.pi * 170 * land) * np.exp(-land / .025) * .25 +
                        lowpass(n, 700) * np.exp(-land / .02) * .8)
    return set_level(fade_out(out, .1), -31 + 20 * np.log10(soft))

def thread(sec, midi, take):
    """The gold thread: tiny bright grains that close in on the planet's note."""
    r = rng_for("thread", take); n = int((sec + 1.2) * SR); out = np.zeros(n)
    for i in range(int(16 * sec) + 5):
        at = sec * (i + r.uniform(0, 1)) / (int(16 * sec) + 5)
        near = at / sec
        f = hz(midi) * r.choice([4, 5, 6, 8]) * 2 ** ((1 - near) * r.uniform(-.7, .2))
        while f > 7000: f /= 2
        g = clock(.35); g = np.sin(2 * np.pi * f * g) * np.exp(-g / .07) * attack(g, .004)
        a = int(at * SR); out[a:a + g.size] += g * (.25 + near) * r.uniform(.5, 1)
    return set_level(out, -36)

def make_room():
    r = rng_for("room"); t = clock(3.6); chans = []
    for _ in range(2):
        n = r.normal(size=t.size); x = np.zeros_like(t)
        for lo, hi, rt, a in [(120, 400, 2.6, .8), (400, 1500, 2.9, 1), (1500, 4000, 2.1, .8), (4000, 9000, 1.1, .5)]:
            x += a * band(n, lo, hi) * np.exp(-6.9 * t / rt)
        x *= attack(t, .03)
        for d in r.uniform(.009, .06, 8): x[int(d * SR)] += r.choice([-1, 1]) * 1.1
        chans.append(np.concatenate([np.zeros(int(.018 * SR)), x]))
    ir = np.stack(chans, 1)
    return ir / np.sqrt((ir ** 2).sum(0).mean())
ROOM = make_room()

def mono_room(x, wet):
    """The same echo for every set, folded to one channel. The app places it left or right."""
    return np.concatenate([x, np.zeros(len(ROOM))]) + wet * np.pad(fftconvolve(x, ROOM.mean(1)), (0, 1))

def trim(x, floor=-52, longest=7.5):
    """Ends a sound where it stops being heard, with a gentle fade."""
    level = np.sqrt(np.convolve(x ** 2, np.ones(4800) / 4800, "same")[::480])
    last = np.nonzero(level > level.max() * 10 ** (floor / 20))[0][-1] * 480
    return fade_out(x[:min(last + 4800, int(longest * SR))], .8)

# ---------------------------------------------------------------- the background loops
# Two loops of unlike length play together, so the pair takes 48 minutes to repeat. The
# app raises the second, brighter one as the Moon fills. Everything here is calculated on a
# circle, so the end of each loop runs into its start with nothing to hear at the join.

BASE_SEC, LIGHT_SEC = 47, 61

def around(x, ir):
    """Echo that wraps from the end of the loop to its start."""
    n = len(x); folded = np.zeros(n); np.add.at(folded, np.arange(len(ir)) % n, ir)
    return np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(folded), n)

def wrap_add(out, x, at, pan):
    a = (pan + 1) * np.pi / 4; i = (int(at * SR) + np.arange(len(x))) % len(out)
    out[i, 0] += x * np.cos(a) * 1.2; out[i, 1] += x * np.sin(a) * 1.2

def loop(style, light):
    st = STYLES[style]; r = rng_for("loop", style, light); sec = LIGHT_SEC if light else BASE_SEC
    out = np.zeros((sec * SR, 2)); half = (len(st["bed"]) + 1) // 2
    partials = [(1, 1), (2, .38), (3, .21), (4, .08), (6, .05)] if light else [(1, 1), (2, .2), (3, .08)]
    for i, note in enumerate(st["bed"][half:] if light else st["bed"][:half]):
        swells = [4, 3, 5, 2][i]; gap = sec / swells; offset = r.uniform(0, sec)
        for k in range(swells):
            t = clock(gap * r.uniform(1.1, 1.35)); env = np.sin(np.pi * t / t[-1]) ** 2
            x = sum(a * np.sin(2 * np.pi * hz(note) * n * (1 + d) * t + r.uniform(0, 6))
                    for n, a in partials for d in (-.0012, .0013))
            wrap_add(out, x * env * .5 / (1 + .1 * i), offset + k * gap + r.uniform(-1, 1), r.uniform(-.6, .6))
    if light:                                       # glints
        at = 2.
        while at < sec - 3:
            f = hz(int(r.choice(st["bed"][2:])) + 24)
            wrap_add(out, set_level(fade_out(st["roll"](f, r), .5), -28), at, r.uniform(-.7, .7)); at += r.uniform(5, 10)
    else:                                           # night air
        f = np.fft.rfftfreq(len(out), 1 / SR); shape = np.exp(-(np.log2(np.maximum(f, 1) / 600) / .9) ** 2)
        t = np.arange(len(out)) / SR; breath = .5 + .5 * np.sin(2 * np.pi * 5 * t / sec)
        for c in (0, 1):
            air = np.fft.irfft(np.fft.rfft(r.normal(size=len(out))) * shape, len(out))
            out[:, c] += air / air.std() * .035 * breath
    out = out + .4 * np.stack([around(out[:, c], ROOM[:, c]) for c in (0, 1)], 1)
    return out * 10 ** ((-31 - loudest(out, 3)) / 20)

# ---------------------------------------------------------------- files

VOICE_GAIN = 8       # dB added to every one-shot, so quiet phones have enough to work with
LOOP_GAIN = 14       # and to every loop. SoundManager's volumes take both back out.

def write(x, path, gain, quality):
    x = x * 10 ** (gain / 20); peak = abs(x).max()
    if peak > .9:
        print(f"  {path.name}: {20 * np.log10(.9 / peak):.1f} dB to stay clear of clipping"); x = x * .9 / peak
    channels = 1 if x.ndim == 1 else 2
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", str(channels), "-i", "-",
                    "-ar", "44100", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    "-c:a", "libvorbis", "-q:a", str(quality), str(path)], input=x.astype(np.float32).tobytes(), check=True)

def job(args):
    kind, style, what, out = args
    if kind == "voice":
        for rev in (False, True):
            x = trim(mono_room(voice(style, what, rev), STYLES[style]["room"]))
            write(x, out / f"{style}_{what or 'plain'}{'_rev' if rev else ''}.ogg", VOICE_GAIN, 3)
    elif kind == "close":
        st = STYLES[style]
        notes = [later(set_level(st["roll"](hz(st["home"] + step), rng_for(style, "roll", k)), -29), .13 * k)
                 for k, step in enumerate(st["chord"])]
        write(trim(mono_room(together(*notes), st["room"] * 1.4)), out / f"{style}_close.ogg", VOICE_GAIN, 3)
    elif kind == "loop":
        write(loop(style, what == "light"), out / f"{style}_{what}.ogg", LOOP_GAIN, 2)
    elif kind == "paper":
        write(trim(mono_room(paper(what), .12)), out / f"card_paper_{what + 1}.ogg", VOICE_GAIN, 4)
    else:
        write(trim(mono_room(thread(what, 72, 0), .5)), out / f"gold_thread{'_quick' if what < .5 else ''}.ogg", VOICE_GAIN, 4)

if __name__ == "__main__":
    out = Path(sys.argv[1])
    jobs = [("loop", s, w, out) for s in STYLES for w in ("base", "light")]
    jobs += [("voice", s, p, out) for s in STYLES for p in [*PLANETS, None]] + [("close", s, None, out) for s in STYLES]
    jobs += [("paper", None, i, out) for i in range(4)] + [("thread", None, sec, out) for sec in (.75, .35)]
    with Pool(4) as pool: pool.map(job, jobs, chunksize=1)
