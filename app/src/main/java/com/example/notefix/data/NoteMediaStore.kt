package com.example.notefix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedNoteMedia(
    val fileName: String,
    val aspectRatio: Float,
)

/**
 * Offline-first local media storage for Image blocks inside NoteFix notes.
 * Images are EXIF-rotated, downscaled to a crisp max dimension, compressed as JPEG
 * inside app-private filesDir/note_media/, and referenced by `notefix-media://<file>`.
 */
object NoteMediaStore {
    const val SCHEME = "notefix-media://"
    private const val MEDIA_DIR_NAME = "note_media"
    private const val MAX_LONG_EDGE_PX = 1600
    private const val JPEG_QUALITY = 88

    private val bitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val aspectCache: MutableMap<String, Float> = mutableMapOf()

    private fun mediaDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun fileNameFromUri(rawUri: String): String {
        val trimmed = rawUri.trim()
        val stripped = if (trimmed.startsWith(SCHEME)) {
            trimmed.removePrefix(SCHEME)
        } else {
            trimmed
        }
        // Reject path separators to keep reads strictly inside filesDir/note_media/
        return stripped.substringAfterLast('/').substringAfterLast('\\').trim()
    }

    fun toMediaUri(fileName: String): String = "$SCHEME${fileNameFromUri(fileName)}"

    fun resolveFile(context: Context, rawUri: String): File? {
        val safeName = fileNameFromUri(rawUri)
        if (safeName.isEmpty() || safeName.contains("..")) return null
        val dir = mediaDir(context)
        val file = File(dir, safeName)
        return if (file.exists() && file.isFile) file else null
    }

    fun peekCachedBitmap(rawUri: String): Bitmap? {
        val safeName = fileNameFromUri(rawUri)
        if (safeName.isEmpty()) return null
        return bitmapCache.get(safeName)?.takeIf { !it.isRecycled }
    }

    fun peekCachedAspectRatio(rawUri: String): Float? {
        val safeName = fileNameFromUri(rawUri)
        if (safeName.isEmpty()) return null
        synchronized(aspectCache) {
            return aspectCache[safeName]
        }
    }

    fun loadBitmap(context: Context, rawUri: String): Bitmap? {
        val safeName = fileNameFromUri(rawUri)
        if (safeName.isEmpty()) return null
        bitmapCache.get(safeName)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val file = resolveFile(context, safeName) ?: return null
        val decoded = runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull() ?: return null
        bitmapCache.put(safeName, decoded)
        if (decoded.height > 0) {
            synchronized(aspectCache) {
                aspectCache[safeName] = (decoded.width.toFloat() / decoded.height.toFloat()).coerceIn(0.25f, 4f)
            }
        }
        return decoded
    }

    fun loadAspectRatio(context: Context, rawUri: String): Float {
        val safeName = fileNameFromUri(rawUri)
        if (safeName.isEmpty()) return 1.5f
        synchronized(aspectCache) {
            aspectCache[safeName]?.let { return it }
        }
        val file = resolveFile(context, safeName) ?: return 1.5f
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(file.absolutePath, bounds) }
        val ratio = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            (bounds.outWidth.toFloat() / bounds.outHeight.toFloat()).coerceIn(0.25f, 4f)
        } else {
            1.5f
        }
        synchronized(aspectCache) {
            aspectCache[safeName] = ratio
        }
        return ratio
    }

    suspend fun importImage(context: Context, sourceUri: Uri): SavedNoteMedia? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        runCatching {
            val resolver = appContext.contentResolver

            // 1. Read bounds first to avoid OOM on large camera photos
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while ((longest / sampleSize) > MAX_LONG_EDGE_PX * 2) {
                sampleSize *= 2
            }

            // 2. Decode sampled bitmap
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            // 3. Apply EXIF orientation when available (API 24+)
            val orientation = runCatching {
                resolver.openInputStream(sourceUri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }

            val oriented = if (!matrix.isIdentity) {
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                    .also { if (it !== rawBitmap) rawBitmap.recycle() }
            } else {
                rawBitmap
            }

            // 4. Downscale smoothly to MAX_LONG_EDGE_PX
            val finalBitmap = if (max(oriented.width, oriented.height) > MAX_LONG_EDGE_PX) {
                val scale = MAX_LONG_EDGE_PX.toFloat() / max(oriented.width, oriented.height).toFloat()
                val targetW = max(1, (oriented.width * scale).roundToInt())
                val targetH = max(1, (oriented.height * scale).roundToInt())
                Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
                    .also { if (it !== oriented) oriented.recycle() }
            } else {
                oriented
            }

            // 5. Write compressed JPEG into private note_media directory
            val fileName = "img_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
            val destFile = File(mediaDir(appContext), fileName)
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.flush()
            }

            val aspectRatio = (finalBitmap.width.toFloat() / max(1, finalBitmap.height).toFloat()).coerceIn(0.25f, 4f)
            bitmapCache.put(fileName, finalBitmap)
            synchronized(aspectCache) {
                aspectCache[fileName] = aspectRatio
            }
            SavedNoteMedia(fileName = fileName, aspectRatio = aspectRatio)
        }.getOrNull()
    }
}
