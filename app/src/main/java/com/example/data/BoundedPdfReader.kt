package com.example.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Reads at most [maxBytes] plus one detection byte from an untrusted content provider.
 * This prevents a provider that lies about file size from causing an unbounded readBytes().
 */
data class BoundedPdfReadResult(
    val bytes: ByteArray?,
    val exceededLimit: Boolean,
)

private class WipeableByteArrayOutputStream(initialSize: Int) : ByteArrayOutputStream(initialSize) {
    fun wipe() {
        buf.fill(0)
        reset()
    }
}

fun readPdfBytesBounded(input: InputStream, maxBytes: Int): BoundedPdfReadResult {
    require(maxBytes > 0) { "maxBytes must be positive" }
    val output = WipeableByteArrayOutputStream(minOf(maxBytes, 8192))
    val buffer = ByteArray(8192)
    var total = 0

    try {
        while (true) {
            // Read one extra byte once the limit is reached so oversize files are detected.
            val allowedRead = minOf(buffer.size, maxBytes - total + 1)
            val count = input.read(buffer, 0, allowedRead)
            if (count < 0) break
            if (count == 0) {
                // Defensive fallback for unusual providers that return zero for a non-empty read.
                val singleByte = input.read()
                if (singleByte < 0) break
                total += 1
                if (total > maxBytes) {
                    return BoundedPdfReadResult(bytes = null, exceededLimit = true)
                }
                output.write(singleByte)
                continue
            }
            total += count
            if (total > maxBytes) {
                return BoundedPdfReadResult(bytes = null, exceededLimit = true)
            }
            output.write(buffer, 0, count)
        }

        // Return a separate exact-sized payload, then wipe both temporary buffers in finally.
        return BoundedPdfReadResult(bytes = output.toByteArray(), exceededLimit = false)
    } finally {
        output.wipe()
        buffer.fill(0)
    }
}
