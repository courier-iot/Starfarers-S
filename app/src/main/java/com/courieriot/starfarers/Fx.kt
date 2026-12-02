package com.courieriot.starfarers

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class Fx { SCAN, CRIT, BUY, LEVEL, LOOT, RARE, BOSS, FAIL, NOVA }

/** Synthesized sound effects: no audio files ship with the app. */
class SoundFx(ctx: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = HashMap<Fx, Int>()

    init {
        try {
            val dir = File(ctx.cacheDir, "sfx").apply { mkdirs() }
            for (fx in Fx.values()) {
                val f = File(dir, "${fx.name.lowercase()}_v1.wav")
                if (!f.exists()) writeWav(f, synth(fx))
                ids[fx] = pool.load(f.path, 1)
            }
        } catch (e: Exception) {
        }
    }

    fun play(fx: Fx, volume: Float = 0.5f) {
        val id = ids[fx] ?: return
        pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun release() = pool.release()

    private class Tone(val f0: Double, val f1: Double, val ms: Int, val square: Boolean = false, val vol: Double = 0.5)

    private fun recipe(fx: Fx): List<Tone> = when (fx) {
        Fx.SCAN -> listOf(Tone(1400.0, 1900.0, 35, vol = 0.35))
        Fx.CRIT -> listOf(Tone(1200.0, 1600.0, 45), Tone(2000.0, 2700.0, 90))
        Fx.BUY -> listOf(Tone(660.0, 660.0, 45, true, 0.18), Tone(990.0, 990.0, 70, true, 0.18))
        Fx.LEVEL -> listOf(Tone(523.0, 523.0, 60), Tone(659.0, 659.0, 60), Tone(784.0, 784.0, 120))
        Fx.LOOT -> listOf(Tone(1568.0, 1568.0, 45, vol = 0.35), Tone(2093.0, 2093.0, 90, vol = 0.35))
        Fx.RARE -> listOf(Tone(784.0, 784.0, 70), Tone(1047.0, 1047.0, 70), Tone(1319.0, 1319.0, 70), Tone(1568.0, 1568.0, 180))
        Fx.BOSS -> listOf(Tone(140.0, 50.0, 500, true, 0.3))
        Fx.FAIL -> listOf(Tone(320.0, 140.0, 200, true, 0.22))
        Fx.NOVA -> listOf(Tone(60.0, 1800.0, 1100, false, 0.5))
    }

    private fun synth(fx: Fx): ShortArray {
        val sr = SAMPLE_RATE
        val tones = recipe(fx)
        val total = tones.sumOf { sr * it.ms / 1000 }
        val out = ShortArray(total)
        var pos = 0
        for (t in tones) {
            val n = sr * t.ms / 1000
            var phase = 0.0
            for (i in 0 until n) {
                val p = i.toDouble() / n
                val f = t.f0 + (t.f1 - t.f0) * p
                phase += 2.0 * PI * f / sr
                val raw = sin(phase)
                val wave = if (t.square) (if (raw >= 0) 1.0 else -1.0) else raw
                val attack = min(1.0, i / (sr * 0.004))
                val env = attack * (1.0 - p).pow(1.5)
                out[pos++] = (wave * env * t.vol * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataLen = samples.size * 2
        val bb = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + dataLen)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1.toShort()) // PCM
        bb.putShort(1.toShort()) // mono
        bb.putInt(SAMPLE_RATE)
        bb.putInt(SAMPLE_RATE * 2)
        bb.putShort(2.toShort())
        bb.putShort(16.toShort())
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataLen)
        for (s in samples) bb.putShort(s)
        file.writeBytes(bb.array())
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}

class Haptics(ctx: Context) {
    private val vib: Vibrator? = try {
        ctx.getSystemService(Vibrator::class.java)
    } catch (e: Exception) {
        null
    }

    fun buzz(ms: Long, amp: Int) {
        val v = vib ?: return
        try {
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(ms, amp.coerceIn(1, 255)))
        } catch (e: Exception) {
        }
    }

    fun play(fx: Fx) {
        when (fx) {
            Fx.SCAN -> buzz(8, 60)
            Fx.CRIT -> buzz(25, 200)
            Fx.BUY -> buzz(12, 110)
            Fx.LEVEL -> buzz(20, 150)
            Fx.LOOT -> {}
            Fx.RARE -> buzz(45, 255)
            Fx.BOSS -> buzz(70, 255)
            Fx.FAIL -> buzz(35, 160)
            Fx.NOVA -> buzz(160, 255)
        }
    }
}
