package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class LocalVideoInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val mimeType: String,
    val recommendedAspect: String,
    val frames: List<Bitmap>
) {
    fun formattedDuration(): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%02d:%02d".format(min, sec)
    }

    fun formattedSize(): String {
        val mb = sizeBytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.1f MB".format(mb) else "${(sizeBytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

suspend fun inspectLocalVideo(context: Context, uri: Uri): Result<LocalVideoInfo> = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "video/mp4"

        val width = if (rotation == 90 || rotation == 270) rawHeight else rawWidth
        val height = if (rotation == 90 || rotation == 270) rawWidth else rawHeight
        val recommendedAspect = when {
            width > 0 && height > 0 && height > width * 1.15f -> "9:16"
            width > 0 && height > 0 && width > height * 1.15f -> "16:9"
            else -> "1:1"
        }

        var displayName = uri.lastPathSegment ?: "video.mp4"
        var sizeBytes = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
            }
        }

        val frames = mutableListOf<Bitmap>()
        if (durationMs > 0L) {
            val samplePoints = listOf(0.10, 0.35, 0.65, 0.88)
            for (frac in samplePoints) {
                val timeUs = (durationMs * frac * 1000.0).toLong()
                val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 180)
                } else {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                if (rawFrame != null) frames.add(rawFrame)
            }
        }

        Result.success(
            LocalVideoInfo(
                uri = uri,
                displayName = displayName,
                durationMs = durationMs,
                width = width,
                height = height,
                sizeBytes = sizeBytes,
                mimeType = mimeType,
                recommendedAspect = recommendedAspect,
                frames = frames
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

suspend fun loadDownscaledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    } catch (_: Exception) {
        null
    }
}

fun shareGeneratedBitmap(context: Context, bitmap: Bitmap, title: String, isJpeg: Boolean) {
    try {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val ext = if (isJpeg) "jpg" else "png"
        val fileName = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)}_${System.currentTimeMillis()}.$ext"
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            val fmt = if (isJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
            bitmap.compress(fmt, 92, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (isJpeg) "image/jpeg" else "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Ekspor $ext"))
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal membagikan gambar: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    title: String,
    isJpeg: Boolean
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val ext = if (isJpeg) "jpg" else "png"
        val mime = if (isJpeg) "image/jpeg" else "image/png"
        val cleanName = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)}_${System.currentTimeMillis()}.$ext"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FXY_AI_Studio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext Result.failure(IllegalStateException("Gagal membuat file di Galeri."))
        resolver.openOutputStream(uri)?.use { out ->
            val fmt = if (isJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
            if (!bitmap.compress(fmt, 92, out)) {
                throw IllegalStateException("Gagal mengompresi gambar.")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        Result.success(cleanName)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun shareAudioFile(context: Context, file: File, title: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Ekspor Audio WAV"))
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal mengekspor audio: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
