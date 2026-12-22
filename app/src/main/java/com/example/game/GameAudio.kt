package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural arcade sound synthesizer using AudioTrack PCM buffers.
 * Zero external audio assets required.
 */
class GameAudio {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    private val lightHitPcm by lazy { synthesizeImpact(baseFreq = 260.0, noiseMix = 0.45, durationMs = 75, punchDrop = 140.0) }
    private val heavyHitPcm by lazy { synthesizeImpact(baseFreq = 150.0, noiseMix = 0.60, durationMs = 155, punchDrop = 105.0) }
    private val blockPcm by lazy { synthesizeClang(durationMs = 95) }
    private val whooshPcm by lazy { synthesizeWhoosh(durationMs = 85) }
    private val superActivatePcm by lazy { synthesizeSuperBoom(durationMs = 460) }
    private val superHitPcm by lazy { synthesizeImpact(baseFreq = 115.0, noiseMix = 0.72, durationMs = 210, punchDrop = 85.0) }
    private val koGongPcm by lazy { synthesizeGong(durationMs = 680) }
    private val bellPcm by lazy { synthesizeBell(durationMs = 260) }
    private val uiTapPcm by lazy { synthesizeTone(freq = 540.0, endFreq = 720.0, durationMs = 55, gain = 0.28) }
    private val superReadyPcm by lazy { synthesizeChimePair(freq1 = 620.0, freq2 = 930.0) }

    fun playLightHit(comboCount: Int = 1) {
        if (!enabled) return
        val pitchScale = (1f + (comboCount - 1).coerceAtMost(8) * 0.045f)
        playPcm(lightHitPcm, rateScale = pitchScale, volume = 0.75f)
    }

    fun playHeavyHit(comboCount: Int = 1) {
        if (!enabled) return
        val pitchScale = (1f + (comboCount - 1).coerceAtMost(8) * 0.03f)
        playPcm(heavyHitPcm, rateScale = pitchScale, volume = 0.92f)
    }

    fun playBlock() {
        if (!enabled) return
        playPcm(blockPcm, volume = 0.7f)
    }

    fun playWhoosh() {
        if (!enabled) return
        playPcm(whooshPcm, volume = 0.4f)
    }

    fun playSuperActivate() {
        if (!enabled) return
        playPcm(superActivatePcm, volume = 1.0f)
    }

    fun playSuperHit() {
        if (!enabled) return
        playPcm(superHitPcm, volume = 0.98f)
    }

    fun playKo() {
        if (!enabled) return
        playPcm(koGongPcm, volume = 0.95f)
    }

    fun playBell() {
        if (!enabled) return
        playPcm(bellPcm, volume = 0.78f)
    }

    fun playSuperReady() {
        if (!enabled) return
        playPcm(superReadyPcm, volume = 0.7f)
    }

    fun playUiTap() {
        if (!enabled) return
        playPcm(uiTapPcm, volume = 0.55f)
    }

    private fun playPcm(data: ShortArray, rateScale: Float = 1f, volume: Float = 0.85f) {
        scope.launch {
            runCatching {
                val trackRate = (sampleRate * rateScale).toInt().coerceIn(8000, 44100)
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
                            .setSampleRate(trackRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.setVolume(volume)
                track.play()
                val sleepMs = ((data.size.toFloat() / trackRate) * 1000f).toLong() + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.release()
            }
        }
    }

    private fun synthesizeImpact(baseFreq: Double, noiseMix: Double, durationMs: Int, punchDrop: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-t * 6.5)
            val freq = (baseFreq - punchDrop * t).coerceAtLeast(42.0)
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase)
            val noise = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 9.0)
            val sample = (tone * (1.0 - noiseMix) + noise * noiseMix) * env * 0.85
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeClang(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-t * 10.0)
            val sec = i.toDouble() / sampleRate
            val s = (sin(2 * PI * 860 * sec) * 0.5 + sin(2 * PI * 1490 * sec) * 0.35 + sin(2 * PI * 2120 * sec) * 0.15) * env * 0.72
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeWhoosh(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var smooth = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = sin(PI * t) * 0.55
            val white = Random.nextDouble() * 2.0 - 1.0
            smooth = smooth * 0.7 + white * 0.3
            out[i] = ((smooth * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSuperBoom(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phaseLow = 0.0
        var phaseHigh = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = if (t < 0.08) t / 0.08 else exp(-(t - 0.08) * 3.8)
            val fLow = 72.0 + 180.0 * (1.0 - t) * (1.0 - t)
            val fHigh = 340.0 + 780.0 * t
            phaseLow += 2 * PI * fLow / sampleRate
            phaseHigh += 2 * PI * fHigh / sampleRate
            val grit = (Random.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t * 4.5)
            val sample = (sin(phaseLow) * 0.62 + sin(phaseHigh) * 0.28 + grit) * env * 0.9
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeGong(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate
            val env = exp(-t * 2.6)
            val s = (sin(2 * PI * 98 * sec) * 0.45 +
                sin(2 * PI * 147 * sec) * 0.30 +
                sin(2 * PI * 218 * sec) * 0.18 +
                sin(2 * PI * 365 * sec) * 0.10) * env * 0.92
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeBell(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate
            val env = exp(-t * 4.8)
            val s = (sin(2 * PI * 660 * sec) * 0.55 + sin(2 * PI * 1320 * sec) * 0.30 + sin(2 * PI * 1980 * sec) * 0.15) * env * 0.72
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeTone(freq: Double, endFreq: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = (1.0 - t) * (1.0 - t)
            val f = freq + (endFreq - freq) * t
            phase += 2 * PI * f / sampleRate
            out[i] = ((sin(phase) * env * gain).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeChimePair(freq1: Double, freq2: Double): ShortArray {
        val part = (sampleRate * 110) / 1000
        val out = ShortArray(part * 2)
        for (i in 0 until part) {
            val t = i.toDouble() / part
            val sec = i.toDouble() / sampleRate
            val env = exp(-t * 4.5)
            out[i] = (sin(2 * PI * freq1 * sec) * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
            out[part + i] = (sin(2 * PI * freq2 * sec) * env * 0.50 * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
