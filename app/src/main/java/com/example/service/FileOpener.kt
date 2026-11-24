package com.example.service

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

/**
 * Opens a received / sent file with the phone's own apps:
 *   .apk            -> the system package installer ("Install")
 *   video           -> the phone's video player
 *   pdf, doc, xls.. -> any app that can show that document
 */
object FileOpener {
    enum class Result { OPENED, NO_APP, NEED_INSTALL_PERMISSION, FAILED }

    const val APK_MIME = "application/vnd.android.package-archive"

    fun isApk(name: String, mime: String?): Boolean =
        name.endsWith(".apk", ignoreCase = true) || mime == APK_MIME

    fun open(ctx: Context, source: String, name: String, mime: String?): Result {
        return try {
            val uri = shareableUri(ctx, source)
            val type = resolveMime(name, mime)

            // Installing an app needs the one-time switch "Allow from this source" in Android settings.
            if (type == APK_MIME && Build.VERSION.SDK_INT >= 26 &&
                !ctx.packageManager.canRequestPackageInstalls()
            ) {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return Result.NEED_INSTALL_PERMISSION
            }

            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, type)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            Result.OPENED
        } catch (_: ActivityNotFoundException) {
            Result.NO_APP
        } catch (_: Exception) {
            Result.FAILED
        }
    }

    /** file:// cannot be handed to another app: wrap it with the FileProvider. */
    private fun shareableUri(ctx: Context, source: String): Uri {
        val uri = Uri.parse(source)
        if (uri.scheme == "file") {
            val path = uri.path ?: throw IllegalArgumentException("no path")
            return FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", File(path))
        }
        return uri
    }

    private fun resolveMime(name: String, mime: String?): String {
        if (name.endsWith(".apk", ignoreCase = true)) return APK_MIME
        if (!mime.isNullOrBlank() && mime != "application/octet-stream") return mime
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }
}
