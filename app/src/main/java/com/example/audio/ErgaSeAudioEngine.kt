package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Synthesizes a seamless looping 128 BPM dark-synthwave RPG workout soundtrack
 * plus crisp system SFX and tactile vibration alerts with zero external assets.
 */
object ErgaSeAudioEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var musicTrack: AudioTrack? = null

    @Volatile
    private var musicBytes: ByteArray? = null

    @Volatile
    private var musicPreparing = false

    @Volatile
    private var shouldPlayMusic = false

    @Volatile
    private var currentVolume = 0.45f

    private val trackLock = Any()

    private fun musicGainFromVolume(volume: Float): Float =
        (volume.coerceIn(0f, 1f).pow(1.6f) * 0.72f).coerceIn(0f, 0.72f)

    private fun musicAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    private fun sfxAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    fun updateMusicState(muted: Boolean, musicEnabled: Boolean, volume: Float, inForeground: Boolean) {
        currentVolume = volume.coerceIn(0f, 1f)
        val gain = musicGainFromVolume(currentVolume)
        shouldPlayMusic = !muted && musicEnabled && inForeground && currentVolume > 0.01f

        val track = synchronized(trackLock) { musicTrack }
        if (!shouldPlayMusic) {
            runCatching {
                if (track != null && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            }
            return
        }

        if (track != null) {
            runCatching {
                track.setVolume(gain)
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
            }
            return
        }

        synchronized(trackLock) {
            if (musicPreparing) return
            musicPreparing = true
        }
        scope.launch {
            try {
                val pcm = musicBytes ?: generateWorkoutLoopPcm().also { musicBytes = it }
                val newTrack = AudioTrack.Builder()
                    .setAudioAttributes(musicAttributes())
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                newTrack.write(pcm, 0, pcm.size)
                newTrack.setLoopPoints(0, pcm.size / 2, -1)
                newTrack.setVolume(musicGainFromVolume(currentVolume))
                val playNow = synchronized(trackLock) {
                    val prev = musicTrack
                    if (prev != null && prev !== newTrack) {
                        runCatching {
                            prev.pause()
                            prev.release()
                        }
                    }
                    musicTrack = newTrack
                    shouldPlayMusic
                }
                if (playNow) {
                    newTrack.play()
                }
            } catch (_: Throwable) {
                // Ignore audio hardware failures on headless/emulated environments
            } finally {
                synchronized(trackLock) { musicPreparing = false }
            }
        }
    }

    fun releaseMusic() {
        val old = synchronized(trackLock) {
            shouldPlayMusic = false
            val t = musicTrack
            musicTrack = null
            t
        }
        runCatching {
            old?.pause()
            old?.flush()
            old?.release()
        }
    }

    private fun noteFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /**
     * Generates an 8-bar seamless 128 BPM dark D-minor workout pulse (15.0 seconds):
     * - Four-on-the-floor punchy kick drum
     * - Crisp snare on beats 2 & 4 + off-beat hi-hats
     * - Driving 16th-note saw/sub bassline (Dm - Bb - Gm - A)
     * - Subtle dark system pad & rising arpeggio energy
     */
    private fun generateWorkoutLoopPcm(): ByteArray {
        val bpm = 128.0
        val beatSec = 60.0 / bpm
        val barSec = beatSec * 4.0
        val totalBars = 8
        val totalSec = barSec * totalBars
        val totalSamples = (totalSec * SAMPLE_RATE).toInt()
        val out = ByteArray(totalSamples * 2)
        val rng = Random(42)

        // Chord roots per bar in MIDI (D minor dark energy progression)
        val bassRoots = intArrayOf(38, 38, 34, 34, 31, 31, 33, 33) // D2, D2, Bb1, Bb1, G1, G1, A1, A1
        val padTriads = arrayOf(
            intArrayOf(50, 53, 57), // Dm
            intArrayOf(50, 53, 57),
            intArrayOf(46, 50, 53), // Bb
            intArrayOf(46, 50, 53),
            intArrayOf(43, 46, 50), // Gm
            intArrayOf(43, 46, 50),
            intArrayOf(45, 49, 52), // A
            intArrayOf(45, 49, 52)
        )
        val arpPattern = intArrayOf(0, 1, 2, 1, 0, 2, 1, 2)

        var lpState = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val barFloat = t / barSec
            val barIdx = floor(barFloat).toInt().coerceIn(0, totalBars - 1)
            val beatInBar = (t - barIdx * barSec) / beatSec
            val beatPos = beatInBar - floor(beatInBar)
            val beatIdx = floor(beatInBar).toInt()
            val step16Float = beatInBar * 4.0
            val step16Idx = floor(step16Float).toInt()
            val step16Pos = step16Float - step16Idx
            val stepSec = beatSec / 4.0
            val stepT = step16Pos * stepSec
            val beatT = beatPos * beatSec

            // 1. Kick drum on every quarter note (four-on-the-floor drive)
            val kickEnv = exp(-beatT * 24.0)
            val kickPitch = 52.0 + 110.0 * exp(-beatT * 36.0)
            val kick = sin(2.0 * PI * kickPitch * beatT) * kickEnv * 0.72

            // 2. Snare / clap on beats 2 & 4 (beatIdx == 1 or 3)
            var snare = 0.0
            if (beatIdx == 1 || beatIdx == 3) {
                val snEnv = exp(-beatT * 18.0)
                val body = sin(2.0 * PI * 190.0 * beatT) * exp(-beatT * 28.0) * 0.25
                val noise = (rng.nextDouble() * 2.0 - 1.0) * snEnv * 0.28
                snare = body + noise
            }

            // 3. Driving off-beat & 16th hi-hat
            val hatAccent = if (step16Idx % 4 == 2) 0.14 else if (step16Idx % 2 == 1) 0.06 else 0.03
            val hatEnv = exp(-stepT * 75.0)
            val hat = (rng.nextDouble() * 2.0 - 1.0) * hatEnv * hatAccent

            // 4. Driving 16th-note dark synth bassline with sidechain ducking on kick
            val bassMidi = bassRoots[barIdx] + (if (step16Idx % 4 == 3) 12 else 0)
            val bassFreq = noteFreq(bassMidi)
            val rawSaw = 2.0 * ((t * bassFreq) - floor(t * bassFreq + 0.5))
            val sub = sin(2.0 * PI * bassFreq * t)
            val bassEnv = exp(-stepT * 9.5) * (0.45 + 0.55 * (1.0 - exp(-beatT * 14.0)))
            val rawBass = (rawSaw * 0.55 + sub * 0.45) * bassEnv
            // Gentle one-pole low-pass filter so bass feels warm and punchy
            lpState += 0.19 * (rawBass - lpState)
            val bass = lpState * 0.52

            // 5. Atmospheric dark chord pad (subtle swell)
            val triad = padTriads[barIdx]
            val padSidechain = 0.55 + 0.45 * (1.0 - exp(-beatT * 9.0))
            val pad = (
                sin(2.0 * PI * noteFreq(triad[0]) * t) +
                    sin(2.0 * PI * noteFreq(triad[1]) * t) +
                    sin(2.0 * PI * noteFreq(triad[2]) * t)
                ) * 0.048 * padSidechain

            // 6. RPG System arpeggio on eighth notes (gives workout momentum on bars 3–8)
            var arp = 0.0
            if (barIdx >= 2) {
                val eighthIdx = (step16Idx / 2) % arpPattern.size
                val eighthT = ((step16Idx % 2) * stepSec) + stepT
                val arpNote = triad[arpPattern[eighthIdx]] + 12
                val arpEnv = exp(-eighthT * 11.0)
                arp = sin(2.0 * PI * noteFreq(arpNote) * t) * arpEnv * 0.095
            }

            // Soft limiter + smooth 20ms loop edge fade + clean headroom below SFX
            var mix = tanh((kick + snare + hat + bass + pad + arp) * 0.78)
            val fadeSamples = 441
            if (i < fadeSamples) mix *= i.toDouble() / fadeSamples
            if (i > totalSamples - fadeSamples) mix *= (totalSamples - i).toDouble() / fadeSamples

            val sample = (mix * 21000.0).toInt().coerceIn(-32767, 32767)
            out[i * 2] = (sample and 0xFF).toByte()
            out[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun playNotes(muted: Boolean, sfxEnabled: Boolean, notes: List<Pair<Double, Double>>, gain: Double = 0.45) {
        if (muted || !sfxEnabled) return
        scope.launch {
            try {
                val totalDur = notes.sumOf { it.second }
                val totalSamples = (totalDur * SAMPLE_RATE).toInt().coerceAtLeast(1)
                val pcm = ByteArray(totalSamples * 2)
                var cursor = 0
                for ((freq, dur) in notes) {
                    val count = (dur * SAMPLE_RATE).toInt().coerceAtLeast(1)
                    for (j in 0 until count) {
                        val idx = cursor + j
                        if (idx >= totalSamples) break
                        val lt = j.toDouble() / SAMPLE_RATE
                        val attack = (lt / 0.006).coerceAtMost(1.0)
                        val decay = exp(-lt * (5.5 / dur.coerceAtLeast(0.06)))
                        val wave = if (freq <= 0.0) 0.0 else (sin(2.0 * PI * freq * lt) + 0.25 * sin(4.0 * PI * freq * lt))
                        val s = (wave * attack * decay * gain * 30000.0).toInt().coerceIn(-32767, 32767)
                        pcm[idx * 2] = (s and 0xFF).toByte()
                        pcm[idx * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                    }
                    cursor += count
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(sfxAttributes())
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (totalDur * 1000).toLong() + 180L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore safely on restricted devices
            }
        }
    }

    fun playCheck(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(muted, sfxEnabled, listOf(587.33 to 0.07, 880.0 to 0.12), gain = 0.35)
    }

    fun playLevelUp(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(
            muted, sfxEnabled,
            listOf(587.33 to 0.09, 739.99 to 0.09, 880.0 to 0.11, 1174.66 to 0.28),
            gain = 0.48
        )
    }

    fun playBossHit(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(muted, sfxEnabled, listOf(140.0 to 0.08, 82.41 to 0.16), gain = 0.58)
    }

    fun playTimerDone(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(
            muted, sfxEnabled,
            listOf(880.0 to 0.14, 0.0 to 0.06, 880.0 to 0.14, 0.0 to 0.06, 1174.66 to 0.32),
            gain = 0.52
        )
    }

    fun playPurchase(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(muted, sfxEnabled, listOf(783.99 to 0.07, 1046.5 to 0.16), gain = 0.36)
    }

    fun playAlert(muted: Boolean, sfxEnabled: Boolean) {
        playNotes(muted, sfxEnabled, listOf(659.25 to 0.12, 987.77 to 0.20), gain = 0.42)
    }

    fun vibrate(context: Context, enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (strong) {
                    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 140, 80, 220), -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (strong) 250L else 70L)
            }
        }
    }
}
