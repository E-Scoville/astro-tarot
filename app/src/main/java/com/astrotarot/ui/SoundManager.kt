package com.astrotarot.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

val LocalSoundManager = compositionLocalOf<SoundManager?> { null }

class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope      = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ── SoundPool for short SFX ───────────────────────────────────────────────

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private var flipId   = 0
    private var revealId = 0
    // Written from the SoundPool load-complete callback thread, read from the UI
    // thread in playFlip()/playReveal() — needs a thread-safe backing structure.
    private val ready    = java.util.Collections.synchronizedSet(mutableSetOf<Int>())

    // Rolling reveal-chime voice count, used to taper gain when many reveals fire
    // close together (12-card spreads) so they don't sum into a muddy wash.
    // Accessed only from the UI thread (playReveal() call sites), no locking needed.
    private var recentRevealCount = 0
    private var recentRevealWindowStartMs = 0L

    // ── MediaPlayer for ambient bed ───────────────────────────────────────────
    //
    // The old procedural "crystal bowl" synth drone (generateDronePcm, below) sounded
    // harsh and is retired in favor of a bundled open-license audio file played on
    // loop, if one has been added to res/raw. Looked up by resource name via
    // getIdentifier so this compiles and safely no-ops before any file exists —
    // see docs/sound-plan.md for source candidates and file placement instructions.

    private var ambientPlayer: MediaPlayer? = null

    var muted = false
        set(value) {
            field = value
            if (value) ambientPlayer?.pause() else ambientPlayer?.start()
        }

    companion object {
        private const val AMBIENT_VOL = 0.35f
        private const val AMBIENT_RES_NAME = "ambient_bed"
        // Optional bundled one-shots in res/raw. When present they replace the
        // synthesized flip/reveal below; when absent, synthesis is used. Loaded
        // by name via getIdentifier, so they must be listed in res/raw/keep.xml
        // or the release resource shrinker will strip them (as with the cards).
        private const val FLIP_RES_NAME = "sfx_flip"
        private const val REVEAL_RES_NAME = "sfx_reveal"
        private const val REVEAL_STACK_WINDOW_MS = 900L
        private const val REVEAL_MAX_TAPERED_GAIN = 0.75f
        private const val REVEAL_MIN_GAIN = 0.30f
    }

    // ── Initialisation ────────────────────────────────────────────────────────

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) ready.add(id)
        }
        scope.launch {
            // Prefer a bundled one-shot from res/raw; fall back to runtime synthesis
            // when no such file has been added. Same graceful pattern as the ambient bed.
            flipId   = loadSfx(FLIP_RES_NAME,   "snd_flip.wav")   { generateFlipPcm() }
            revealId = loadSfx(REVEAL_RES_NAME, "snd_reveal.wav") { generateRevealPcm() }

            // Old synth-drone WAV generation is left disabled internally (see
            // generateDronePcm below) — no longer written or loaded. Ambient bed is
            // now a bundled res/raw file, set up on the main thread since MediaPlayer
            // resource loading needs a Context and is cheap (no PCM synthesis).
            withContext(Dispatchers.Main) { startAmbientPlayerIfPresent() }
        }
    }

    /**
     * Loads a short SFX into the pool: a bundled `res/raw/<resName>` file if one
     * exists, otherwise a WAV synthesized from [synth] and cached at [cacheName].
     * Returns the SoundPool sound id.
     */
    private fun loadSfx(resName: String, cacheName: String, synth: () -> ShortArray): Int {
        val resId = appContext.resources.getIdentifier(resName, "raw", appContext.packageName)
        if (resId != 0) return pool.load(appContext, resId, 1)
        val file = File(appContext.cacheDir, cacheName)
        writeWav(file, synth())
        return pool.load(file.absolutePath, 1)
    }

    // ── Public playback API ───────────────────────────────────────────────────

    fun playFlip() { if (!muted && flipId in ready) pool.play(flipId, 0.60f, 0.60f, 1, 0, 1.0f) }

    fun playReveal() {
        if (muted || revealId !in ready) return
        val gain = tapedRevealGain()
        pool.play(revealId, gain, gain, 1, 0, 1.0f)
    }

    fun pauseDrone()  { ambientPlayer?.pause() }
    fun resumeDrone() { if (!muted) ambientPlayer?.start() }

    fun release() {
        scope.cancel()
        pool.release()
        ambientPlayer?.apply { stop(); release() }
        ambientPlayer = null
    }

    // ── Reveal chime stacking mitigation ──────────────────────────────────────
    //
    // On large spreads (e.g. 12 cards) reveal chimes can fire in quick succession,
    // and with SoundPool mixing multiple full-gain 528 Hz chimes on top of each
    // other, the result sums into a muddy wash around ~68% combined amplitude.
    // We taper per-call gain down as more reveals land within a short rolling
    // window, so a burst of reveals settles into a softer, cleaner blend instead
    // of each one fighting for the same headroom.
    private fun tapedRevealGain(): Float {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - recentRevealWindowStartMs > REVEAL_STACK_WINDOW_MS) {
            recentRevealWindowStartMs = now
            recentRevealCount = 0
        }
        recentRevealCount += 1
        // 1st chime in a window plays at full gain; each additional near-simultaneous
        // chime steps down, floored so quiet reveals are still audible.
        val step = (REVEAL_MAX_TAPERED_GAIN - REVEAL_MIN_GAIN) / 6f
        val gain = REVEAL_MAX_TAPERED_GAIN - step * (recentRevealCount - 1)
        return gain.coerceIn(REVEAL_MIN_GAIN, REVEAL_MAX_TAPERED_GAIN)
    }

    // ── MediaPlayer setup — ambient bed from res/raw (bundled file, optional) ──

    private fun startAmbientPlayerIfPresent() {
        val resId = appContext.resources.getIdentifier(
            AMBIENT_RES_NAME, "raw", appContext.packageName
        )
        if (resId == 0) {
            // No ambient_bed.* file has been added to res/raw yet — no-op by design.
            // See docs/sound-plan.md for candidate sources and placement instructions.
            return
        }
        try {
            ambientPlayer = MediaPlayer.create(appContext, resId)?.apply {
                isLooping = true
                setVolume(AMBIENT_VOL, AMBIENT_VOL)
                setOnErrorListener { _, what, extra ->
                    android.util.Log.e("SoundManager", "ambient MediaPlayer error what=$what extra=$extra")
                    false
                }
                if (!muted) start()
            }
        } catch (e: Exception) {
            android.util.Log.e("SoundManager", "failed to start ambient bed player", e)
            ambientPlayer = null
        }
    }

    // ── Soundbath drone — crystal singing bowl simulation, seamless 16 s loop ──
    //
    // Crystal bowls live in the 256–768 Hz range (not bass). Their characteristic
    // "singing" quality comes from FM synthesis: a slow frequency wobble at ~3.5 Hz
    // (like a mallet rubbing the rim) modulates the carrier slightly.
    //
    // All carrier frequencies × 16 = integer  →  zero phase at loop boundary  →  seamless.
    // FM modulator 3.5 Hz × 16 = 56 cycles    →  also zero at loop boundary  ✓
    // All envelope LFOs are multiples of 1/16 Hz → also seamless ✓
    //
    // Bowls (Just Intonation based on 256 Hz):
    //   256 Hz  — C4 "middle" bowl (primary)
    //   384 Hz  — G4 perfect fifth
    //   512 Hz  — C5 octave
    //   528 Hz  — "miracle" Solfeggio tone (near C5, gentle beating with 512)
    //   768 Hz  — G5 bright shimmer
    // Each has a slightly detuned copy (± 1/16 Hz) for chorus shimmer.

    private fun generateDronePcm(sampleRate: Int = 44100): ShortArray {
        val loopSec = 16.0
        val n       = (sampleRate * loopSec).toInt()
        val out     = ShortArray(n)

        // (carrier Hz, amplitude, envelope Hz, envelope phase offset)
        // Envelope: 0.25 + 0.75*(0.5 + 0.5*sin(2π·envHz·t + phase))  →  range [0.25, 1.0]
        data class Bowl(val freq: Double, val amp: Double, val envHz: Double, val envPhase: Double)

        val bowls = listOf(
            Bowl(256.0000, 0.34, 0.0625, 0.0),          // C4 primary
            Bowl(256.0625, 0.17, 0.1250, PI / 3.0),     // C4 shimmer
            Bowl(384.0000, 0.27, 0.1250, PI / 2.0),     // G4 fifth
            Bowl(384.0625, 0.13, 0.0625, PI),            // G4 shimmer
            Bowl(512.0000, 0.19, 0.1875, PI * 1.5),     // C5 octave
            Bowl(512.0625, 0.09, 0.1250, PI * 0.75),    // C5 shimmer
            Bowl(528.0000, 0.14, 0.0625, PI * 1.25),    // 528 Hz miracle tone
            Bowl(768.0000, 0.09, 0.1875, PI * 0.33),    // G5 high sparkle
            Bowl(768.0625, 0.04, 0.2500, PI * 1.66),    // G5 shimmer
        )
        val totalAmp = bowls.sumOf { it.amp }

        // FM: 3.5 Hz "mallet on rim" wobble — gives organic singing-bowl quality
        val fmHz    = 3.5
        val fmDepth = 0.10  // radians (subtle)

        for (i in 0 until n) {
            val t   = i.toDouble() / sampleRate
            val fm  = fmDepth * sin(2.0 * PI * fmHz * t)

            var s = 0.0
            for (bowl in bowls) {
                val env   = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * bowl.envHz * t + bowl.envPhase))
                val phase = 2.0 * PI * bowl.freq * t + fm * (bowl.freq / 256.0)
                s += bowl.amp * env * sin(phase)
            }
            out[i] = (s / totalAmp * Short.MAX_VALUE * 0.78)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // ── Flip — filtered noise sweep (~180 ms) ─────────────────────────────────

    private fun generateFlipPcm(sampleRate: Int = 44100): ShortArray {
        val n   = sampleRate * 180 / 1000
        val out = ShortArray(n)
        val rng = java.util.Random(7L)
        // One-pole lowpass on the noise bed (~1.4 kHz cutoff) rounds raw Gaussian hiss
        // into a softer "cloth" whoosh — quieter top end, same overall loudness once
        // renormalized — better suited to the app's calm, premium tone than white noise.
        val cutoffHz = 1400.0
        val lpAlpha  = 1.0 - exp(-2.0 * PI * cutoffHz / sampleRate)
        val lpNorm   = 1.0 / sqrt(lpAlpha / (2.0 - lpAlpha))
        var noiseLp  = 0.0
        for (i in 0 until n) {
            val t    = i.toDouble() / n
            val tSec = i.toDouble() / sampleRate
            val env  = if (t < 0.04) t / 0.04 else exp(-6.0 * (t - 0.04))
            val freq   = 600.0 - 400.0 * t
            val sweep  = sin(2.0 * PI * freq * tSec)
            noiseLp   += lpAlpha * (rng.nextGaussian() - noiseLp)
            val sample = (0.55 * (noiseLp * lpNorm) + 0.45 * sweep) * env
            out[i] = (sample * Short.MAX_VALUE * 0.48)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // ── Reveal — 528 Hz bell chime with inharmonic partials (~1.8 s) ──────────

    private fun generateRevealPcm(sampleRate: Int = 44100): ShortArray {
        val n   = (sampleRate * 1.8).toInt()
        val out = ShortArray(n)
        val partials = listOf(
            Triple(1.000, 1.00, 2.2),
            Triple(2.756, 0.55, 3.8),
            Triple(5.404, 0.28, 6.0),
            Triple(8.933, 0.14, 9.0),
        )
        val fundamental = 528.0
        val totalAmp    = partials.sumOf { it.second }
        for (i in 0 until n) {
            val tSec   = i.toDouble() / sampleRate
            val attack = min(1.0, tSec / 0.004)
            var s      = 0.0
            for ((ratio, amp, decay) in partials)
                s += amp * exp(-decay * tSec) * sin(2.0 * PI * fundamental * ratio * tSec)
            out[i] = (s / totalAmp * attack * Short.MAX_VALUE * 0.72)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // ── WAV writer (16-bit mono PCM) ──────────────────────────────────────────

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int = 44100) {
        val dataBytes = pcm.size * 2
        file.outputStream().buffered().use { out ->
            fun le32(v: Int) = out.write(byteArrayOf(
                (v and 0xFF).toByte(), (v shr 8 and 0xFF).toByte(),
                (v shr 16 and 0xFF).toByte(), (v shr 24 and 0xFF).toByte()))
            fun le16(v: Int) = out.write(byteArrayOf(
                (v and 0xFF).toByte(), (v shr 8 and 0xFF).toByte()))
            out.write("RIFF".toByteArray());  le32(36 + dataBytes)
            out.write("WAVEfmt ".toByteArray()); le32(16)
            le16(1); le16(1); le32(sampleRate); le32(sampleRate * 2); le16(2); le16(16)
            out.write("data".toByteArray());  le32(dataBytes)
            val bytes = ByteArray(dataBytes)
            for (i in pcm.indices) {
                bytes[i * 2]     = (pcm[i].toInt() and 0xFF).toByte()
                bytes[i * 2 + 1] = (pcm[i].toInt() shr 8 and 0xFF).toByte()
            }
            out.write(bytes)
        }
    }
}
