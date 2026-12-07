package com.alexlive.studio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.util.UUID

internal data class ManagedSceneMedia(val uri: String, val type: String)

internal object SceneMediaStoreV3 {
    fun import(context: Context, source: Uri): ManagedSceneMedia {
        val resolver = context.contentResolver
        val displayName = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val mime = resolver.getType(source).orEmpty()
        val fromName = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val extension = fromName.takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }
            ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
            ?: "img"
        val folder = File(context.filesDir, "scene_media")
        if (!folder.exists() && !folder.mkdirs()) error("Cannot create app media folder")
        val destination = File(folder, "${UUID.randomUUID()}.$extension")
        try {
            val input = resolver.openInputStream(source) ?: error("Android could not open the selected image")
            input.use { stream -> destination.outputStream().use { output -> stream.copyTo(output) } }
            check(destination.isFile && destination.length() > 0L) { "Selected image was empty" }
            return ManagedSceneMedia(
                Uri.fromFile(destination).toString(),
                if (extension == "gif" || mime.equals("image/gif", true)) "GIF" else "Image"
            )
        } catch (error: Exception) {
            destination.delete()
            throw IllegalStateException(error.message ?: "Image import failed", error)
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
