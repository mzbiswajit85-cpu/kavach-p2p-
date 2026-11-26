package com.example.service

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Records a voice message (AAC in an .m4a file) into the app's cache folder. */
class VoiceRecorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var startMs = 0L

    @Suppress("DEPRECATION")
    fun start(): Boolean {
        cancel()
        return try {
            val f = File(ctx.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r
            file = f
            startMs = System.currentTimeMillis()
            true
        } catch (_: Throwable) {
            cancel()
            false
        }
    }

    /** Stops and returns the finished file, or null if it was too short / failed. */
    fun stop(): File? {
        val r = rec ?: return null
        rec = null
        val f = file
        file = null
        return try {
            r.stop()
            r.release()
            if (System.currentTimeMillis() - startMs < 600 || f == null || f.length() <= 0) {
                f?.delete(); null
            } else f
        } catch (_: Throwable) {
            try { r.release() } catch (_: Throwable) {}
            f?.delete()
            null
        }
    }

    fun cancel() {
        rec?.let {
            try { it.stop() } catch (_: Throwable) {}
            try { it.release() } catch (_: Throwable) {}
        }
        rec = null
        file?.delete()
        file = null
    }
}
