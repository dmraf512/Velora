package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Atomic, path-safe local storage manager for user-uploaded custom investment logos.
 *
 * All uploaded images are decoded, validated, bounded to max 256x256 px, and normalized
 * to PNG format in a temporary staging directory before database commit, guaranteeing
 * zero orphaned files or dangling database references on validation errors or crashes.
 */
class InvestmentLogoStorage(context: Context) {

    private val appContext = context.applicationContext
    private val logoDir = File(appContext.filesDir, LOGO_DIR_NAME)
    private val stagingDir = File(appContext.filesDir, STAGING_DIR_NAME)

    fun isValidFileName(fileName: String?): Boolean {
        if (fileName.isNullOrBlank()) return false
        if (fileName.contains("..") || fileName.contains('/') || fileName.contains('\\')) return false
        return SAFE_FILENAME_REGEX.matches(fileName)
    }

    fun resolveExistingLogoFile(fileName: String?): File? {
        if (!isValidFileName(fileName)) return null
        val file = File(logoDir, fileName!!)
        if (!isChildOf(logoDir, file)) return null
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    fun readLogoBytes(fileName: String?): ByteArray? {
        val file = resolveExistingLogoFile(fileName) ?: return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun listCommittedFileNames(): Set<String> {
        if (!logoDir.exists() || !logoDir.isDirectory) return emptySet()
        return logoDir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && isValidFileName(it.name) }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()
    }

    fun prepareNormalizedPngFromUri(uri: Uri): File {
        val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
            readBoundedBytes(input, MAX_INPUT_BYTES)
        } ?: throw IllegalArgumentException("Unable to open image stream")
        return prepareNormalizedPngFromBytes(rawBytes)
    }

    fun prepareNormalizedPngFromBytes(rawBytes: ByteArray): File {
        if (rawBytes.isEmpty() || rawBytes.size > MAX_INPUT_BYTES) {
            throw IllegalArgumentException("Image file is empty or exceeds size limit")
        }
        if (!hasSupportedImageHeader(rawBytes)) {
            throw IllegalArgumentException("Unsupported or corrupted image format")
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw IllegalArgumentException("Invalid or unsupported image file")
        }

        var inSampleSize = 1
        while (
            (boundsOpts.outWidth / inSampleSize) > MAX_DIMENSION_PX * 2 ||
            (boundsOpts.outHeight / inSampleSize) > MAX_DIMENSION_PX * 2
        ) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalArgumentException("Failed to decode image")

        var scaled: Bitmap? = null
        ensureDir(stagingDir)
        val stagedFile = File(stagingDir, "stage_${UUID.randomUUID()}.png")
        try {
            val maxSide = max(decoded.width, decoded.height)
            val bitmapToWrite = if (maxSide > MAX_DIMENSION_PX) {
                val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val targetW = max(1, (decoded.width * ratio).roundToInt())
                val targetH = max(1, (decoded.height * ratio).roundToInt())
                scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                scaled
            } else {
                decoded
            }

            FileOutputStream(stagedFile).use { fos ->
                if (!bitmapToWrite.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                    throw IllegalStateException("Failed to encode normalized PNG")
                }
                fos.flush()
            }
            if (!stagedFile.exists() || stagedFile.length() == 0L) {
                throw IllegalStateException("Staged PNG file is empty")
            }
            return stagedFile
        } catch (t: Throwable) {
            runCatching { stagedFile.delete() }
            throw t
        } finally {
            if (scaled != null && scaled !== decoded) {
                scaled.recycle()
            }
            decoded.recycle()
        }
    }

    fun promoteStagedFile(stagedFile: File, prefix: String, entityKey: String): String {
        require(stagedFile.exists() && stagedFile.isFile) { "Staged logo file missing" }
        ensureDir(logoDir)
        val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_]"), "").ifBlank { "asset" }
        val cleanKey = entityKey.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "id" }
        val destFileName = "${cleanPrefix}_${cleanKey}_${UUID.randomUUID()}.png"
        val destFile = File(logoDir, destFileName)
        require(isChildOf(logoDir, destFile) && isValidFileName(destFileName)) { "Unsafe destination path" }

        try {
            if (!stagedFile.renameTo(destFile)) {
                stagedFile.copyTo(destFile, overwrite = false)
                stagedFile.delete()
            }
            if (!destFile.exists() || destFile.length() == 0L) {
                throw IllegalStateException("Promoted logo file missing after copy")
            }
            return destFileName
        } catch (t: Throwable) {
            runCatching { destFile.delete() }
            runCatching { stagedFile.delete() }
            throw t
        }
    }

    fun deleteLogoFileQuietly(fileName: String?) {
        if (!isValidFileName(fileName)) return
        val target = File(logoDir, fileName!!)
        if (isChildOf(logoDir, target) && target.exists()) {
            runCatching { target.delete() }.onFailure {
                Log.w(TAG, "Failed deleting logo file $fileName", it)
            }
        }
    }

    fun deleteStagedFileQuietly(stagedFile: File?) {
        if (stagedFile != null && isChildOf(stagingDir, stagedFile) && stagedFile.exists()) {
            runCatching { stagedFile.delete() }
        }
    }

    fun clearStagingDirectory() {
        if (!stagingDir.exists() || !stagingDir.isDirectory) return
        stagingDir.listFiles()?.forEach { file ->
            runCatching { file.deleteRecursively() }
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Image file exceeds maximum allowed size")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun hasSupportedImageHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        val isPng = bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        if (isPng) return true

        // JPEG: FF D8 FF
        val isJpeg = bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        if (isJpeg) return true

        // WebP: RIFF....WEBP
        if (bytes.size >= 12) {
            val isWebp = bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() &&
                bytes[11] == 'P'.code.toByte()
            if (isWebp) return true
        }

        // GIF: GIF87a / GIF89a
        val isGif = bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == '8'.code.toByte()
        if (isGif) return true

        // HEIC/AVIF ISOBMFF: ....ftyp
        if (bytes.size >= 12) {
            val isIsoBmff = bytes[4] == 'f'.code.toByte() &&
                bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() &&
                bytes[7] == 'p'.code.toByte()
            if (isIsoBmff) return true
        }

        return false
    }

    private fun ensureDir(dir: File) {
        if (!dir.exists() && !dir.mkdirs()) {
            throw IllegalStateException("Unable to create directory: ${dir.name}")
        }
    }

    private fun isChildOf(parent: File, child: File): Boolean {
        return runCatching {
            val parentCanon = parent.canonicalPath.trimEnd(File.separatorChar)
            val childCanon = child.canonicalPath.trimEnd(File.separatorChar)
            childCanon == parentCanon || childCanon.startsWith("$parentCanon${File.separatorChar}")
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "InvestmentLogoStorage"
        private const val LOGO_DIR_NAME = "investment_logos"
        private const val STAGING_DIR_NAME = "investment_logos_staging"
        private const val MAX_INPUT_BYTES = 12 * 1024 * 1024 // 12 MB safety ceiling
        private const val MAX_DIMENSION_PX = 256
        private val SAFE_FILENAME_REGEX = Regex("^[a-zA-Z0-9._-]+$")
    }
}
