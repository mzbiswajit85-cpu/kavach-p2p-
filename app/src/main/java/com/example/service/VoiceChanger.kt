package com.example.service

import com.example.model.IndianLanguage
import org.webrtc.ExternalAudioProcessingFactory
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * The voices the call screen offers.
 * ratio  > 1 = higher voice, ratio < 1 = deeper voice (relative to the speaker's own voice).
 * tremorHz / tremorDepth = slight shaky voice (used for the "old" voices).
 */
enum class VoiceMode(
    val label: String,
    val ratio: Float,
    val tremorHz: Float = 0f,
    val tremorDepth: Float = 0f
) {
    NORMAL("Normal", 1.00f),
    DEEP("Deep voice", 0.75f),
    THIN("Thin voice", 1.35f),
    MAN_TO_WOMAN("Man to Woman", 1.60f),
    WOMAN_TO_MAN("Woman to Man", 0.65f),
    MALE("Male", 0.80f),
    FEMALE("Female", 1.50f),
    BOY("Boy", 1.60f),
    GIRL("Girl", 1.75f),
    MAN("Man", 0.68f),
    WOMAN("Woman", 1.38f),
    OLD_MAN("Old man", 0.85f, 5.5f, 0.035f),
    OLD_WOMAN("Old woman", 1.25f, 5.5f, 0.035f)
}

/**
 * Texts of the voice changer. English by default; Bengali when the app language is Bengali.
 * (Other languages show English.)
 */
object VoiceText {
    private val bn = mapOf(
        VoiceMode.NORMAL to "সাধারণ",
        VoiceMode.DEEP to "ভারী কণ্ঠ",
        VoiceMode.THIN to "চিকন কণ্ঠ",
        VoiceMode.MAN_TO_WOMAN to "পুরুষ থেকে নারী",
        VoiceMode.WOMAN_TO_MAN to "নারী থেকে পুরুষ",
        VoiceMode.MALE to "পুরুষ",
        VoiceMode.FEMALE to "নারী",
        VoiceMode.BOY to "ছেলে",
        VoiceMode.GIRL to "মেয়ে",
        VoiceMode.MAN to "পুরুষ (বয়স্ক)",
        VoiceMode.WOMAN to "মহিলা",
        VoiceMode.OLD_MAN to "বৃদ্ধ পুরুষ",
        VoiceMode.OLD_WOMAN to "বৃদ্ধা মহিলা"
    )

    fun label(mode: VoiceMode, lang: IndianLanguage): String =
        if (lang == IndianLanguage.BENGALI) bn[mode] ?: mode.label else mode.label

    fun myVoiceTitle(lang: IndianLanguage) =
        if (lang == IndianLanguage.BENGALI) "আমার কণ্ঠ (ওরা যা শোনে)" else "My voice (what they hear)"

    fun theirVoiceTitle(lang: IndianLanguage) =
        if (lang == IndianLanguage.BENGALI) "ওদের কণ্ঠ (আমি যা শুনি)" else "Their voice (what I hear)"

    fun button(lang: IndianLanguage) =
        if (lang == IndianLanguage.BENGALI) "কণ্ঠ" else "Voice"

    fun description(lang: IndianLanguage) =
        if (lang == IndianLanguage.BENGALI) "ভয়েস চেঞ্জার" else "Voice changer"
}

/**
 * Real-time pitch shifter (no external library, no audio files).
 * Classic "two moving read-heads on a delay line, cross-faded with a Hann window":
 * every input sample gives exactly one output sample, so the length never changes.
 * Delay added: about 40 ms.
 */
class PitchShifter(sampleRate: Int) {
    private val grain = (sampleRate * 0.04f).toInt().coerceAtLeast(256)
    private val size: Int = run {
        var s = 1
        while (s < grain * 2 + 8) s = s shl 1
        s
    }
    private val mask = size - 1
    private val buf = FloatArray(size)
    private var w = 0
    private var phase = 0f

    fun process(x: Float, r: Float): Float {
        buf[w and mask] = x
        val p1 = phase
        var p2 = phase + 0.5f
        if (p2 >= 1f) p2 -= 1f
        val y = tap(p1) * window(p1) + tap(p2) * window(p2)
        phase += (1f - r) / grain
        if (phase >= 1f) phase -= 1f else if (phase < 0f) phase += 1f
        w++
        return y
    }

    private fun tap(p: Float): Float {
        val pos = w - p * grain
        val i0 = floor(pos).toInt()
        val frac = pos - i0
        val a = buf[i0 and mask]
        val b = buf[(i0 + 1) and mask]
        return a + (b - a) * frac
    }

    private fun window(p: Float): Float = 0.5f - 0.5f * cos(2.0 * PI * p).toFloat()
}

/**
 * Plugs into WebRTC's audio chain. One instance is used for OUR microphone (what we send),
 * another for the voice that arrives from the other phone (what we hear).
 * WebRTC hands us short 10 ms pieces of sound; we change them in place.
 * WebRTC may hand the sound split into frequency bands (numBands > 1). The voice lives in the
 * lowest band, so in that case we change band 0 only.
 */
class VoiceProcessor : ExternalAudioProcessingFactory.AudioProcessing {
    @Volatile var mode: VoiceMode = VoiceMode.NORMAL

    private var rate = 48000
    private var channels = 1
    private var bandRate = 0
    private var shifters: Array<PitchShifter> = emptyArray()
    private var ratios = FloatArray(960)
    private var tremorPhase = 0f

    override fun initialize(sampleRateHz: Int, numChannels: Int) {
        rate = sampleRateHz.coerceAtLeast(8000)
        channels = numChannels.coerceIn(1, 2)
        bandRate = 0
    }

    override fun reset(newRate: Int) {
        rate = newRate.coerceAtLeast(8000)
        bandRate = 0
    }

    private fun ensureShifters(effectiveRate: Int) {
        if (bandRate != effectiveRate || shifters.size != channels) {
            bandRate = effectiveRate
            shifters = Array(channels) { PitchShifter(effectiveRate) }
        }
    }

    /** One pitch ratio per sample (a little wobble for the old voices). */
    private fun fillRatios(n: Int, m: VoiceMode, effectiveRate: Int) {
        if (ratios.size < n) ratios = FloatArray(n)
        val step = (2.0 * PI * m.tremorHz / effectiveRate).toFloat()
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until n) {
            ratios[i] = if (m.tremorDepth > 0f) m.ratio * (1f + m.tremorDepth * sin(tremorPhase)) else m.ratio
            tremorPhase += step
            if (tremorPhase > twoPi) tremorPhase -= twoPi
        }
    }

    override fun process(numBands: Int, numFrames: Int, buffer: ByteBuffer) {
        val m = mode
        if (m == VoiceMode.NORMAL || numBands <= 0 || numFrames <= 0) return
        try {
            val bytesPerSample = buffer.capacity() / (numBands * numFrames * channels)
            if (bytesPerSample != 2 && bytesPerSample != 4) return   // unknown format: leave untouched
            val effRate = rate / numBands
            ensureShifters(effRate)
            fillRatios(numFrames, m, effRate)
            val bb = buffer.order(ByteOrder.nativeOrder())
            if (bytesPerSample == 4) {
                // float samples: one block per channel, band 0 is the first part of each block
                for (ch in 0 until channels) {
                    val base = ch * numBands * numFrames * 4
                    for (i in 0 until numFrames) {
                        val idx = base + i * 4
                        bb.putFloat(idx, shifters[ch].process(bb.getFloat(idx), ratios[i]))
                    }
                }
            } else if (numBands == 1) {
                // 16-bit samples, channels interleaved
                for (i in 0 until numFrames) {
                    for (ch in 0 until channels) {
                        val idx = (i * channels + ch) * 2
                        val y = shifters[ch].process(bb.getShort(idx).toFloat(), ratios[i])
                        bb.putShort(idx, y.coerceIn(-32768f, 32767f).toInt().toShort())
                    }
                }
            } else {
                // 16-bit samples split in bands: band 0 of each channel block
                for (ch in 0 until channels) {
                    val base = ch * numBands * numFrames * 2
                    for (i in 0 until numFrames) {
                        val idx = base + i * 2
                        val y = shifters[ch].process(bb.getShort(idx).toFloat(), ratios[i])
                        bb.putShort(idx, y.coerceIn(-32768f, 32767f).toInt().toShort())
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }
}
