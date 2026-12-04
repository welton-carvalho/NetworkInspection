package io.github.welton_carvalho.networkinspection.inspector.internal.body

private const val BINARY_PREFIX = "<binary"
private const val MIN_PRINTABLE_RUN_LENGTH = 4
private const val MAX_PRINTABLE_RUNS = 80
private const val HEX_PREVIEW_BYTES = 256
private const val BYTE_MASK = 0xFF
private val PRINTABLE_RANGE = 0x20..0x7E

internal fun Byte.toUnsignedInt(): Int = toInt() and BYTE_MASK

/** [sizeIsLowerBound] is set when the full size is unknown because decompression stopped at the limit. */
internal fun ByteArray.asBinaryPreview(
    contentType: String?,
    totalSize: Int,
    sizeIsLowerBound: Boolean = false,
): String = buildString {
    append(BINARY_PREFIX)
    contentType?.let { append(" $it,") }
    append(" $totalSize${if (sizeIsLowerBound) "+" else ""} bytes>")
    val strings = printableRuns()
    if (strings.isNotEmpty()) append("\n\nstrings:\n$strings")
    append("\n\nhex:\n${hexPreview()}")
}

private fun ByteArray.printableRuns(): String {
    val runs = mutableListOf<String>()
    val current = StringBuilder()
    fun flush() {
        if (current.length >= MIN_PRINTABLE_RUN_LENGTH) runs.add(current.toString())
        current.setLength(0)
    }
    for (byte in this) {
        val value = byte.toUnsignedInt()
        if (value in PRINTABLE_RANGE) {
            current.append(value.toChar())
        } else {
            flush()
            if (runs.size >= MAX_PRINTABLE_RUNS) break
        }
    }
    flush()
    return runs.joinToString("\n")
}

private fun ByteArray.hexPreview(): String {
    val preview = take(HEX_PREVIEW_BYTES).joinToString(" ") { byte ->
        byte.toUnsignedInt().toString(16).padStart(2, '0')
    }
    return if (size > HEX_PREVIEW_BYTES) "$preview …" else preview
}

internal fun String.isBinaryPreview(): Boolean = startsWith(BINARY_PREFIX)
