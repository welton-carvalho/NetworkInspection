package io.github.welton_carvalho.networkinspection.inspector.internal.body

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayChunksTest {

    @Test
    fun `when the content is empty then there should be no ranges`() {
        assertEquals(emptyList<IntRange>(), "".displayRanges())
    }

    @Test
    fun `when the content fits the chunk then there should be a single range`() {
        val content = "linha 1\nlinha 2"

        val ranges = content.displayRanges(CHUNK_SIZE)

        assertEquals(listOf(content.indices), ranges)
    }

    @Test
    fun `when the content is split then the chunks should rebuild the original content`() {
        val content = (1..LINE_COUNT).joinToString("\n") { index -> "linha $index" }

        val rebuilt = content.displayRanges(CHUNK_SIZE)
            .joinToString("") { range -> content.substring(range) }

        assertEquals(content, rebuilt)
    }

    @Test
    fun `when the content has line breaks then the chunks should end on a line boundary`() {
        val content = (1..LINE_COUNT).joinToString("\n") { index -> "linha $index" }

        val chunks = content.displayRanges(CHUNK_SIZE).map { range -> content.substring(range) }

        assertTrue(chunks.size > 1)
        assertTrue(chunks.dropLast(1).all { chunk -> chunk.endsWith("\n") })
    }

    @Test
    fun `when a single line is longer than the chunk then it should be cut by size`() {
        val content = "x".repeat(CHUNK_SIZE * 2 + 5)

        val ranges = content.displayRanges(CHUNK_SIZE)

        assertEquals(3, ranges.size)
        assertEquals(CHUNK_SIZE, content.substring(ranges.first()).length)
        assertEquals(content, ranges.joinToString("") { range -> content.substring(range) })
    }

    @Test
    fun `when the content is split then no chunk should exceed the chunk size`() {
        val content = (1..LINE_COUNT).joinToString("\n") { index -> "linha $index" }

        val chunks = content.displayRanges(CHUNK_SIZE).map { range -> content.substring(range) }

        assertTrue(chunks.all { chunk -> chunk.length <= CHUNK_SIZE })
    }

    private companion object {
        const val CHUNK_SIZE = 40
        const val LINE_COUNT = 30
    }
}
