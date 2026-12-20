package com.example.service

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

/**
 * The Kavach shield picture for the permanent notification (192 x 192, transparent background).
 *
 * The picture is stored here as TEXT (Base64), so no picture file has to be uploaded to the project
 * and nothing can go wrong with a file name. It is decoded once, the first time it is needed.
 */
object ShieldIconData {

    private val PARTS = arrayOf(
        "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",
        "KV4AAAAASUVORK5CYII="
    )

    @Volatile private var cached: Bitmap? = null

    /** The shield as a Bitmap, or null if anything goes wrong (the notification then has no big icon). */
    fun bitmap(): Bitmap? {
        cached?.let { return it }
        return try {
            val bytes = Base64.decode(PARTS.joinToString(""), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size).also { cached = it }
        } catch (_: Throwable) {
            null
        }
    }
}
