package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.File
import java.util.UUID

data class SavedMediaResult(
    val filePath: String,
    val displayName: String
)

object MediaStorageHelper {

    fun copyPickedImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "custom_images").apply { mkdirs() }
            val destFile = File(dir, "img_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun copyPickedAudioToInternalStorage(context: Context, uri: Uri): SavedMediaResult? {
        return try {
            val displayName = resolveDisplayName(context, uri) ?: "sound_effect"
            val ext = displayName.substringAfterLast('.', "").lowercase()
                .takeIf { it in setOf("mp3", "wav", "ogg", "m4a", "aac") } ?: "mp3"
            val dir = File(context.filesDir, "custom_audio").apply { mkdirs() }
            val destFile = File(dir, "aud_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            SavedMediaResult(filePath = destFile.absolutePath, displayName = displayName)
        } catch (_: Exception) {
            null
        }
    }

    fun fileToBase64DataUri(filePath: String?, fallbackMime: String): String? {
        if (filePath.isNullOrBlank()) return null
        return try {
            val file = File(filePath)
            if (!file.exists() || file.length() > 4 * 1024 * 1024) return null
            val bytes = file.readBytes()
            val mime = when (file.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "jpg", "jpeg" -> "image/jpeg"
                "wav" -> "audio/wav"
                "ogg" -> "audio/ogg"
                "m4a" -> "audio/mp4"
                "mp3" -> "audio/mpeg"
                else -> fallbackMime
            }
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:$mime;base64,$encoded"
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
