package com.example.data

import java.io.InputStream

/**
 * Reads at most [maxBytes] plus one detection byte from an untrusted content provider.
 * The accumulator wipes old buffers when growing and wipes its final buffer on every exit.
 */
data class BoundedPdfReadResult(
    val bytes: ByteArray?,
    val exceededLimit: Boolean,
)

private class WipeableByteAccumulator(
    initialCapacity: Int,
    private val maxCapacity: Int,
) {
    private var buffer = ByteArray(initialCapacity)
    private var size = 0

    fun write(source: ByteArray, offset: Int, length: Int) {
        ensureCapacity(size + length)
        source.copyInto(buffer, destinationOffset = size, startIndex = offset, endIndex = offset + length)
        size += length
    }

    fun write(singleByte: Int) {
        ensureCapacity(size + 1)
        buffer[size++] = singleByte.toByte()
    }

    /**
     * Transfers the backing array when it is already exactly sized, avoiding a second
     * full-size allocation for known-length PDF uploads. Otherwise returns a trimmed copy.
     */
    fun takeByteArray(): ByteArray {
        if (size == buffer.size) {
            val result = buffer
            buffer = ByteArray(1)
            size = 0
            return result
        }
        return buffer.copyOf(size).also { wipe() }
    }

    fun wipe() {
        buffer.fill(0)
        size = 0
    }

    private fun ensureCapacity(required: Int) {
        if (required <= buffer.size) return
        require(required <= maxCapacity) { "Read exceeded configured capacity." }
        val nextCapacity = minOf(maxCapacity, maxOf(required, buffer.size * 2))
        val next = ByteArray(nextCapacity)
        buffer.copyInto(next, endIndex = size)
        buffer.fill(0)
        buffer = next
    }
}

fun readPdfBytesBounded(
    input: InputStream,
    maxBytes: Int,
    initialCapacity: Int = minOf(maxBytes, 8192),
): BoundedPdfReadResult {
    require(maxBytes > 0) { "maxBytes must be positive" }
    require(initialCapacity in 1..maxBytes) { "initialCapacity must be within the byte limit" }
    val output = WipeableByteAccumulator(initialCapacity, maxBytes)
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

        return BoundedPdfReadResult(bytes = output.takeByteArray(), exceededLimit = false)
    } finally {
        output.wipe()
        buffer.fill(0)
    }
}
