package com.example.service

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** Saves received / sent photos, videos and files into the phone's gallery or Downloads. */
object MediaSaver {
    private const val PREFS = "kavach_media_prefs"
    private const val KEY_AUTO = "auto_download"

    fun isAutoDownload(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO, false)

    fun setAutoDownload(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO, on).apply()
    }

    /** [source] is a file:// or content:// uri string. Returns true when saved. */
    fun save(ctx: Context, source: String, name: String, mime: String): Boolean {
        return try {
            val input = ctx.contentResolver.openInputStream(Uri.parse(source)) ?: return false
            input.use { ins ->
                if (Build.VERSION.SDK_INT >= 29) {
                    val collection: Uri
                    val folder: String
                    if (mime.startsWith("image")) {
                        collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        folder = Environment.DIRECTORY_PICTURES
                    } else if (mime.startsWith("audio")) {
                        collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        folder = Environment.DIRECTORY_MUSIC
                    } else if (mime.startsWith("video")) {
                        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        folder = Environment.DIRECTORY_MOVIES
                    } else {
                        collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                        folder = Environment.DIRECTORY_DOWNLOADS
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/Kavach")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val uri = ctx.contentResolver.insert(collection, values) ?: return false
                    val out = ctx.contentResolver.openOutputStream(uri) ?: return false
                    out.use { o -> ins.copyTo(o) }
                    val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    ctx.contentResolver.update(uri, done, null, null)
                } else {
                    // very old phones: app folder (Android/data/<app>/files/Kavach)
                    val dir = File(ctx.getExternalFilesDir(null), "Kavach").apply { mkdirs() }
                    File(dir, name).outputStream().use { o -> ins.copyTo(o) }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
