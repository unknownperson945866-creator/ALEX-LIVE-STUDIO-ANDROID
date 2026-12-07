package com.alexlive.studio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.util.UUID

internal data class ManagedSceneMedia(val uri: String, val type: String, val durationMs: Long = 15000L)

internal object SceneMediaStoreV3 {
    fun import(context: Context, source: Uri): ManagedSceneMedia {
        val resolver = context.contentResolver
        val displayName = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val mime = resolver.getType(source).orEmpty().lowercase()
        val extensionFromName = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val extension = extensionFromName.takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }
            ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
            ?: error("Cannot determine the selected file format")
        val mediaType = when {
            mime.startsWith("video/") || extension in setOf("mp4","m4v","mkv","webm","mov","3gp") -> "Video"
            mime.startsWith("audio/") || extension in setOf("mp3","m4a","aac","wav","ogg","flac","opus") -> "Audio"
            mime == "image/gif" || extension == "gif" -> "GIF"
            mime.startsWith("image/") || extension in setOf("png","jpg","jpeg","webp","bmp","heic","heif") -> "Image"
            else -> error("Unsupported media type: ${mime.ifBlank { extension }}")
        }
        val folder = File(context.filesDir, "scene_media")
        if (!folder.exists() && !folder.mkdirs()) error("Cannot create app media folder")
        val destination = File(folder, "${UUID.randomUUID()}.$extension")
        try {
            val input = resolver.openInputStream(source) ?: error("Android could not open the selected file")
            input.use { stream -> destination.outputStream().use { output -> stream.copyTo(output) } }
            check(destination.isFile && destination.length() > 0L) { "Selected file was empty" }
            val duration = if (mediaType == "Video" || mediaType == "Audio") {
                runCatching {
                    MediaMetadataRetriever().use { retriever ->
                        retriever.setDataSource(destination.absolutePath)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    }
                }.getOrNull()?.coerceAtLeast(100L) ?: 15000L
            } else 15000L
            return ManagedSceneMedia(Uri.fromFile(destination).toString(), mediaType, duration)
        } catch (error: Exception) {
            destination.delete()
            throw IllegalStateException(error.message ?: "Media import failed", error)
        }
    }

    fun exists(context: Context, storedUri: String?): Boolean {
        if (storedUri.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(storedUri) }.getOrNull() ?: return false
        return when (uri.scheme) {
            "file" -> uri.path?.let { File(it).isFile && File(it).length() > 0L } == true
            "content" -> runCatching { context.contentResolver.openInputStream(uri)?.use { true } ?: false }.getOrDefault(false)
            else -> false
        }
    }

    fun cleanupUnreferenced(context: Context, referencedUris: Set<String>) {
        val folder = File(context.filesDir, "scene_media")
        if (!folder.isDirectory) return
        val referencedPaths = referencedUris.mapNotNull { raw ->
            runCatching { Uri.parse(raw) }.getOrNull()?.takeIf { it.scheme == "file" }?.path
        }.toSet()
        folder.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in referencedPaths) file.delete()
        }
    }
}
