package com.astrotarot.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit
import com.astrotarot.engine.data.LocalEphemerisCalculator
import com.astrotarot.engine.domain.model.CelestialBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

val LocalSoundManager = compositionLocalOf<SoundManager?> { null }

class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    // Everything here runs on the main thread, except the loading of files.
    private val scope      = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // ── SoundPool for short SFX ───────────────────────────────────────────────

    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_SFX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    // What is loaded, by file name. Only the chosen set is kept, since the voices take up
    // far more room in memory than they do in the app. Main thread only.
    private val samples = mutableMapOf<String, Int>()
    private val loading = Mutex()
    // Written from the SoundPool load-complete callback thread, read from the UI thread —
    // needs a thread-safe backing structure.
    private val ready    = java.util.Collections.synchronizedSet(mutableSetOf<Int>())

    // Length of the current run of closely spaced reveal chimes, used to taper gain
    // on big spreads (7 and 12 cards) so they don't sum into a muddy wash.
    // Accessed only from the UI thread (playReveal() call sites), no locking needed.
    private var revealRunLength = 0
    private var lastRevealMs = 0L

    // ── MediaPlayers for the background ───────────────────────────────────────
    //
    // The simple set has one loop of music. The others have two loops of unlike length,
    // so the pair takes 48 minutes to repeat, and the brighter one rises as the Moon fills.

    private class Loop(val player: MediaPlayer, val level: Float, val followsMoon: Boolean)

    private var loops = emptyList<Loop>()
    private var loopsFor: SoundSet? = null
    private var moon = 0.5f

    /** What the reader is doing, which decides how far the music leans back. */
    enum class Scene(internal val music: Float) { BROWSING(1f), DRAWING(0.63f), READING(0.22f) }

    private var scene = Scene.BROWSING
    private var lean = 1f
    private var leaning: Job? = null

    // Everything below is touched only from the main thread.

    // True between the activity's onResume and onPause. The bed finishes loading on
    // its own schedule, so it checks this rather than assuming the app is still visible.
    private var inForeground = false

    // Another app was already playing when this one came to the front, or has taken
    // over since. The bed stays quiet instead of cutting off someone's music.
    private var yieldToOtherAudio = false
    private var hasFocus = false

    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val ambientAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val focusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(ambientAttributes)
            .setOnAudioFocusChangeListener { change -> onFocusChange(change) }
            .build()

    // The reader's sound choices, saved on the phone. They are held as Compose state,
    // so a switch or icon that reads one redraws when it changes.
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val musicOnState = mutableStateOf(prefs.getBoolean(KEY_MUSIC_ON, true))
    private val cardSoundsOnState = mutableStateOf(prefs.getBoolean(KEY_CARD_SOUNDS_ON, true))

    /** Whether the ambient music plays. On by default. */
    var musicOn: Boolean
        get() = musicOnState.value
        set(value) {
            musicOnState.value = value
            prefs.edit { putBoolean(KEY_MUSIC_ON, value) }
            updateAmbient()
        }

    /** Whether cards make a sound as they turn. On by default. */
    var cardSoundsOn: Boolean
        get() = cardSoundsOnState.value
        set(value) {
            cardSoundsOnState.value = value
            prefs.edit { putBoolean(KEY_CARD_SOUNDS_ON, value) }
        }

    private val soundSetState = mutableStateOf(SoundSet.byKey(prefs.getString(KEY_SOUND_SET, null)))

    /** Which sounds the app uses. Choosing one plays a few notes of it. */
    var soundSet: SoundSet
        get() = soundSetState.value
        set(value) {
            if (value == soundSetState.value) return
            soundSetState.value = value
            prefs.edit { putString(KEY_SOUND_SET, value.key) }
            scope.launch { load(value, preview = true) }
        }

    /** One switch over both settings: true when everything is off. */
    var muted: Boolean
        get() = !musicOn && !cardSoundsOn
        set(value) {
            musicOn = !value
            cardSoundsOn = !value
        }

    companion object {
        private const val PREFS_NAME = "astrotarot_sound"
        private const val KEY_MUSIC_ON = "music_on"
        private const val KEY_CARD_SOUNDS_ON = "card_sounds_on"
        private const val KEY_SOUND_SET = "sound_set"

        // Levels are balanced against each other: a chime lands about 6 dB above the
        // bed and a card flip about 3 dB below it. See docs/audio-attribution.md
        // before changing one of them on its own.
        private const val AMBIENT_VOL = 0.25f
        private const val FLIP_GAIN = 0.60f
        private const val AMBIENT_RES_NAME = "ambient_bed"
        // The simple set's one-shots. When the files are absent, synthesis is used. All
        // sounds are loaded by name via getIdentifier, so they must be listed in
        // res/raw/keep.xml or the release resource shrinker will strip them (as with
        // the cards).
        private const val FLIP_RES_NAME = "sfx_flip"
        private const val REVEAL_RES_NAME = "sfx_reveal"
        // The files of the other sets, which all share the same levels.
        private const val LOOP_VOL = 0.30f
        private const val VOICE_GAIN = 0.42f
        private const val PAPERS = 4
        private const val THREAD = "gold_thread"
        private const val QUICK_THREAD = "gold_thread_quick"
        // Bowls ring for up to 7 s, so quick reveals overlap. With too few streams
        // SoundPool cuts them off mid-ring.
        private const val MAX_SFX_STREAMS = 24
        // RevealScreen turns cards 450 ms apart within a row of a large spread and
        // over a second apart otherwise, so only those rows count as a run.
        private const val REVEAL_RUN_GAP_MS = 600L
        private const val REVEAL_MAX_GAIN = 0.65f
        private const val REVEAL_MIN_GAIN = 0.26f
    }

    // ── Initialisation ────────────────────────────────────────────────────────

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) ready.add(id)
        }
        scope.launch { load(soundSet) }
    }

    private fun closeFile(set: SoundSet) = "${set.key}_close"

    private fun filesOf(set: SoundSet): List<String> =
        if (set.music == null) listOf(FLIP_RES_NAME, REVEAL_RES_NAME)
        else (CelestialBody.entries + null).flatMap { listOf(set.voiceFile(it, false), set.voiceFile(it, true)) } +
            (1..PAPERS).map { "card_paper_$it" } + THREAD + QUICK_THREAD + closeFile(set)

    /** Swaps in [set], one at a time. A choice already overtaken by a newer one is dropped. */
    private suspend fun load(set: SoundSet, preview: Boolean = false) {
        loading.withLock {
            if (set != soundSet) return
            val wanted = filesOf(set)
            for (name in samples.keys - wanted.toSet()) samples.remove(name)?.let { ready.remove(it); pool.unload(it) }
            val missing = wanted - samples.keys
            samples += withContext(Dispatchers.IO) { missing.associateWith(::loadSfx) }
            moon = withContext(Dispatchers.Default) { moonNow() }
            if (loopsFor != set) startLoops(set)
        }
        if (preview) preview(set)
    }

    private suspend fun preview(set: SoundSet) {
        val id = samples[if (set.music == null) REVEAL_RES_NAME else closeFile(set)] ?: return
        repeat(40) { if (id !in ready) delay(50) }
        if (set == soundSet) play(id, if (set.music == null) REVEAL_MAX_GAIN else VOICE_GAIN)
    }

    private fun moonNow(): Float =
        moonLight(moonAge(LocalEphemerisCalculator.calculate(0.0, 0.0, System.currentTimeMillis()).positions))

    /**
     * Loads a short sound from `res/raw`. If the simple set's files are absent, they are
     * synthesized and cached instead. Returns the SoundPool sound id, or 0.
     */
    private fun loadSfx(name: String): Int {
        val resId = appContext.resources.getIdentifier(name, "raw", appContext.packageName)
        if (resId != 0) return pool.load(appContext, resId, 1)
        val synth = when (name) {
            FLIP_RES_NAME   -> generateFlipPcm()
            REVEAL_RES_NAME -> generateRevealPcm()
            else            -> return 0
        }
        val file = File(appContext.cacheDir, "$name.wav")
        writeWav(file, synth)
        return pool.load(file.absolutePath, 1)
    }

    // ── Public playback API ───────────────────────────────────────────────────

    /** Plays a loaded sound, from -1 (left) to 1 (right). Returns its stream, or 0. */
    private fun play(id: Int?, gain: Float, pan: Float = 0f, rate: Float = 1f): Int {
        if (!cardSoundsOn || !inForeground || id == null || id !in ready) return 0
        return pool.play(id, gain * leftShare(pan), gain * rightShare(pan), 1, 0, rate)
    }

    // Equally loud wherever it is placed; in the middle, both are 1.
    private fun leftShare(pan: Float) = sqrt(2f) * cos((pan + 1) * PI.toFloat() / 4)
    private fun rightShare(pan: Float) = sqrt(2f) * sin((pan + 1) * PI.toFloat() / 4)

    /** Where a card lies in its row of three. */
    private fun panOf(card: Int) = (card % 3 - 1) * 0.38f

    /** The gold thread sets out from its planet. */
    fun playThread(card: Int, brisk: Boolean) {
        play(samples[if (brisk) QUICK_THREAD else THREAD], VOICE_GAIN, panOf(card))
    }

    /** The card starts to turn over. */
    fun playFlip(card: Int) {
        if (soundSet.music == null) play(samples[FLIP_RES_NAME], FLIP_GAIN)
        else play(samples["card_paper_${card % PAPERS + 1}"], VOICE_GAIN, panOf(card))
    }

    /**
     * The voice of the [planet] that brought card number [card] of [count]. Call it as the
     * thread sets out: it waits until the thread lands, [landsInMs] from now, and a
     * reversed card begins its indrawn breath a little before that.
     */
    suspend fun playVoice(card: Int, count: Int, planet: CelestialBody?, reversed: Boolean, landsInMs: Long) {
        val set = soundSet
        val music = set.music ?: return
        val rate = music.rate(planet, music.tune(count)[card])
        val lead = if (reversed) (REVERSED_LEAD_MS / rate).toLong() else 0L
        delay((landsInMs - lead).coerceAtLeast(0))
        val stream = play(samples[set.voiceFile(planet, reversed)], VOICE_GAIN, panOf(card), rate)
        // On a big spread each card gives way to the ones after it, or they pile up.
        if (stream != 0 && count > 3 && card < count - 1) scope.launch { letGo(stream, panOf(card)) }
    }

    private suspend fun letGo(stream: Int, pan: Float) {
        delay(1500)
        for (step in 29 downTo 0) {
            val gain = VOICE_GAIN * step / 30 * step / 30
            pool.setVolume(stream, gain * leftShare(pan), gain * rightShare(pan))
            delay(80)
        }
        pool.stop(stream)
    }

    /** The card's face has come round. The last one brings the draw to a close. */
    fun playReveal(card: Int, count: Int) {
        val set = soundSet
        if (set.music == null) play(samples[REVEAL_RES_NAME], taperedRevealGain())
        else if (card == count - 1) play(samples[closeFile(set)], VOICE_GAIN)
    }

    /** Lets the music lean back for a draw, and further back while someone reads. */
    fun enter(scene: Scene) {
        if (scene == this.scene) return
        this.scene = scene
        leaning?.cancel()
        leaning = scope.launch {
            val from = lean
            val steps = if (scene == Scene.READING) 80 else 25
            for (step in 1..steps) {
                lean = from + (scene.music - from) * step / steps
                setLoopVolumes()
                delay(50)
            }
        }
    }

    private fun setLoopVolumes() {
        // The simple set plays on at one level, as it always has.
        val scale = if (loopsFor?.music == null) 1f else lean
        for (loop in loops) {
            val volume = loop.level * scale * if (loop.followsMoon) moon else 1f
            loop.player.setVolume(volume, volume)
        }
    }

    /** Call from onPause. */
    fun pauseDrone() {
        inForeground = false
        updateAmbient()
    }

    /** Call from onResume. */
    fun resumeDrone() {
        inForeground = true
        yieldToOtherAudio = audioManager.isMusicActive
        updateAmbient()
    }

    /** Starts or pauses the bed to match the current state. Safe to call at any time. */
    private fun updateAmbient() {
        if (loops.isEmpty()) return
        if (inForeground && musicOn && !yieldToOtherAudio) {
            if (!hasFocus) {
                hasFocus = audioManager.requestAudioFocus(focusRequest) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
            if (hasFocus) loops.forEach { if (!it.player.isPlaying) it.player.start() }
        } else {
            loops.forEach { if (it.player.isPlaying) it.player.pause() }
            if (hasFocus) {
                audioManager.abandonAudioFocusRequest(focusRequest)
                hasFocus = false
            }
        }
    }

    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                updateAmbient()
            }
            // Something else started playing for good. Stay quiet until the reader
            // next comes back to the app.
            AudioManager.AUDIOFOCUS_LOSS -> {
                yieldToOtherAudio = true
                updateAmbient()
            }
            // A call or a voice prompt. Focus is still ours, and GAIN follows.
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ->
                loops.forEach { if (it.player.isPlaying) it.player.pause() }
            // ..._CAN_DUCK needs nothing: Android lowers the volume itself.
        }
    }

    fun release() {
        scope.cancel()
        pool.release()
        audioManager.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
        releaseLoops()
    }

    // ── Reveal chime stacking mitigation ──────────────────────────────────────
    //
    // On large spreads the reveal chimes overlap heavily, and mixing many at full
    // gain sums into a muddy wash. Each chime in a closely spaced run plays a step
    // quieter than the last, down to a floor, so the run settles into a soft blend.
    private fun taperedRevealGain(): Float {
        val now = android.os.SystemClock.elapsedRealtime()
        revealRunLength = if (now - lastRevealMs > REVEAL_RUN_GAP_MS) 0 else revealRunLength + 1
        lastRevealMs = now
        val step = (REVEAL_MAX_GAIN - REVEAL_MIN_GAIN) / 6f
        return (REVEAL_MAX_GAIN - step * revealRunLength).coerceAtLeast(REVEAL_MIN_GAIN)
    }

    // ── MediaPlayer setup — the background, from res/raw ──────────────────────

    private fun releaseLoops() {
        loops.forEach { it.player.release() }
        loops = emptyList()
        loopsFor = null
    }

    private fun startLoops(set: SoundSet) {
        releaseLoops()
        loops = if (set.music == null) listOfNotNull(loop(AMBIENT_RES_NAME, AMBIENT_VOL, false))
        else listOfNotNull(loop("${set.key}_base", LOOP_VOL, false), loop("${set.key}_light", LOOP_VOL, true))
        loopsFor = set
        setLoopVolumes()
        updateAmbient()
    }

    private fun loop(name: String, level: Float, followsMoon: Boolean): Loop? {
        val resId = appContext.resources.getIdentifier(name, "raw", appContext.packageName)
        if (resId == 0) return null
        return try {
            MediaPlayer.create(
                appContext, resId, ambientAttributes, audioManager.generateAudioSessionId()
            )?.let { player ->
                player.isLooping = true
                player.setOnErrorListener { _, what, extra ->
                    android.util.Log.e("SoundManager", "$name: MediaPlayer error what=$what extra=$extra")
                    false
                }
                Loop(player, level, followsMoon)
            }
        } catch (e: Exception) {
            android.util.Log.e("SoundManager", "failed to start $name", e)
            null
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
