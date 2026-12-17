package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

class SoundEngine(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    @Volatile private var hasAudioFocus: Boolean = false
    @Volatile private var isMusicPlayingRequested: Boolean = false
    @Volatile private var currentTempoBpm: Int = 128
    @Volatile private var currentRootMidi: Int = 60

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null

    private val sampleRate = 22050

    // Pre-synthesized PCM sound buffers
    private val sfxBuffers: Map<SfxType, ShortArray> by lazy {
        mapOf(
            SfxType.JUMP to synthSweep(320f, 680f, 0.12f, 0.35f, wave = WaveType.TRIANGLE),
            SfxType.SLIDE to synthSweep(420f, 190f, 0.13f, 0.28f, wave = WaveType.SAW),
            SfxType.COIN to synthTwoTone(987.77f, 1318.51f, 0.055f, 0.09f, 0.32f),
            SfxType.POWER_UP to synthArpeggio(listOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.055f, 0.34f),
            SfxType.SHIELD_BREAK to synthSweep(540f, 140f, 0.22f, 0.42f, wave = WaveType.SQUARE),
            SfxType.COLLISION to synthNoiseThud(0.24f, 0.45f),
            SfxType.BUTTON to synthSweep(660f, 880f, 0.05f, 0.22f, wave = WaveType.SINE),
            SfxType.LEVEL_COMPLETE to synthArpeggio(listOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f), 0.08f, 0.38f)
        )
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                stopMusicLoopInternal()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                if (isMusicPlayingRequested && musicEnabled) {
                    startMusicLoopInternal()
                }
            }
        }
    }

    enum class SfxType {
        JUMP, SLIDE, COIN, POWER_UP, SHIELD_BREAK, COLLISION, BUTTON, LEVEL_COMPLETE
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE, SAW }

    fun updateSettings(sound: Boolean, music: Boolean, vibration: Boolean) {
        sfxEnabled = sound
        musicEnabled = music
        vibrationEnabled = vibration
        if (!music) {
            stopMusicLoopInternal()
        } else if (isMusicPlayingRequested) {
            startMusic(currentTempoBpm, currentRootMidi)
        }
    }

    fun playSfx(type: SfxType) {
        if (!sfxEnabled) return
        val buffer = sfxBuffers[type] ?: return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                val durationMs = ((buffer.size.toFloat() / sampleRate) * 1000L).toLong() + 40L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore transient audio track allocation errors on constrained devices
            }
        }
    }

    fun startMusic(tempoBpm: Int = 128, rootMidi: Int = 60) {
        currentTempoBpm = tempoBpm
        currentRootMidi = rootMidi
        isMusicPlayingRequested = true
        if (!musicEnabled) return
        if (!requestAudioFocus()) return
        startMusicLoopInternal()
    }

    fun setBiomeMusic(tempoBpm: Int, rootMidi: Int) {
        currentTempoBpm = tempoBpm
        currentRootMidi = rootMidi
    }

    fun pauseMusic() {
        isMusicPlayingRequested = false
        stopMusicLoopInternal()
    }

    fun release() {
        pauseMusic()
        abandonAudioFocus()
    }

    fun vibrate(durationMs: Long = 35L) {
        if (!vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
        hasAudioFocus = false
    }

    private fun startMusicLoopInternal() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }
            musicTrack = track
            try {
                track.play()
                val bassPattern = intArrayOf(0, 0, 7, 7, 5, 5, 3, 7)
                val leadPattern = intArrayOf(12, 15, 19, 15, 17, 19, 22, 19, 12, 15, 19, 24, 22, 19, 15, 14)
                var step = 0
                while (isActive && musicEnabled && isMusicPlayingRequested && hasAudioFocus) {
                    val stepSec = (60f / currentTempoBpm.coerceIn(90, 170)) * 0.5f // eighth-note step
                    val samplesCount = (sampleRate * stepSec).toInt().coerceAtLeast(512)
                    val root = currentRootMidi
                    val bassFreq = midiToFreq(root - 12 + bassPattern[step % bassPattern.size])
                    val leadFreq = midiToFreq(root + leadPattern[step % leadPattern.size])
                    val chunk = ShortArray(samplesCount)
                    for (i in 0 until samplesCount) {
                        val t = i.toFloat() / sampleRate
                        val env = exp(-t * 8.5f)
                        val bassSample = triangleWave(2f * PI.toFloat() * bassFreq * t) * 0.14f
                        val leadSample = sin(2f * PI.toFloat() * leadFreq * t) * 0.10f * env
                        val pulse = if (step % 2 == 0) sin(2f * PI.toFloat() * 110f * t) * exp(-t * 28f) * 0.08f else 0f
                        val mixed = ((bassSample + leadSample + pulse) * 0.65f).coerceIn(-0.95f, 0.95f)
                        chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(chunk, 0, chunk.size)
                    step++
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
                if (musicTrack === track) musicTrack = null
            }
        }
    }

    private fun stopMusicLoopInternal() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Throwable) {
        }
        musicTrack = null
    }

    private fun midiToFreq(midi: Int): Float =
        (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()

    private fun triangleWave(phase: Float): Float {
        val norm = (phase / (2f * PI.toFloat())) % 1f
        val p = if (norm < 0f) norm + 1f else norm
        return if (p < 0.25f) p * 4f else if (p < 0.75f) 2f - p * 4f else p * 4f - 4f
    }

    private fun synthSweep(
        startHz: Float,
        endHz: Float,
        durationSec: Float,
        volume: Float,
        wave: WaveType
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0f
        for (i in 0 until count) {
            val frac = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * frac
            val env = (1f - frac)
            phase += 2f * PI.toFloat() * freq / sampleRate
            val raw = when (wave) {
                WaveType.SINE -> sin(phase)
                WaveType.TRIANGLE -> triangleWave(phase)
                WaveType.SQUARE -> if (sin(phase) >= 0f) 0.7f else -0.7f
                WaveType.SAW -> ((phase / (2f * PI.toFloat())) % 1f) * 2f - 1f
            }
            out[i] = ((raw * volume * env).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTwoTone(
        freq1: Float,
        freq2: Float,
        dur1: Float,
        dur2: Float,
        volume: Float
    ): ShortArray {
        val c1 = (sampleRate * dur1).toInt()
        val c2 = (sampleRate * dur2).toInt()
        val out = ShortArray(c1 + c2)
        for (i in 0 until c1 + c2) {
            val f = if (i < c1) freq1 else freq2
            val localFrac = if (i < c1) i.toFloat() / c1 else (i - c1).toFloat() / c2
            val env = (1f - localFrac * 0.7f)
            val s = sin(2f * PI.toFloat() * f * i / sampleRate) * volume * env
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(freqs: List<Float>, noteDur: Float, volume: Float): ShortArray {
        val perNote = (sampleRate * noteDur).toInt()
        val out = ShortArray(perNote * freqs.size)
        freqs.forEachIndexed { idx, freq ->
            for (i in 0 until perNote) {
                val env = 1f - (i.toFloat() / perNote) * 0.6f
                val s = sin(2f * PI.toFloat() * freq * i / sampleRate) * volume * env
                out[idx * perNote + i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun synthNoiseThud(durationSec: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var seed = 1337
        for (i in 0 until count) {
            val frac = i.toFloat() / count
            seed = (seed * 1103515245 + 12345)
            val noise = ((seed ushr 16) and 0x7FFF) / 16384f - 1f
            val lowSine = sin(2f * PI.toFloat() * (110f - 65f * frac) * i / sampleRate)
            val env = (1f - frac) * (1f - frac)
            val s = ((noise * 0.45f + lowSine * 0.55f) * volume * env).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
