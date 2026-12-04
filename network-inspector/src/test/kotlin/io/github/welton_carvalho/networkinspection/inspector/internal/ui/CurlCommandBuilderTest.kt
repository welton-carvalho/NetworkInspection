package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurlCommandBuilderTest {

    private val builder = CurlCommandBuilder()

    @Test
    fun `when the request has no headers or body then should build the bare command`() {
        val command = builder.build(entry())

        assertEquals("curl -X GET '$URL'", command)
    }

    @Test
    fun `when the request has headers then each one should become a header flag`() {
        val command = builder.build(
            entry(headers = mapOf("Accept" to "application/json", "X-Id" to "42"))
        )

        assertEquals(
            """
            curl -X GET '$URL' \
              -H 'Accept: application/json' \
              -H 'X-Id: 42'
            """.trimIndent(),
            command
        )
    }

    @Test
    fun `when the request has a body then it should become a data flag`() {
        val command = builder.build(entry(method = "POST", body = BODY))

        assertEquals(
            """
            curl -X POST '$URL' \
              --data-raw '$BODY'
            """.trimIndent(),
            command
        )
    }

    @Test
    fun `when the body has single quotes then they should be escaped`() {
        val command = builder.build(entry(method = "POST", body = """{"name":"d'agua"}"""))

        assertTrue(command.endsWith("""--data-raw '{"name":"d'\''agua"}'"""))
    }

    @Test
    fun `when a value has control characters then they are spelled out`() {
        val escape = Char(27)
        val command = builder.build(entry(method = "POST", body = "a${escape}[201~'b\\\r\n"))

        assertTrue(command, command.endsWith("""--data-raw $'a\x1b[201~\'b\\\r\n'"""))
        assertFalse(command.contains(escape))
    }

    @Test
    fun `when the method is not a plain word then it is quoted`() {
        val command = builder.build(entry(method = "GET;reboot"))

        assertEquals("curl -X 'GET;reboot' '$URL'", command)
    }

    @Test
    fun `when the body is a binary preview then it should not be sent as data`() {
        val command = builder.build(entry(method = "POST", body = "<binary application/x-protobuf, 12 bytes>"))

        assertFalse(command.contains("--data-raw"))
    }

    @Test
    fun `when the request declares a wire encoding then those headers should be dropped`() {
        val command = builder.build(
            entry(
                method = "POST",
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "Content-Encoding" to "gzip",
                    "content-length" to "512",
                    "Transfer-Encoding" to "chunked"
                ),
                body = BODY
            )
        )

        assertEquals(
            """
            curl -X POST '$URL' \
              -H 'Content-Type: application/json' \
              --data-raw '$BODY'
            """.trimIndent(),
            command
        )
    }

    @Test
    fun `when the body was truncated then it should not be sent as data`() {
        val command = builder.build(entry(method = "POST", body = "$BODY\n… <truncated>"))

        assertFalse(command.contains("--data-raw"))
    }

    @Test
    fun `when the body is blank then it should not be sent as data`() {
        val command = builder.build(entry(method = "POST", body = " "))

        assertFalse(command.contains("--data-raw"))
    }

    private fun entry(
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null
    ) = NetworkLogEntry(
        id = "id",
        url = URL,
        method = method,
        requestHeaders = headers,
        requestBody = body,
        startTimeMs = 0L
    )

    private companion object {
        const val URL = "https://api.example.com/listings"
        const val BODY = """{"listingId":"123"}"""
    }
}
