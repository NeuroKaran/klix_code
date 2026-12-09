package com.klix.code.data.agent.provider

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import java.util.Locale
import java.util.UUID

data class ImportAttachmentsResult(
    val attachments: List<ChatAttachment>,
    val skippedNames: List<String> = emptyList()
)

object ChatAttachmentHelper {

    const val MAX_IMAGE_RAW_BYTES = 25L * 1024 * 1024
    const val MAX_VIDEO_BYTES = 50L * 1024 * 1024
    const val MAX_FILE_BYTES = 25L * 1024 * 1024
    const val MAX_IMAGE_DIMENSION_PX = 2048
    const val MAX_TEXT_PREVIEW_CHARS = 60_000
    const val MAX_INLINE_GEMINI_MEDIA_BYTES = 12L * 1024 * 1024
    const val MAX_INLINE_PDF_BYTES = 15L * 1024 * 1024

    private val STANDARD_VISION_IMAGE_MIMES = setOf(
        "image/jpeg",
        "image/png",
        "image/webp",
        "image/gif"
    )

    private val CODE_AND_TEXT_EXTENSIONS = setOf(
        "txt", "md", "markdown", "json", "xml", "yaml", "yml", "toml", "ini", "cfg", "conf",
        "properties", "gradle", "kts", "kt", "java", "py", "js", "jsx", "ts", "tsx", "mjs", "cjs",
        "html", "htm", "css", "scss", "sass", "less", "sql", "sh", "bash", "zsh", "bat", "ps1",
        "c", "cc", "cpp", "cxx", "h", "hpp", "rs", "go", "rb", "php", "swift", "dart", "r",
        "csv", "tsv", "log", "env", "gitignore", "dockerfile", "makefile", "svg", "pro", "aidl"
    )

    private val EXTENSION_MIME_OVERRIDES = mapOf(
        "kt" to "text/x-kotlin",
        "kts" to "text/x-kotlin",
        "java" to "text/x-java-source",
        "py" to "text/x-python",
        "js" to "application/javascript",
        "ts" to "application/typescript",
        "json" to "application/json",
        "xml" to "application/xml",
        "md" to "text/markdown",
        "txt" to "text/plain",
        "csv" to "text/csv",
        "html" to "text/html",
        "css" to "text/css",
        "yaml" to "application/x-yaml",
        "yml" to "application/x-yaml",
        "pdf" to "application/pdf",
        "mp4" to "video/mp4",
        "mov" to "video/quicktime",
        "webm" to "video/webm",
        "mkv" to "video/x-matroska",
        "png" to "image/png",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "heic" to "image/heic"
    )

    suspend fun importFromUris(
        context: Context,
        uris: List<Uri>,
        fallbackKind: AttachmentKind? = null
    ): ImportAttachmentsResult = withContext(Dispatchers.IO) {
        val attachments = mutableListOf<ChatAttachment>()
        val skipped = mutableListOf<String>()

        for (uri in uris) {
            val imported = importSingleUri(context, uri, fallbackKind)
            if (imported != null) {
                attachments.add(imported)
            } else {
                skipped.add(queryDisplayName(context, uri) ?: "Unknown file")
            }
        }

        ImportAttachmentsResult(attachments = attachments, skippedNames = skipped)
    }

    private fun importSingleUri(
        context: Context,
        uri: Uri,
        fallbackKind: AttachmentKind?
    ): ChatAttachment? {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri)?.ifBlank { null } ?: "attachment"
        val queriedSize = queryFileSize(context, uri)
        val mimeType = resolveMimeType(context, uri, displayName)

        val kind = when {
            mimeType.startsWith("image/") -> AttachmentKind.IMAGE
            mimeType.startsWith("video/") -> AttachmentKind.VIDEO
            else -> fallbackKind ?: AttachmentKind.FILE
        }

        val maxAllowedBytes = when (kind) {
            AttachmentKind.IMAGE -> MAX_IMAGE_RAW_BYTES
            AttachmentKind.VIDEO -> MAX_VIDEO_BYTES
            AttachmentKind.FILE -> MAX_FILE_BYTES
        }
        if (queriedSize > maxAllowedBytes) {
            return null
        }

        val attachmentsDir = File(context.filesDir, "chat_attachments").apply { mkdirs() }
        val safeName = sanitizeFileName(displayName)
        val id = UUID.randomUUID().toString()
        val tempOrDestFile = File(attachmentsDir, "${id}_$safeName")

        val copiedSize = try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempOrDestFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > maxAllowedBytes) {
                            return@use -1L
                        }
                        output.write(buffer, 0, read)
                    }
                    total
                }
            } ?: return null
        } catch (_: Exception) {
            tempOrDestFile.delete()
            return null
        }

        if (copiedSize < 0L) {
            tempOrDestFile.delete()
            return null
        }

        return when (kind) {
            AttachmentKind.IMAGE -> finalizeImageAttachment(
                id = id,
                sourceFile = tempOrDestFile,
                displayName = displayName,
                originalMime = mimeType,
                originalSize = copiedSize,
                uriString = uri.toString(),
                attachmentsDir = attachmentsDir
            )
            AttachmentKind.VIDEO -> {
                val durationMs = extractVideoDurationMs(tempOrDestFile.absolutePath)
                ChatAttachment(
                    id = id,
                    kind = AttachmentKind.VIDEO,
                    displayName = displayName,
                    mimeType = if (mimeType.startsWith("video/")) mimeType else "video/mp4",
                    sizeBytes = copiedSize,
                    localPath = tempOrDestFile.absolutePath,
                    uriString = uri.toString(),
                    durationMs = durationMs
                )
            }
            AttachmentKind.FILE -> {
                val textPreview = if (isTextLikeFile(mimeType, displayName, tempOrDestFile)) {
                    readTextSafely(tempOrDestFile, MAX_TEXT_PREVIEW_CHARS)
                } else null
                ChatAttachment(
                    id = id,
                    kind = AttachmentKind.FILE,
                    displayName = displayName,
                    mimeType = mimeType,
                    sizeBytes = copiedSize,
                    localPath = tempOrDestFile.absolutePath,
                    uriString = uri.toString(),
                    textPreview = textPreview
                )
            }
        }
    }

    private fun finalizeImageAttachment(
        id: String,
        sourceFile: File,
        displayName: String,
        originalMime: String,
        originalSize: Long,
        uriString: String,
        attachmentsDir: File
    ): ChatAttachment {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)

        val width = bounds.outWidth
        val height = bounds.outHeight
        val isSupportedFormat = originalMime.lowercase(Locale.US) in STANDARD_VISION_IMAGE_MIMES
        val needsResize = width > MAX_IMAGE_DIMENSION_PX || height > MAX_IMAGE_DIMENSION_PX
        val needsRecompress = !isSupportedFormat || originalSize > 3L * 1024 * 1024

        if (width > 0 && height > 0 && (needsResize || needsRecompress)) {
            try {
                val sampleSize = calculateInSampleSize(width, height, MAX_IMAGE_DIMENSION_PX, MAX_IMAGE_DIMENSION_PX)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                var bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
                if (bitmap != null) {
                    bitmap = applyExifOrientationIfNeeded(sourceFile.absolutePath, bitmap)
                    val maxDim = maxOf(bitmap.width, bitmap.height)
                    if (maxDim > MAX_IMAGE_DIMENSION_PX) {
                        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                        val scaled = Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * scale).toInt().coerceAtLeast(1),
                            (bitmap.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                        if (scaled != bitmap) {
                            bitmap.recycle()
                            bitmap = scaled
                        }
                    }

                    val keepPng = originalMime.equals("image/png", ignoreCase = true) && bitmap.hasAlpha()
                    val outExt = if (keepPng) "png" else "jpg"
                    val outMime = if (keepPng) "image/png" else "image/jpeg"
                    val format = if (keepPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                    val baseName = sanitizeFileName(displayName.substringBeforeLast('.').ifBlank { "image" })
                    val outFile = File(attachmentsDir, "${id}_$baseName.$outExt")

                    FileOutputStream(outFile).use { fos ->
                        bitmap.compress(format, 88, fos)
                    }
                    bitmap.recycle()

                    if (outFile.absolutePath != sourceFile.absolutePath) {
                        sourceFile.delete()
                    }
                    return ChatAttachment(
                        id = id,
                        kind = AttachmentKind.IMAGE,
                        displayName = displayName,
                        mimeType = outMime,
                        sizeBytes = outFile.length(),
                        localPath = outFile.absolutePath,
                        uriString = uriString
                    )
                }
            } catch (_: Throwable) {
                // Fall back to original copied file
            }
        }

        return ChatAttachment(
            id = id,
            kind = AttachmentKind.IMAGE,
            displayName = displayName,
            mimeType = if (isSupportedFormat) originalMime else "image/jpeg",
            sizeBytes = originalSize,
            localPath = sourceFile.absolutePath,
            uriString = uriString
        )
    }

    private fun applyExifOrientationIfNeeded(path: String, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) {
                bitmap.recycle()
            }
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                } ?: uri.lastPathSegment?.substringAfterLast('/')
        } catch (_: Exception) {
            uri.lastPathSegment?.substringAfterLast('/')
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
                    } else 0L
                } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun resolveMimeType(context: Context, uri: Uri, displayName: String): String {
        val fromResolver = try {
            context.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        if (!fromResolver.isNullOrBlank() && fromResolver != "application/octet-stream") {
            return fromResolver
        }
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isNotEmpty()) {
            EXTENSION_MIME_OVERRIDES[ext]?.let { return it }
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
        }
        return fromResolver ?: "application/octet-stream"
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("""[^a-zA-Z0-9._\-]"""), "_").takeLast(80).ifBlank { "file" }
    }

    fun isTextLikeFile(mimeType: String, fileName: String, file: File? = null): Boolean {
        val lowerMime = mimeType.lowercase(Locale.US)
        if (lowerMime.startsWith("text/")) return true
        if (lowerMime in setOf(
                "application/json",
                "application/xml",
                "application/javascript",
                "application/typescript",
                "application/x-yaml",
                "application/yaml",
                "application/x-sh",
                "application/x-python",
                "application/sql"
            )
        ) return true

        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in CODE_AND_TEXT_EXTENSIONS) return true

        val lowerName = fileName.lowercase(Locale.US)
        if (lowerName in setOf("dockerfile", "makefile", "readme", "license", ".gitignore", ".env")) {
            return true
        }

        if (file != null && file.exists() && file.length() in 1..(512 * 1024)) {
            return try {
                val sample = ByteArray(minOf(4096, file.length().toInt()))
                file.inputStream().use { it.read(sample) }
                sample.none { it == 0.toByte() }
            } catch (_: Exception) {
                false
            }
        }
        return false
    }

    private fun readTextSafely(file: File, maxChars: Int): String? {
        return try {
            val text = file.readText(Charsets.UTF_8)
            if (text.length > maxChars) {
                text.take(maxChars) + "\n... (truncated, ${text.length} total chars)"
            } else {
                text
            }
        } catch (_: Exception) {
            null
        }
    }

    fun readBytesBase64(attachment: ChatAttachment): String? {
        val path = attachment.localPath ?: return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return try {
            Base64.getEncoder().encodeToString(file.readBytes())
        } catch (_: Exception) {
            null
        }
    }

    fun readTextContent(attachment: ChatAttachment, maxChars: Int = MAX_TEXT_PREVIEW_CHARS): String? {
        if (!attachment.textPreview.isNullOrEmpty()) return attachment.textPreview
        val path = attachment.localPath ?: return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        if (!isTextLikeFile(attachment.mimeType, attachment.displayName, file)) return null
        return readTextSafely(file, maxChars)
    }

    fun formatAttachmentTextBlock(attachment: ChatAttachment): String {
        val sizeStr = formatFileSize(attachment.sizeBytes)
        val text = readTextContent(attachment)
        return if (!text.isNullOrBlank()) {
            val ext = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.US)
            "[Attached File: ${attachment.displayName} (${attachment.mimeType}, $sizeStr)]\n```$ext\n$text\n```"
        } else {
            val durationPart = attachment.durationMs?.let { ", duration: ${formatDuration(it)}" } ?: ""
            "[Attached ${attachment.kind.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }}: ${attachment.displayName} (${attachment.mimeType}, $sizeStr$durationPart)]"
        }
    }

    fun extractVideoDurationMs(localPath: String): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(localPath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Throwable) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {}
        }
    }

    /**
     * Extracts evenly spaced JPEG key frames encoded as Base64 strings for providers
     * that accept image frames rather than raw video streams (e.g. OpenAI / Anthropic).
     */
    fun extractVideoKeyFramesBase64(localPath: String, maxFrames: Int = 4): List<String> {
        val file = File(localPath)
        if (!file.exists()) return emptyList()
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<String>()
        try {
            retriever.setDataSource(localPath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val timestampsUs = if (durationMs > 500L && maxFrames > 1) {
                val count = maxFrames
                (0 until count).map { idx ->
                    val fraction = (idx + 0.5) / count.toDouble()
                    (durationMs * 1000.0 * fraction).toLong()
                }
            } else {
                listOf(0L)
            }

            for (timeUs in timestampsUs) {
                val rawBitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: continue
                val scaled = scaleBitmapForVision(rawBitmap, 1024)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                if (scaled !== rawBitmap) {
                    scaled.recycle()
                }
                rawBitmap.recycle()
                frames.add(Base64.getEncoder().encodeToString(baos.toByteArray()))
            }
        } catch (_: Throwable) {
            // Return whatever frames were extracted (or empty in JVM unit tests)
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {}
        }
        return frames
    }

    fun decodeImageThumbnail(localPath: String, maxSizePx: Int = 384): Bitmap? {
        val file = File(localPath)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(localPath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSizePx, maxSizePx)
            }
            BitmapFactory.decodeFile(localPath, opts)
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeVideoThumbnail(localPath: String): Bitmap? {
        val file = File(localPath)
        if (!file.exists()) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(localPath)
            val bmp = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            bmp?.let { scaleBitmapForVision(it, 384) }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {}
        }
    }

    private fun scaleBitmapForVision(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= maxDimPx) return bitmap
        val scale = maxDimPx.toFloat() / maxDim.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> String.format(Locale.US, "%.1f MB", bytes / mb)
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

