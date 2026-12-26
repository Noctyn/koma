package app.copymanga.feature.reader.decode

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tachiyomi.decoder.ImageDecoder
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * On-device image utilities for CopyManga V2 reader backed by native [ImageDecoder] (AVIF/JXL/WebP/JPG/PNG)
 * with [BitmapFactory] fallback:
 * - Wide/double-page detection, split, and auto-rotate (cached on disk)
 * - Fast page-edge background color extraction (for ReaderBackground.AUTO)
 * - Image metadata summary (resolution + file size) for long-press inspection
 * - Save page to gallery (MediaStore) & system share (FileProvider)
 */
object ImageProcessor {

    data class ProcessedPages(
        val files: List<File>,
        val isSplit: Boolean = false,
        val isRotated: Boolean = false,
        val isWideSource: Boolean = false,
    )

    fun readImageDimensions(file: File): Pair<Int, Int>? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            return opts.outWidth to opts.outHeight
        }
        // Fallback to native ImageDecoder for AVIF / JXL / HEIF
        return runCatching {
            file.inputStream().use { stream ->
                val decoder = ImageDecoder.newInstance(stream, false) ?: return@use null
                try {
                    if (decoder.width > 0 && decoder.height > 0) decoder.width to decoder.height else null
                } finally {
                    decoder.recycle()
                }
            }
        }.getOrNull()
    }

    private fun decodeBitmap(file: File, sampleSize: Int = 1): Bitmap? {
        // Try native ImageDecoder first (handles AVIF/JXL/WebP/JPG/PNG reliably)
        val native = runCatching {
            file.inputStream().use { stream ->
                val decoder = ImageDecoder.newInstance(stream, false) ?: return@use null
                try {
                    decoder.decode(sampleSize = sampleSize.coerceAtLeast(1))
                } finally {
                    decoder.recycle()
                }
            }
        }.getOrNull()
        if (native != null) return native

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize.coerceAtLeast(1)
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    fun formatPageInfo(file: File): String {
        val dims = readImageDimensions(file)
        val bytes = file.length()
        val sizeStr = when {
            bytes >= 1024L * 1024L -> String.format(Locale.ROOT, "%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
        val ext = detectExtension(file).uppercase(Locale.ROOT)
        return if (dims != null) {
            "${dims.first} × ${dims.second} · $ext · $sizeStr"
        } else {
            "$ext · $sizeStr"
        }
    }

    fun isWideImage(file: File): Boolean {
        val (w, h) = readImageDimensions(file) ?: return false
        return w > h * 1.15f
    }

    private val processLocks = ConcurrentHashMap<String, Mutex>()

    private fun writeJpegAtomically(bmp: Bitmap, targetFile: File, quality: Int = 92) {
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.${System.nanoTime()}.tmp")
        try {
            tmpFile.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        }
    }

    /**
     * Applies optional wide-image splitting or 90-degree rotation, caching transformed outputs
     * under `cacheDir/reader_processed/` so subsequent binds are instantaneous.
     */
    suspend fun processForDisplay(
        context: Context,
        sourceFile: File,
        splitWide: Boolean,
        splitInvert: Boolean,
        rotateWide: Boolean,
        rotateInvert: Boolean,
        isRtlOrder: Boolean,
    ): ProcessedPages = withContext(Dispatchers.IO) {
        val dims = readImageDimensions(sourceFile)
        val wide = dims != null && dims.first > dims.second * 1.15f
        if (!wide || (!splitWide && !rotateWide)) {
            return@withContext ProcessedPages(listOf(sourceFile), isWideSource = wide)
        }

        val outDir = File(context.cacheDir, "reader_processed").apply { mkdirs() }
        val baseKey = "${sourceFile.absolutePath.hashCode().toUInt()}_${sourceFile.length()}"

        if (splitWide) {
            val rightFirst = if (splitInvert) !isRtlOrder else isRtlOrder
            val firstFile = File(outDir, "${baseKey}_split_${if (rightFirst) "r1" else "l1"}.jpg")
            val secondFile = File(outDir, "${baseKey}_split_${if (rightFirst) "l2" else "r2"}.jpg")
            if (firstFile.exists() && firstFile.length() > 0L && secondFile.exists() && secondFile.length() > 0L) {
                return@withContext ProcessedPages(listOf(firstFile, secondFile), isSplit = true, isWideSource = true)
            }
            val lock = processLocks.computeIfAbsent("${baseKey}_split_$rightFirst") { Mutex() }
            return@withContext lock.withLock {
                if (firstFile.exists() && firstFile.length() > 0L && secondFile.exists() && secondFile.length() > 0L) {
                    return@withLock ProcessedPages(listOf(firstFile, secondFile), isSplit = true, isWideSource = true)
                }
                val bitmap = decodeBitmap(sourceFile)
                    ?: return@withLock ProcessedPages(listOf(sourceFile), isWideSource = true)
                try {
                    val halfW = bitmap.width / 2
                    val leftOut = if (rightFirst) secondFile else firstFile
                    val rightOut = if (rightFirst) firstFile else secondFile

                    val leftBmp = Bitmap.createBitmap(bitmap, 0, 0, halfW, bitmap.height)
                    try {
                        writeJpegAtomically(leftBmp, leftOut)
                    } finally {
                        leftBmp.recycle()
                    }
                    val rightBmp = Bitmap.createBitmap(bitmap, halfW, 0, bitmap.width - halfW, bitmap.height)
                    try {
                        writeJpegAtomically(rightBmp, rightOut)
                    } finally {
                        rightBmp.recycle()
                    }
                    ProcessedPages(listOf(firstFile, secondFile), isSplit = true, isWideSource = true)
                } finally {
                    bitmap.recycle()
                }
            }
        }

        if (rotateWide) {
            val angle = if (rotateInvert) -90f else 90f
            val rotFile = File(outDir, "${baseKey}_rot_${angle.toInt()}.jpg")
            if (rotFile.exists() && rotFile.length() > 0L) {
                return@withContext ProcessedPages(listOf(rotFile), isRotated = true, isWideSource = true)
            }
            val lock = processLocks.computeIfAbsent("${baseKey}_rot_${angle.toInt()}") { Mutex() }
            return@withContext lock.withLock {
                if (rotFile.exists() && rotFile.length() > 0L) {
                    return@withLock ProcessedPages(listOf(rotFile), isRotated = true, isWideSource = true)
                }
                val bitmap = decodeBitmap(sourceFile)
                    ?: return@withLock ProcessedPages(listOf(sourceFile), isWideSource = true)
                try {
                    val matrix = Matrix().apply { postRotate(angle) }
                    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    try {
                        writeJpegAtomically(rotated, rotFile)
                        ProcessedPages(listOf(rotFile), isRotated = true, isWideSource = true)
                    } finally {
                        if (rotated !== bitmap) rotated.recycle()
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }

        ProcessedPages(listOf(sourceFile), isWideSource = wide)
    }

    /**
     * Samples the 4 borders of a heavily downscaled thumbnail to pick a matching background color.
     */
    suspend fun extractEdgeBackgroundColor(file: File): Int = withContext(Dispatchers.Default) {
        runCatching {
            val dims = readImageDimensions(file) ?: return@runCatching Color.BLACK
            val sample = (maxOf(dims.first, dims.second) / 128).coerceAtLeast(1)
            val bmp = decodeBitmap(file, sampleSize = sample) ?: return@runCatching Color.BLACK
            try {
                val w = bmp.width
                val h = bmp.height
                if (w < 4 || h < 4) return@runCatching Color.BLACK

                var darkCount = 0
                var lightCount = 0
                var rSum = 0L
                var gSum = 0L
                var bSum = 0L
                var count = 0

                fun samplePixel(x: Int, y: Int) {
                    val p = bmp.getPixel(x, y)
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                    val lum = (0.299 * r + 0.587 * g + 0.114 * b)
                    if (lum < 72) darkCount++ else if (lum > 188) lightCount++
                }

                val stepX = (w / 16).coerceAtLeast(1)
                val stepY = (h / 16).coerceAtLeast(1)
                var x = 0
                while (x < w) {
                    samplePixel(x, 1)
                    samplePixel(x, h - 2)
                    x += stepX
                }
                var y = 0
                while (y < h) {
                    samplePixel(1, y)
                    samplePixel(w - 2, y)
                    y += stepY
                }
                if (count == 0) return@runCatching Color.BLACK
                when {
                    lightCount > count * 0.65 -> Color.WHITE
                    darkCount > count * 0.65 -> Color.BLACK
                    else -> {
                        val r = (rSum / count).toInt().coerceIn(0, 255)
                        val g = (gSum / count).toInt().coerceIn(0, 255)
                        val b = (bSum / count).toInt().coerceIn(0, 255)
                        val maxDiff = maxOf(abs(r - g), abs(g - b), abs(r - b))
                        if (maxDiff < 16 && r > 230) Color.WHITE
                        else if (maxDiff < 16 && r < 28) Color.BLACK
                        else Color.rgb(r, g, b)
                    }
                }
            } finally {
                bmp.recycle()
            }
        }.getOrDefault(Color.BLACK)
    }

    suspend fun savePageToGallery(
        context: Context,
        sourceFile: File,
        comicTitle: String,
        chapterName: String,
        pageNumber: Int,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeComic = comicTitle.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(40).ifBlank { "CopyManga" }
            val safeChapter = chapterName.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(30).ifBlank { "ch" }
            val ext = detectExtension(sourceFile)
            val mime = when (ext) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }
            val displayName = "${safeComic}_${safeChapter}_p${pageNumber}_${System.currentTimeMillis() % 10000}.$ext"

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CopyManga")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("无法创建相册文件")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("无法写入相册")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                }
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
            displayName
        }
    }

    suspend fun sharePage(context: Context, sourceFile: File, title: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val shareDir = File(context.cacheDir, "reader_share").apply { mkdirs() }
            val ext = detectExtension(sourceFile)
            val shareFile = File(shareDir, "share_page_${System.currentTimeMillis()}.$ext")
            sourceFile.copyTo(shareFile, overwrite = true)

            val authority = "${context.packageName}.reader.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, shareFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "分享漫画页面"))
            }
        }
    }

    private fun detectExtension(file: File): String {
        return runCatching {
            file.inputStream().use { input ->
                val h = ByteArray(12)
                val n = input.read(h)
                if (n >= 4 && h[0] == 0x89.toByte() && h[1] == 'P'.code.toByte() && h[2] == 'N'.code.toByte()) {
                    "png"
                } else if (n >= 12 && h[0] == 'R'.code.toByte() && h[1] == 'I'.code.toByte() &&
                    h[8] == 'W'.code.toByte() && h[9] == 'E'.code.toByte()
                ) {
                    "webp"
                } else if (n >= 6 && h[0] == 'G'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte()) {
                    "gif"
                } else if (n >= 12 && h[4] == 'f'.code.toByte() && h[5] == 't'.code.toByte() &&
                    h[6] == 'y'.code.toByte() && h[7] == 'p'.code.toByte()
                ) {
                    "avif"
                } else {
                    "jpg"
                }
            }
        }.getOrDefault("jpg")
    }
}
