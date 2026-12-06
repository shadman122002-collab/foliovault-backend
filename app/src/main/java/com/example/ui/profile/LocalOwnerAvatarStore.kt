package com.example.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import java.io.ByteArrayOutputStream

/**
 * Stores the optional Owner portrait only in the app-private files directory.
 * The portrait is cosmetic and never participates in Owner authentication.
 */
class LocalOwnerAvatarStore(
    private val context: Context,
    maxAvatarBytes: Int = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getInt(MAX_BYTES_KEY, DEFAULT_MAX_AVATAR_BYTES),
) {
    var maxAvatarBytes: Int = maxAvatarBytes.coerceIn(MIN_CONFIGURABLE_BYTES, MAX_CONFIGURABLE_BYTES)
        private set

    fun updateMaxAvatarBytes(value: Int) {
        maxAvatarBytes = value.coerceIn(MIN_CONFIGURABLE_BYTES, MAX_CONFIGURABLE_BYTES)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(MAX_BYTES_KEY, maxAvatarBytes)
            .apply()
    }

    fun load(): Bitmap? {
        val target = context.getFileStreamPath(FILE_NAME)
        val temporary = context.getFileStreamPath(TEMP_FILE_NAME)
        val backup = context.getFileStreamPath(BACKUP_FILE_NAME)

        // An unfinished temporary write is never promoted. The previous target/backup wins.
        if (temporary.exists()) temporary.delete()

        if (!target.exists() && backup.exists()) {
            // Recover the old image if a process stopped after moving target to backup.
            if (!backup.renameTo(target)) return decodeImageFile(backup)
        }

        val current = decodeImageFile(target)
        if (current != null) {
            // Only discard the backup after the primary file has decoded successfully.
            if (backup.exists()) backup.delete()
            return current
        }

        if (backup.exists()) {
            // A present but unreadable target must not destroy the last known-good portrait.
            if (target.exists()) target.delete()
            if (backup.renameTo(target)) {
                decodeImageFile(target)?.let { return it }
            }
            return decodeImageFile(backup)
        }

        return null
    }

    private fun decodeImageFile(file: java.io.File): Bitmap? {
        if (!file.isFile) return null
        return try {
            // Avatar files are small, app-private JPEG payloads. Decode both bounds and pixels
            // from the same byte array: stream decoders can apply JPEG density metadata
            // differently from byte-array decoders, which can silently enlarge a 64 px image.
            val encodedSize = file.length()
            if (encodedSize !in 1L..MAX_CONFIGURABLE_BYTES.toLong()) return null
            val encoded = file.readBytes()
            try {
                val bounds = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                    inScaled = false
                    inDensity = Bitmap.DENSITY_NONE
                    inTargetDensity = Bitmap.DENSITY_NONE
                    inScreenDensity = Bitmap.DENSITY_NONE
                }
                BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
                // JPEG SOF dimensions are the authoritative stored pixel size. BitmapFactory
                // may report display-density-adjusted bounds in framework test environments.
                val encodedDimensions = readJpegDimensions(encoded)
                val sourceWidth = encodedDimensions?.first ?: bounds.outWidth
                val sourceHeight = encodedDimensions?.second ?: bounds.outHeight
                if (sourceWidth <= 0 || sourceHeight <= 0) return null

                // Give the decoder an explicit 1:1 density mapping for this raw user image.
                val decodeDensity = context.resources.displayMetrics.densityDpi.coerceAtLeast(1)
                val options = BitmapFactory.Options().apply {
                    inScaled = false
                    inDensity = decodeDensity
                    inTargetDensity = decodeDensity
                    inScreenDensity = decodeDensity
                }
                val decoded = BitmapFactory.decodeByteArray(encoded, 0, encoded.size, options)
                    ?: return null

                // Normalize into a new pixel-sized bitmap using explicit source/destination
                // rectangles. This avoids decoder/shadow density conversions being retained by
                // createScaledBitmap for JPEGs carrying JFIF resolution metadata.
                if (decoded.width == sourceWidth && decoded.height == sourceHeight) {
                    decoded.apply { density = Bitmap.DENSITY_NONE }
                } else {
                    val normalized = Bitmap.createBitmap(
                        sourceWidth,
                        sourceHeight,
                        decoded.config ?: Bitmap.Config.ARGB_8888,
                    )
                    try {
                        Canvas(normalized).drawBitmap(
                            decoded,
                            Rect(0, 0, decoded.width, decoded.height),
                            Rect(0, 0, sourceWidth, sourceHeight),
                            Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG),
                        )
                    } catch (error: Exception) {
                        if (!normalized.isRecycled) normalized.recycle()
                        if (!decoded.isRecycled) decoded.recycle()
                        throw error
                    }
                    if (!decoded.isRecycled) decoded.recycle()
                    normalized.apply { density = Bitmap.DENSITY_NONE }
                }
            } finally {
                encoded.fill(0)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads the raw pixel dimensions from a JPEG Start Of Frame segment.
     * This avoids interpreting user-uploaded JPEGs as density-qualified Android resources.
     */
    internal fun readJpegDimensions(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) {
            return null
        }

        val sofMarkers = setOf(
            0xC0, 0xC1, 0xC2, 0xC3,
            0xC5, 0xC6, 0xC7,
            0xC9, 0xCA, 0xCB,
            0xCD, 0xCE, 0xCF,
        )
        var offset = 2
        while (offset < bytes.size) {
            while (offset < bytes.size && (bytes[offset].toInt() and 0xFF) != 0xFF) {
                offset++
            }
            while (offset < bytes.size && (bytes[offset].toInt() and 0xFF) == 0xFF) {
                offset++
            }
            if (offset >= bytes.size) return null

            val marker = bytes[offset++].toInt() and 0xFF
            if (marker == 0xD9 || marker == 0xDA) return null
            if (marker == 0x01 || marker in 0xD0..0xD8) continue
            if (offset + 1 >= bytes.size) return null

            val segmentLength =
                ((bytes[offset].toInt() and 0xFF) shl 8) or
                    (bytes[offset + 1].toInt() and 0xFF)
            if (segmentLength < 2 || offset + segmentLength > bytes.size) return null

            if (marker in sofMarkers) {
                if (segmentLength < 8) return null
                val height =
                    ((bytes[offset + 3].toInt() and 0xFF) shl 8) or
                        (bytes[offset + 4].toInt() and 0xFF)
                val width =
                    ((bytes[offset + 5].toInt() and 0xFF) shl 8) or
                        (bytes[offset + 6].toInt() and 0xFF)
                return if (width > 0 && height > 0) width to height else null
            }
            offset += segmentLength
        }
        return null
    }

    fun save(croppedBitmap: Bitmap): Boolean {
        // Reconcile an interrupted prior save before rotating target into backup. This preserves
        // a valid backup when the primary exists but is corrupt, including when the new write fails.
        load()?.let { recovered -> if (!recovered.isRecycled) recovered.recycle() }

        var candidate = croppedBitmap
        var ownsCandidate = false
        try {
            while (true) {
                val encoded = encodeWithinLimit(candidate) ?: return false
                if (encoded.size <= maxAvatarBytes) {
                    try {
                        val target = context.getFileStreamPath(FILE_NAME)
                        val temporary = context.getFileStreamPath(TEMP_FILE_NAME)
                        val backup = context.getFileStreamPath(BACKUP_FILE_NAME)
                        try {
                            context.openFileOutput(TEMP_FILE_NAME, Context.MODE_PRIVATE).use { output ->
                                output.write(encoded)
                                output.flush()
                            }
                            if (backup.exists()) {
                                // A valid current target makes an older backup redundant. If the
                                // target is missing/corrupt, retain the backup until the new file
                                // has been installed and decoded successfully.
                                val existing = decodeImageFile(target)
                                if (existing != null) {
                                    existing.recycle()
                                    backup.delete()
                                } else if (target.exists() && !target.delete()) {
                                    return false
                                }
                            }
                            val movedPrevious = !backup.exists() && target.exists() && target.renameTo(backup)
                            if (target.exists() && !movedPrevious) return false
                            if (!temporary.renameTo(target)) {
                                if (movedPrevious) backup.renameTo(target)
                                return false
                            }
                            val committed = decodeImageFile(target)
                            if (committed == null) {
                                target.delete()
                                if (movedPrevious) backup.renameTo(target)
                                return false
                            }
                            committed.recycle()
                            if (backup.exists()) backup.delete()
                            return true
                        } finally {
                            if (temporary.exists()) temporary.delete()
                        }
                    } finally {
                        encoded.fill(0)
                    }
                }
                encoded.fill(0)
                if (candidate.width <= MIN_EDGE_PX || candidate.height <= MIN_EDGE_PX) return false
                val smaller = Bitmap.createScaledBitmap(
                    candidate,
                    (candidate.width * 0.8f).toInt().coerceAtLeast(MIN_EDGE_PX),
                    (candidate.height * 0.8f).toInt().coerceAtLeast(MIN_EDGE_PX),
                    true,
                )
                if (ownsCandidate && candidate !== croppedBitmap && !candidate.isRecycled) {
                    candidate.recycle()
                }
                candidate = smaller
                ownsCandidate = true
            }
        } catch (_: Exception) {
            return false
        } finally {
            if (ownsCandidate && candidate !== croppedBitmap && !candidate.isRecycled) {
                candidate.recycle()
            }
        }
    }

    fun delete(): Boolean {
        return try {
            val files = listOf(FILE_NAME, TEMP_FILE_NAME, BACKUP_FILE_NAME)
                .map(context::getFileStreamPath)
            var deleted = true
            files.forEach { file ->
                if (file.exists() && !file.delete()) deleted = false
            }
            deleted && files.none { it.exists() }
        } catch (_: Exception) {
            false
        }
    }

    private fun encodeWithinLimit(bitmap: Bitmap): ByteArray? {
        var quality = START_QUALITY
        while (quality >= MIN_QUALITY) {
            val output = ByteArrayOutputStream()
            val success = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            if (!success) return null
            val bytes = output.toByteArray()
            if (bytes.size <= maxAvatarBytes) return bytes
            bytes.fill(0)
            quality -= QUALITY_STEP
        }
        val output = ByteArrayOutputStream()
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, MIN_QUALITY, output)) return null
        return output.toByteArray()
    }

    companion object {
        const val DEFAULT_MAX_AVATAR_BYTES = 512 * 1024
        private const val PREFERENCES_NAME = "foliovault_local_profile"
        private const val MAX_BYTES_KEY = "owner_avatar_max_bytes"
        private const val MIN_CONFIGURABLE_BYTES = 128 * 1024
        private const val MAX_CONFIGURABLE_BYTES = 1024 * 1024
        private const val FILE_NAME = "foliovault_owner_avatar.jpg"
        private const val TEMP_FILE_NAME = "foliovault_owner_avatar.tmp"
        private const val BACKUP_FILE_NAME = "foliovault_owner_avatar.bak"
        private const val START_QUALITY = 88
        private const val MIN_QUALITY = 60
        private const val QUALITY_STEP = 7
        private const val MIN_EDGE_PX = 128
    }
}
