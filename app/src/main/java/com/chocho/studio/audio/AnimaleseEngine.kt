package com.chocho.studio.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.chocho.studio.model.AnimConfig
import com.chocho.studio.model.BubbleItem
import com.chocho.studio.model.PartTiming
import com.chocho.studio.model.SoundConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

data class AudioUnit(
    val offset: Int,
    val length: Int,
    val f0: Float
)

data class CharToken(
    val ch: Char,
    val sound: Boolean
)

object TimingEngine {
    const val SYL_SLOT = 0.115f
    const val BOB_PERIOD = 2.4f

    private val PUNCT_REGEX = Regex("[，。！？、；：,.!?;:…—\\s“”\"'（）()【】\\[\\]]")
    private val SENT_END = Regex("[。！？!?；;…]+")
    private val SENT_END_COMMA = Regex("[。！？!?；;…，,、]+")

    fun tokenize(text: String): List<CharToken> =
        text.map { ch -> CharToken(ch, !PUNCT_REGEX.matches(ch.toString())) }

    fun splitSentences(text: String, includeComma: Boolean): List<String> {
        val src = text.replace("\r", "")
        if (src.isBlank()) return emptyList()
        val pattern = if (includeComma) SENT_END_COMMA else SENT_END
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var i = 0
        while (i < src.length) {
            val ch = src[i]
            if (ch == '\n') {
                val trimmed = cur.toString().trim()
                if (trimmed.isNotEmpty()) out.add(trimmed)
                cur.clear()
                i++
                continue
            }
            cur.append(ch)
            if (pattern.matches(ch.toString())) {
                while (i + 1 < src.length && src[i + 1] != '\n' && pattern.matches(src[i + 1].toString())) {
                    cur.append(src[++i])
                }
                val trimmed = cur.toString().trim()
                if (trimmed.isNotEmpty()) out.add(trimmed)
                cur.clear()
            }
            i++
        }
        val rem = cur.toString().trim()
        if (rem.isNotEmpty()) out.add(rem)
        return out
    }

    fun bubbleParts(b: BubbleItem): List<String> {
        if (!b.splitSentences) return listOf(b.text)
        val parts = splitSentences(b.text, b.splitComma)
        return if (parts.isNotEmpty()) parts else listOf(b.text)
    }

    fun partSchedule(b: BubbleItem, sound: SoundConfig, anim: AnimConfig): List<PartTiming> {
        val charDur = SYL_SLOT / sound.rate.coerceIn(0.5f, 2.5f)
        val gap = max(0.08f, anim.gapSec)
        val out = mutableListOf<PartTiming>()
        var start = 0f
        for (text in bubbleParts(b)) {
            val n = max(1, tokenize(text).size)
            val textStart = start + 0.22f
            val end = textStart + n * charDur
            out.add(PartTiming(text, start, textStart, end, charDur))
            start = end + gap
        }
        return out
    }

    fun bubbleSpan(b: BubbleItem, sound: SoundConfig, anim: AnimConfig): Float {
        val sched = partSchedule(b, sound, anim)
        return if (sched.isNotEmpty()) sched.last().end else 0f
    }

    fun bubbleStart(bubbles: List<BubbleItem>, index: Int, sound: SoundConfig, anim: AnimConfig): Float {
        val gap = max(0.08f, anim.gapSec)
        var start = 0f
        for (k in 0 until min(index, bubbles.size)) {
            start += bubbleSpan(bubbles[k], sound, anim) + gap
        }
        return start
    }

    fun totalDuration(bubbles: List<BubbleItem>, sound: SoundConfig, anim: AnimConfig): Float {
        var end = 0.7f
        bubbles.forEachIndexed { idx, b ->
            val st = bubbleStart(bubbles, idx, sound, anim)
            end = max(end, st + bubbleSpan(b, sound, anim))
        }
        return end + anim.tailSec
    }
}

class AnimaleseEngine(private val context: Context) {

    @Volatile
    private var loaded = false
    private var bankSr: Int = 11025
    private var bankPcm: FloatArray = FloatArray(0)
    private var units: List<AudioUnit> = emptyList()
    private var sylMap: HashMap<Char, Int> = HashMap()

    @Volatile
    private var activeTrack: AudioTrack? = null

    private val steps = intArrayOf(0, 0, 1, 1, 2, 2, 2, 3, -1, -2, -2, -3)
    private val vowels = arrayOf(
        800f to 1280f,
        430f to 2050f,
        360f to 820f,
        620f to 1720f
    )

    suspend fun ensureLoaded() {
        if (loaded) return
        withContext(Dispatchers.IO) {
            if (loaded) return@withContext
            val assets = context.assets
            val metaText = assets.open("audio_bank/meta.json").bufferedReader().use { it.readText() }
            val meta = JSONObject(metaText)
            bankSr = meta.optInt("sr", 11025)
            val unitsArr = meta.getJSONArray("units")
            val parsedUnits = ArrayList<AudioUnit>(unitsArr.length())
            for (i in 0 until unitsArr.length()) {
                val u = unitsArr.getJSONObject(i)
                parsedUnits.add(
                    AudioUnit(
                        offset = u.getInt("o"),
                        length = u.getInt("l"),
                        f0 = u.optDouble("f0", 200.0).toFloat()
                    )
                )
            }
            units = parsedUnits

            val ulawBytes = assets.open("audio_bank/bank.ulaw").use { it.readBytes() }
            val pcm = FloatArray(ulawBytes.size)
            for (i in ulawBytes.indices) {
                pcm[i] = ulawToFloat(ulawBytes[i].toInt() and 0xFF)
            }
            bankPcm = pcm

            val pyChars = assets.open("audio_bank/py_chars.txt").bufferedReader().use { it.readText() }
            val pyIdxBytes = assets.open("audio_bank/py_idx.bin").use { it.readBytes() }
            val bb = ByteBuffer.wrap(pyIdxBytes).order(ByteOrder.LITTLE_ENDIAN)
            val map = HashMap<Char, Int>(pyChars.length * 2)
            val count = min(pyChars.length, pyIdxBytes.size / 2)
            for (i in 0 until count) {
                val ch = pyChars[i]
                val idx = bb.short.toInt() and 0xFFFF
                if (!map.containsKey(ch)) {
                    map[ch] = idx
                }
            }
            sylMap = map
            loaded = true
        }
    }

    private fun ulawToFloat(uIn: Int): Float {
        val u = (uIn.inv()) and 0xFF
        val sign = u and 0x80
        val exp = (u ushr 4) and 7
        val mant = u and 0x0F
        val s = (((mant shl 3) + 0x84) shl exp) - 0x84
        return (if (sign != 0) -s else s) / 32768f
    }

    private fun hashStr(s: String): Long {
        var h = 2166136261L
        for (ch in s) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }

    private fun nextMulberry(state: LongArray): Float {
        state[0] = (state[0] + 0x6D2B79F5L) and 0xFFFFFFFFL
        var t = state[0]
        t = ((t xor (t ushr 15)) * (1L or t)) and 0xFFFFFFFFL
        t = (t + (((t xor (t ushr 7)) * (61L or t)) and 0xFFFFFFFFL)) xor t
        t = t and 0xFFFFFFFFL
        val out = (t xor (t ushr 14)) and 0xFFFFFFFFL
        return out.toFloat() / 4294967296f
    }

    private fun buildMelody(tokens: List<CharToken>, text: String): List<Float?> {
        val seed = hashStr(tokens.map { it.ch }.joinToString("")).let { if (it == 0L) 7L else it }
        val rng = longArrayOf(seed)
        val soundCount = tokens.count { it.sound }
        val out = MutableList<Float?>(tokens.size) { null }
        var k = 0
        var idx = 0
        for (i in tokens.indices) {
            if (!tokens[i].sound) continue
            val fromEnd = soundCount - 1 - k
            val step = if (fromEnd <= 1) -2 else steps[(nextMulberry(rng) * steps.size).toInt().coerceIn(0, steps.lastIndex)]
            idx = (idx + step).coerceIn(-4, 3)
            var semi = idx - 0.12f * k
            semi += (nextMulberry(rng) * 2f - 1f) * 0.3f
            out[i] = semi.coerceIn(-5f, 3.5f)
            k++
        }
        if (soundCount > 0 && Regex("[?？]\\s*$").containsMatchIn(text)) {
            val last = out.indexOfLast { it != null }
            if (last >= 0) {
                out[last] = ((out[last] ?: 0f) + 4.5f).coerceIn(-5f, 5.5f)
            }
        }
        return out
    }

    /**
     * Synthesize full 44.1 kHz mono PCM (float -1..1) for a list of bubbles.
     */
    suspend fun renderPcm(
        bubbles: List<BubbleItem>,
        sound: SoundConfig,
        anim: AnimConfig,
        sampleRate: Int = 44100
    ): FloatArray = withContext(Dispatchers.Default) {
        ensureLoaded()
        val totalSec = TimingEngine.totalDuration(bubbles, sound, anim)
        val totalSamples = max(1, ceil(totalSec * sampleRate).toInt())
        val mix = FloatArray(totalSamples)
        if (!sound.enabled || bubbles.isEmpty()) return@withContext mix

        bubbles.forEachIndexed { idx, b ->
            val bStart = TimingEngine.bubbleStart(bubbles, idx, sound, anim)
            val sched = TimingEngine.partSchedule(b, sound, anim)
            for (part in sched) {
                val toks = TimingEngine.tokenize(part.text)
                if (toks.isEmpty()) continue
                val semis = buildMelody(toks, part.text)
                for (j in toks.indices) {
                    if (!toks[j].sound) continue
                    val semi = semis[j] ?: continue
                    val hz = sound.hz * 2.0.pow(semi / 12.0).toFloat()
                    val t0 = bStart + part.textStart + j * part.charDur
                    val sylIdx = sylMap[toks[j].ch] ?: -1
                    val unit = if (sylIdx in units.indices) units[sylIdx] else null
                    if (unit != null && bankPcm.isNotEmpty()) {
                        mixUnit(mix, sampleRate, t0, part.charDur * 0.78f, hz, unit)
                    } else {
                        mixFallbackSynth(mix, sampleRate, t0, part.charDur * 0.70f, hz, toks[j].ch, sound.bright)
                    }
                }
            }
        }

        // Optional playful echo
        if (sound.echo) {
            val delaySamples = (sampleRate * 0.085f).toInt()
            for (i in delaySamples until mix.size) {
                mix[i] += mix[i - delaySamples] * 0.34f
            }
        }

        // Soft limiter & master volume
        val vol = sound.volume.coerceIn(0f, 1.2f)
        for (i in mix.indices) {
            mix[i] = tanh(mix[i] * vol * 1.18f).toFloat() * 0.92f
        }
        mix
    }

    private fun mixUnit(
        out: FloatArray,
        outSr: Int,
        t0: Float,
        dur: Float,
        hz: Float,
        u: AudioUnit
    ) {
        val rate = (hz / max(40f, u.f0)).coerceIn(0.45f, 4.5f)
        val step = rate * (bankSr.toFloat() / outSr.toFloat())
        val startSample = (t0 * outSr).toInt()
        val maxDurSamples = (dur * outSr).toInt()
        val availSamples = ((u.length - 1) / step).toInt()
        val len = min(maxDurSamples, availSamples).coerceAtLeast(1)
        val atk = max(1, (0.003f * outSr).toInt())
        val rel = max(1, (min(0.016f, dur * 0.35f) * outSr).toInt())

        var pos = u.offset.toFloat()
        val maxIdx = min(bankPcm.lastIndex - 1, u.offset + u.length - 2)
        for (i in 0 until len) {
            val dst = startSample + i
            if (dst < 0) {
                pos += step
                continue
            }
            if (dst >= out.size) break
            val idx = pos.toInt()
            if (idx > maxIdx) break
            val frac = pos - idx
            val sample = bankPcm[idx] * (1f - frac) + bankPcm[idx + 1] * frac
            val env = when {
                i < atk -> i.toFloat() / atk
                i > len - rel -> (len - i).toFloat() / rel
                else -> 1f
            }
            out[dst] += sample * env
            pos += step
        }
    }

    private fun mixFallbackSynth(
        out: FloatArray,
        outSr: Int,
        t0: Float,
        dur: Float,
        hz: Float,
        ch: Char,
        bright: Float
    ) {
        val startSample = (t0 * outSr).toInt()
        val len = max(1, (dur * outSr).toInt())
        val (f1Base, f2Base) = vowels[abs(ch.code) % vowels.size]
        val f1 = f1Base * bright
        val f2 = min(5500f, f2Base * bright)
        val atk = max(1, (0.010f * outSr).toInt())
        val rel = max(1, (0.018f * outSr).toInt())

        var ph1 = 0.0
        var ph2 = 0.0
        for (i in 0 until len) {
            val dst = startSample + i
            if (dst < 0 || dst >= out.size) continue
            val tFrac = i.toFloat() / len
            val curHz = hz * (0.95f + 0.05f * min(1f, tFrac * 4f)) * (1f - 0.025f * tFrac)
            ph1 += 2.0 * PI * curHz / outSr
            ph2 += 2.0 * PI * (curHz * 2.004) / outSr
            val saw = ((ph1 / PI) % 2.0 - 1.0).toFloat()
            val form1 = sin(2.0 * PI * f1 * i / outSr).toFloat()
            val form2 = sin(2.0 * PI * f2 * i / outSr).toFloat()
            val carrier = (saw * 0.45f + sin(ph2).toFloat() * 0.35f) * (0.55f + 0.25f * form1 + 0.20f * form2)
            val env = when {
                i < atk -> i.toFloat() / atk
                i > len - rel -> (len - i).toFloat() / rel
                else -> 0.55f + 0.45f * exp(-tFrac * 3f)
            }
            out[dst] += carrier * env * 0.48f
        }
    }

    fun pcmToInt16(pcm: FloatArray): ShortArray {
        val out = ShortArray(pcm.size)
        for (i in pcm.indices) {
            val v = pcm[i].coerceIn(-1f, 1f)
            out[i] = (v * 32767f).toInt().toShort()
        }
        return out
    }

    fun encodeWav(pcm: FloatArray, sampleRate: Int = 44100): ByteArray {
        val shorts = pcmToInt16(pcm)
        val dataBytes = shorts.size * 2
        val baos = ByteArrayOutputStream(44 + dataBytes)
        val dos = DataOutputStream(baos)
        fun writeLEInt(v: Int) {
            dos.write(v and 0xFF)
            dos.write((v ushr 8) and 0xFF)
            dos.write((v ushr 16) and 0xFF)
            dos.write((v ushr 24) and 0xFF)
        }
        fun writeLEShort(v: Int) {
            dos.write(v and 0xFF)
            dos.write((v ushr 8) and 0xFF)
        }
        dos.writeBytes("RIFF")
        writeLEInt(36 + dataBytes)
        dos.writeBytes("WAVE")
        dos.writeBytes("fmt ")
        writeLEInt(16)
        writeLEShort(1) // PCM
        writeLEShort(1) // mono
        writeLEInt(sampleRate)
        writeLEInt(sampleRate * 2)
        writeLEShort(2)
        writeLEShort(16)
        dos.writeBytes("data")
        writeLEInt(dataBytes)
        val bb = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in shorts) bb.putShort(s)
        dos.write(bb.array())
        dos.flush()
        return baos.toByteArray()
    }

    fun stopPlayback() {
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.stop()
            } catch (_: Exception) {
            } finally {
                try { track.release() } catch (_: Exception) {}
            }
        }
    }

    suspend fun playPcm(pcm: FloatArray, sampleRate: Int = 44100) = withContext(Dispatchers.IO) {
        stopPlayback()
        if (pcm.isEmpty()) return@withContext
        val shorts = pcmToInt16(pcm)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufBytes = max(minBuf, shorts.size * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        activeTrack = track
        try {
            track.write(shorts, 0, shorts.size)
            track.play()
            val durationMs = ((shorts.size.toDouble() / sampleRate) * 1000.0).toLong()
            var elapsed = 0L
            while (isActive && activeTrack === track && elapsed < durationMs + 120L) {
                kotlinx.coroutines.delay(40L)
                elapsed += 40L
            }
        } finally {
            if (activeTrack === track) {
                stopPlayback()
            }
        }
    }
}
