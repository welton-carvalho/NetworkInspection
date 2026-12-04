package io.github.welton_carvalho.networkinspection.inspector.internal.body

internal const val DISPLAY_CHUNK_SIZE = 2_000

/** Splits large bodies so the UI can render them lazily, preferring line boundaries. */
internal fun String.displayRanges(chunkSize: Int = DISPLAY_CHUNK_SIZE): List<IntRange> {
    if (isEmpty()) return emptyList()
    if (length <= chunkSize) return listOf(indices)
    val ranges = mutableListOf<IntRange>()
    var start = 0
    while (start < length) {
        val tentativeEnd = minOf(start + chunkSize, length)
        val end = if (tentativeEnd == length) {
            length
        } else {
            val lineBreak = lastIndexOf('\n', tentativeEnd - 1)
            if (lineBreak > start) lineBreak + 1 else tentativeEnd
        }
        ranges += start until end
        start = end
    }
    return ranges
}
