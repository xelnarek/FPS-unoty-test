package com.example.ember.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.ember.model.ArenaType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

class AudioEngine3D {

    private companion object {
        const val SAMPLE_RATE = 22050
        const val CHANNELS = 2
        const val FRAME_SAMPLES = 512
        const val MAX_VOICES = 24
        const val REVERB_LEN = 12800 // ~0.58s cavernous cathedral buffer
        const val TWO_PI = (PI * 2.0).toFloat()

        // Voice types
        const val V_FIRE = 0
        const val V_HIT = 1
        const val V_GEM = 2
        const val V_DEATH = 3
        const val V_TELEGRAPH_SQUID = 4
        const val V_TELEGRAPH_SPIDER = 5
        const val V_TELEGRAPH_ORACLE = 6
        const val V_BELL = 7
        const val V_ULT = 8
        const val V_DASH = 9
        const val V_HURT = 10
        const val V_VOICE = 11
        const val V_PERFECT_DASH = 12
        const val V_PARRY = 13
        const val V_BOSS_ROAR = 14
        const val V_BOSS_DEATH = 15
        const val V_CUTSCENE_CHORD = 16
        const val V_UPGRADE = 17
    }

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var sfxGain = 0.85f
    @Volatile private var droneGain = 0.55f
    @Volatile private var voicesEnabled = true
    @Volatile private var arenaKind = ArenaType.CATHEDRAL
    @Volatile private var waveIntensity = 0f // 0..1
    @Volatile private var tempoFactor = 1f   // 1..1.85
    @Volatile private var lowHpFactor = 0f   // 0..1
    @Volatile private var bellDuck = 0f      // 0..1
    @Volatile private var deadMuffle = 0f    // 0..1
    @Volatile private var bossActive = false

    // Lock-free ring queue for sound triggers (no GC)
    private val queueLock = Any()
    private val qType = IntArray(64)
    private val qPan = FloatArray(64)
    private val qPitch = FloatArray(64)
    private val qGain = FloatArray(64)
    private var qHead = 0
    private var qTail = 0

    // Voice pools
    private val vActive = BooleanArray(MAX_VOICES)
    private val vType = IntArray(MAX_VOICES)
    private val vAge = FloatArray(MAX_VOICES)
    private val vDur = FloatArray(MAX_VOICES)
    private val vPhase = FloatArray(MAX_VOICES)
    private val vPhase2 = FloatArray(MAX_VOICES)
    private val vPanL = FloatArray(MAX_VOICES)
    private val vPanR = FloatArray(MAX_VOICES)
    private val vFreq = FloatArray(MAX_VOICES)
    private val vGain = FloatArray(MAX_VOICES)

    // Stereo reverb line
    private val revL = FloatArray(REVERB_LEN)
    private val revR = FloatArray(REVERB_LEN)
    private var revIdx = 0

    private var dronePhase1 = 0f
    private var dronePhase2 = 0f
    private var dronePhase3 = 0f
    private var drumTimer = 0f
    private var drumBeatIdx = 0
    private var heartbeatTimer = 0f
    private var noiseSeed = 13371337

    private var thread: Thread? = null
    private var track: AudioTrack? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "EmberAudio3D").apply {
            priority = Thread.MAX_PRIORITY - 1
            start()
        }
    }

    fun stop() {
        running = false
        thread?.join(200)
        thread = null
        runCatching {
            track?.pause()
            track?.flush()
            track?.release()
        }
        track = null
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun updateMix(
        sfxVolume: Float,
        droneVolume: Float,
        cathedralVoices: Boolean,
        arena: ArenaType,
        intensity: Float,
        lowHp: Float,
        dead: Boolean,
        tempo: Float = 1f,
        isBoss: Boolean = false
    ) {
        sfxGain = sfxVolume.coerceIn(0f, 1f)
        droneGain = droneVolume.coerceIn(0f, 1f)
        voicesEnabled = cathedralVoices
        arenaKind = arena
        waveIntensity = intensity.coerceIn(0f, 1f)
        lowHpFactor = lowHp.coerceIn(0f, 1f)
        deadMuffle = if (dead) 1f else 0f
        tempoFactor = tempo.coerceIn(1f, 2f)
        bossActive = isBoss
    }

    fun playFire(pitchJitter: Float = 1f) = enqueue(V_FIRE, 0f, pitchJitter, 0.42f)
    fun playHit(pan: Float = 0f) = enqueue(V_HIT, pan, 1f, 0.34f)
    fun playGem(streak: Int, pan: Float = 0f) {
        val ratio = 1f + (streak.coerceAtMost(28) * 0.042f)
        enqueue(V_GEM, pan, ratio, 0.38f)
    }
    fun playEnemyDeath(pan: Float, isElite: Boolean) =
        enqueue(V_DEATH, pan, if (isElite) 0.72f else 1.0f, if (isElite) 0.70f else 0.48f)

    fun playTelegraph(enemyKind: Int, pan: Float) {
        val t = when (enemyKind) {
            0 -> V_TELEGRAPH_SQUID
            1 -> V_TELEGRAPH_SPIDER
            else -> V_TELEGRAPH_ORACLE
        }
        enqueue(t, pan, if (enemyKind == 3) 1.25f else 1f, 0.36f)
    }

    fun playBell() = enqueue(V_BELL, 0f, 1f, 0.94f)
    fun playUlt() = enqueue(V_ULT, 0f, 1f, 0.84f)
    fun playDash() = enqueue(V_DASH, 0f, 1f, 0.42f)
    fun playHurt(pan: Float) = enqueue(V_HURT, pan, 1f, 0.76f)
    fun playPerfectDash() = enqueue(V_PERFECT_DASH, 0f, 1f, 0.68f)
    fun playParry() = enqueue(V_PARRY, 0f, 1f, 0.72f)
    fun playBossRoar() = enqueue(V_BOSS_ROAR, 0f, 1f, 0.95f)
    fun playBossDeath() = enqueue(V_BOSS_DEATH, 0f, 1f, 0.98f)
    fun playCutsceneChord(pitch: Float = 1f) = enqueue(V_CUTSCENE_CHORD, 0f, pitch, 0.72f)
    fun playUpgrade() = enqueue(V_UPGRADE, 0f, 1f, 0.58f)
    fun playCathedralVoice() {
        if (voicesEnabled) enqueue(V_VOICE, 0f, 1f, 0.48f)
    }

    private fun enqueue(type: Int, pan: Float, pitch: Float, gain: Float) {
        synchronized(queueLock) {
            val next = (qHead + 1) and 63
            if (next != qTail) {
                qType[qHead] = type
                qPan[qHead] = pan.coerceIn(-1f, 1f)
                qPitch[qHead] = pitch.coerceIn(0.4f, 2.8f)
                qGain[qHead] = gain.coerceIn(0f, 1f)
                qHead = next
            }
        }
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAME_SAMPLES * CHANNELS * 2)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        track = audioTrack
        runCatching { audioTrack.play() }

        val pcm = ShortArray(FRAME_SAMPLES * CHANNELS)
        val dt = 1f / SAMPLE_RATE
        var lpL = 0f
        var lpR = 0f

        while (running) {
            drainQueue()

            val revFb = when (arenaKind) {
                ArenaType.CATHEDRAL -> 0.56f
                ArenaType.ECLIPSE_ALTAR -> 0.44f
                ArenaType.OPEN_ABYSS -> 0.26f
            }
            val revMix = when (arenaKind) {
                ArenaType.CATHEDRAL -> 0.36f
                ArenaType.ECLIPSE_ALTAR -> 0.28f
                ArenaType.OPEN_ABYSS -> 0.16f
            }
            val revDelay = when (arenaKind) {
                ArenaType.CATHEDRAL -> 9000
                ArenaType.ECLIPSE_ALTAR -> 6200
                ArenaType.OPEN_ABYSS -> 3600
            }
            val pauseAtten = if (paused) 0.08f else 1.0f
            val deadAtten = 1f - deadMuffle * 0.55f
            val targetLp = if (paused || deadMuffle > 0.5f) 0.14f else if (lowHpFactor > 0.4f) 0.42f else 0.88f

            val baseDroneFreq = (if (bossActive) 38f else 46f) + waveIntensity * 14f + (tempoFactor - 1f) * 10f
            val beatPeriod = (0.66f / tempoFactor).coerceIn(0.30f, 0.70f)

            for (i in 0 until FRAME_SAMPLES) {
                bellDuck *= 0.99985f

                // Evolving cosmic horror organ drone
                dronePhase1 += TWO_PI * baseDroneFreq * dt
                dronePhase2 += TWO_PI * (baseDroneFreq * if (bossActive) 1.414f else 1.498f) * dt
                dronePhase3 += TWO_PI * (baseDroneFreq * 0.502f) * dt
                if (dronePhase1 > TWO_PI) dronePhase1 -= TWO_PI
                if (dronePhase2 > TWO_PI) dronePhase2 -= TWO_PI
                if (dronePhase3 > TWO_PI) dronePhase3 -= TWO_PI

                val droneMod = 0.72f + 0.28f * sin(dronePhase3)
                val bossGrowl = if (bossActive) 0.14f * sin(dronePhase1 * 0.5f) else 0f
                var mixL = (sin(dronePhase1) * 0.26f + sin(dronePhase2) * (0.10f + waveIntensity * 0.12f) + bossGrowl) *
                    droneMod * droneGain * pauseAtten * (1f - bellDuck * 0.4f)
                var mixR = (sin(dronePhase1 + 0.24f) * 0.26f + sin(dronePhase2 - 0.19f) * (0.10f + waveIntensity * 0.12f) - bossGrowl) *
                    droneMod * droneGain * pauseAtten * (1f - bellDuck * 0.4f)

                // Escalating multi-layer gothic war drums (kick + ritual tom + iron snare rim)
                if (!paused && deadMuffle < 0.5f && waveIntensity > 0.06f) {
                    drumTimer += dt
                    if (drumTimer >= beatPeriod) {
                        drumTimer -= beatPeriod
                        drumBeatIdx = (drumBeatIdx + 1) and 7
                    }
                    val step = drumBeatIdx
                    val kickAccent = when (step) {
                        0 -> 1.0f
                        4 -> 0.85f
                        6 -> if (bossActive || waveIntensity > 0.55f) 0.65f else 0f
                        else -> 0f
                    }
                    val kickEnv = exp(-drumTimer * (15f + tempoFactor * 4f)) * kickAccent
                    val kick = sin(drumTimer * TWO_PI * (54f - drumTimer * 120f).coerceAtLeast(28f)) * kickEnv *
                        (0.11f + waveIntensity * 0.16f + if (bossActive) 0.12f else 0f)

                    // Mid tribal tom accent on syncopated beats at rising intensity
                    var tom = 0f
                    if (waveIntensity > 0.22f || bossActive) {
                        val tomAccent = when (step) {
                            2 -> 0.72f
                            3 -> if (bossActive) 0.58f else 0.35f
                            5 -> 0.60f
                            7 -> if (waveIntensity > 0.52f || bossActive) 0.82f else 0.40f
                            else -> 0f
                        }
                        if (tomAccent > 0f) {
                            val tomEnv = exp(-drumTimer * 22f) * tomAccent
                            val tomFreq = if (step == 7) 132f else 104f
                            tom = sin(drumTimer * TWO_PI * (tomFreq - drumTimer * 95f).coerceAtLeast(62f)) * tomEnv *
                                (0.07f + waveIntensity * 0.10f)
                        }
                    }

                    // Sharp iron snare-rim / ritual clap on off-beats during high tension
                    var rimL = 0f
                    var rimR = 0f
                    if ((waveIntensity > 0.42f || bossActive) && (step == 2 || step == 6)) {
                        val rimEnv = exp(-drumTimer * 36f)
                        val n = nextNoise()
                        val crack = (n * 0.62f + sin(drumTimer * TWO_PI * 240f) * 0.38f) * rimEnv *
                            (0.06f + (if (bossActive) 0.08f else 0.04f) * waveIntensity)
                        rimL = crack * if (step == 2) 1.1f else 0.78f
                        rimR = crack * if (step == 6) 1.1f else 0.78f
                    }

                    val drumScale = droneGain * (1f - bellDuck * 0.35f)
                    mixL += (kick + tom * 0.90f + rimL) * drumScale
                    mixR += (kick + tom * 1.10f + rimR) * drumScale
                }

                // Realistic double "lub-dub" heartbeat at low shield
                if (lowHpFactor > 0.2f && !paused && deadMuffle < 0.5f) {
                    heartbeatTimer += dt
                    val period = (0.86f / (0.95f + lowHpFactor * 0.25f + (tempoFactor - 1f) * 0.32f)).coerceIn(0.46f, 0.92f)
                    if (heartbeatTimer >= period) heartbeatTimer -= period
                    val lub = if (heartbeatTimer < 0.14f) {
                        exp(-heartbeatTimer * 26f) * sin(heartbeatTimer * TWO_PI * 54f)
                    } else 0f
                    val dubOffset = heartbeatTimer - 0.17f
                    val dub = if (dubOffset >= 0f && dubOffset < 0.12f) {
                        exp(-dubOffset * 32f) * sin(dubOffset * TWO_PI * 72f) * 0.78f
                    } else 0f
                    val pulse = (lub + dub) * (0.24f + 0.18f * lowHpFactor) * lowHpFactor
                    mixL += pulse
                    mixR += pulse
                }

                // Synthesize active SFX voices
                var dryL = 0f
                var dryR = 0f
                var sendRevL = 0f
                var sendRevR = 0f

                for (v in 0 until MAX_VOICES) {
                    if (!vActive[v]) continue
                    val age = vAge[v]
                    val dur = vDur[v]
                    if (age >= dur) {
                        vActive[v] = false
                        continue
                    }
                    val t = age / dur
                    var s = 0f
                    var send = 0.15f
                    val f = vFreq[v]
                    val p = vPhase[v]

                    when (vType[v]) {
                        V_FIRE -> {
                            val env = exp(-t * 9.5f)
                            val n = nextNoise()
                            s = (sin(p) * 0.55f + n * 0.45f) * env
                            vPhase[v] = p + TWO_PI * (f * (1f - t * 0.68f)) * dt
                            send = 0.12f
                        }
                        V_HIT -> {
                            val env = exp(-t * 20f)
                            s = sin(p) * env
                            vPhase[v] = p + TWO_PI * f * dt
                            send = 0.08f
                        }
                        V_GEM -> {
                            val env = exp(-t * 7.5f)
                            s = (sin(p) * 0.7f + sin(vPhase2[v]) * 0.3f) * env
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.5f) * dt
                            send = 0.25f
                        }
                        V_DEATH -> {
                            val env = exp(-t * 4.5f)
                            val n = nextNoise()
                            s = (sin(p) * 0.5f + n * 0.5f) * env
                            vPhase[v] = p + TWO_PI * (f * (1f - t * 0.55f)) * dt
                            send = 0.35f
                        }
                        V_TELEGRAPH_SQUID -> {
                            val env = sin(t * PI.toFloat())
                            s = sin(p) * env * 0.6f
                            vPhase[v] = p + TWO_PI * (f + t * 340f) * dt
                            send = 0.30f
                        }
                        V_TELEGRAPH_SPIDER -> {
                            val env = sin(t * PI.toFloat())
                            s = (sin(p) * 0.5f + nextNoise() * 0.2f) * env * 0.6f
                            vPhase[v] = p + TWO_PI * (f * (0.7f + t * 0.9f)) * dt
                            send = 0.20f
                        }
                        V_TELEGRAPH_ORACLE -> {
                            val env = sin(t * PI.toFloat())
                            s = (sin(p) * 0.55f + sin(vPhase2[v]) * 0.45f) * env * 0.7f
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.18f) * dt
                            send = 0.50f
                        }
                        V_BELL -> {
                            val env = exp(-t * 2.2f)
                            val p2 = vPhase2[v]
                            s = (sin(p) * 0.45f + sin(p * 2.0f) * 0.22f + sin(p2) * 0.24f + sin(p * 4.07f) * 0.09f) * env
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = p2 + TWO_PI * (f * 2.756f) * dt
                            send = 0.85f
                        }
                        V_ULT -> {
                            val env = exp(-t * 3.0f)
                            s = (sin(p) * 0.65f + sin(vPhase2[v]) * 0.25f + nextNoise() * 0.1f) * env
                            vPhase[v] = p + TWO_PI * (f * (1f - t * 0.7f)) * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 2.01f) * dt
                            send = 0.65f
                        }
                        V_DASH -> {
                            val env = (1f - t) * (1f - t)
                            s = (nextNoise() * 0.6f + sin(p) * 0.4f) * env
                            vPhase[v] = p + TWO_PI * (140f + t * 240f) * dt
                            send = 0.15f
                        }
                        V_HURT -> {
                            val env = exp(-t * 6.5f)
                            s = (sin(p) * 0.7f + nextNoise() * 0.3f) * env
                            vPhase[v] = p + TWO_PI * (95f * (1f - t * 0.5f)) * dt
                            send = 0.30f
                        }
                        V_VOICE -> {
                            val env = sin(t * PI.toFloat())
                            s = (sin(p) * 0.4f + sin(vPhase2[v]) * 0.35f + sin(p * 1.5f) * 0.25f) * env * 0.55f
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.25f) * dt
                            send = 0.78f
                        }
                        V_PERFECT_DASH -> {
                            val env = exp(-t * 5.2f)
                            s = (sin(p) * 0.55f + sin(vPhase2[v]) * 0.45f) * env
                            vPhase[v] = p + TWO_PI * (f * (1f + t * 0.35f)) * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.5f) * dt
                            send = 0.55f
                        }
                        V_PARRY -> {
                            val env = exp(-t * 4.8f)
                            s = (sin(p) * 0.48f + sin(vPhase2[v]) * 0.32f + nextNoise() * 0.2f * exp(-t * 14f)) * env
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 2.41f) * dt
                            send = 0.68f
                        }
                        V_BOSS_ROAR -> {
                            val env = sin(t * PI.toFloat()) * (1f - t * 0.3f)
                            val mod = 1f + 0.12f * sin(p * 0.22f)
                            s = (sin(p) * 0.52f + sin(vPhase2[v]) * 0.32f + nextNoise() * 0.22f) * env
                            vPhase[v] = p + TWO_PI * (f * mod * (1f - t * 0.42f)) * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.414f * (1f - t * 0.38f)) * dt
                            send = 0.88f
                        }
                        V_BOSS_DEATH -> {
                            val env = exp(-t * 1.8f)
                            s = (sin(p) * 0.48f + sin(vPhase2[v]) * 0.30f + nextNoise() * 0.32f) * env
                            vPhase[v] = p + TWO_PI * (f * (1f - t * 0.55f)) * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 2.756f) * dt
                            send = 0.92f
                        }
                        V_CUTSCENE_CHORD -> {
                            val env = sin(t * PI.toFloat())
                            s = (sin(p) * 0.38f + sin(p * 1.5f) * 0.28f + sin(vPhase2[v]) * 0.34f) * env
                            vPhase[v] = p + TWO_PI * f * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.189f) * dt // dark minor third
                            send = 0.86f
                        }
                        V_UPGRADE -> {
                            val env = exp(-t * 4.2f)
                            s = (sin(p) * 0.55f + sin(vPhase2[v]) * 0.45f) * env
                            vPhase[v] = p + TWO_PI * (f + t * 220f) * dt
                            vPhase2[v] = vPhase2[v] + TWO_PI * (f * 1.5f + t * 330f) * dt
                            send = 0.45f
                        }
                    }

                    val out = s * vGain[v]
                    val l = out * vPanL[v]
                    val r = out * vPanR[v]
                    dryL += l
                    dryR += r
                    sendRevL += l * send
                    sendRevR += r * send
                    vAge[v] = age + dt
                }

                // Stereo cathedral reverb tap
                val readIdx = (revIdx - revDelay + REVERB_LEN) % REVERB_LEN
                val rTapL = revL[readIdx]
                val rTapR = revR[readIdx]
                revL[revIdx] = sendRevL + rTapR * revFb
                revR[revIdx] = sendRevR + rTapL * revFb
                revIdx++
                if (revIdx >= REVERB_LEN) revIdx = 0

                val sfxScale = sfxGain * pauseAtten * deadAtten
                val rawL = mixL + (dryL + rTapL * revMix) * sfxScale
                val rawR = mixR + (dryR + rTapR * revMix) * sfxScale

                lpL += (rawL - lpL) * targetLp
                lpR += (rawR - lpR) * targetLp

                val outL = softClip(lpL)
                val outR = softClip(lpR)
                val idx = i * 2
                pcm[idx] = (outL * 30000f).toInt().coerceIn(-32767, 32767).toShort()
                pcm[idx + 1] = (outR * 30000f).toInt().coerceIn(-32767, 32767).toShort()
            }

            runCatching { audioTrack.write(pcm, 0, pcm.size) }
        }
    }

    private fun drainQueue() {
        while (true) {
            val type: Int
            val pan: Float
            val pitch: Float
            val gain: Float
            synchronized(queueLock) {
                if (qTail == qHead) return
                type = qType[qTail]
                pan = qPan[qTail]
                pitch = qPitch[qTail]
                gain = qGain[qTail]
                qTail = (qTail + 1) and 63
            }
            spawnVoice(type, pan, pitch, gain)
        }
    }

    private fun spawnVoice(type: Int, pan: Float, pitch: Float, gain: Float) {
        var slot = -1
        var oldestAge = -1f
        var oldestSlot = 0
        for (i in 0 until MAX_VOICES) {
            if (!vActive[i]) {
                slot = i
                break
            }
            if (vAge[i] > oldestAge) {
                oldestAge = vAge[i]
                oldestSlot = i
            }
        }
        if (slot == -1) slot = oldestSlot

        val pNorm = (pan + 1f) * 0.5f
        vActive[slot] = true
        vType[slot] = type
        vAge[slot] = 0f
        vPhase[slot] = 0f
        vPhase2[slot] = 0f
        vGain[slot] = gain
        vPanL[slot] = (1f - pNorm * 0.65f)
        vPanR[slot] = (0.35f + pNorm * 0.65f)

        when (type) {
            V_FIRE -> { vDur[slot] = 0.14f; vFreq[slot] = 420f * pitch }
            V_HIT -> { vDur[slot] = 0.06f; vFreq[slot] = 1120f * pitch }
            V_GEM -> { vDur[slot] = 0.24f; vFreq[slot] = 520f * pitch }
            V_DEATH -> { vDur[slot] = 0.34f; vFreq[slot] = 185f * pitch }
            V_TELEGRAPH_SQUID -> { vDur[slot] = 0.32f; vFreq[slot] = 360f * pitch }
            V_TELEGRAPH_SPIDER -> { vDur[slot] = 0.26f; vFreq[slot] = 240f * pitch }
            V_TELEGRAPH_ORACLE -> { vDur[slot] = 0.45f; vFreq[slot] = 165f * pitch }
            V_BELL -> { vDur[slot] = 2.05f; vFreq[slot] = 146.8f; bellDuck = 1f }
            V_ULT -> { vDur[slot] = 0.96f; vFreq[slot] = 110f }
            V_DASH -> { vDur[slot] = 0.22f; vFreq[slot] = 160f }
            V_HURT -> { vDur[slot] = 0.26f; vFreq[slot] = 100f }
            V_VOICE -> { vDur[slot] = 1.15f; vFreq[slot] = 196f }
            V_PERFECT_DASH -> { vDur[slot] = 0.38f; vFreq[slot] = 740f }
            V_PARRY -> { vDur[slot] = 0.45f; vFreq[slot] = 580f }
            V_BOSS_ROAR -> { vDur[slot] = 1.75f; vFreq[slot] = 92f; bellDuck = 0.85f }
            V_BOSS_DEATH -> { vDur[slot] = 2.2f; vFreq[slot] = 128f; bellDuck = 1f }
            V_CUTSCENE_CHORD -> { vDur[slot] = 2.4f; vFreq[slot] = 110f * pitch }
            V_UPGRADE -> { vDur[slot] = 0.42f; vFreq[slot] = 440f }
        }
    }

    private fun nextNoise(): Float {
        var x = noiseSeed
        x = x xor (x shl 13)
        x = x xor (x shr 17)
        x = x xor (x shl 5)
        noiseSeed = x
        return (x and 0xFFFF) / 32768f - 1f
    }

    private fun softClip(x: Float): Float {
        val ax = abs(x)
        return if (ax < 0.7f) x else (x / (0.7f + ax * 0.65f))
    }
}
