package io.github.welton_carvalho.networkinspection.inspector.internal.data

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.body.TRUNCATION_MARK
import org.junit.Assert.assertEquals
import org.junit.Test

class RedactorTest {

    private val redactor = Redactor(NetworkInspectorConfig.Builder().build())

    @Test
    fun `when the URL carries secrets then parameters and credentials are masked`() {
        val url = redact(url = "https://ana:s3cr3t@host.com/a?q=rio&access_token=abc&API-KEY=1#id_token=z").url

        assertEquals("https://██@host.com/a?q=rio&access_token=██&API-KEY=██#id_token=██", url)
    }

    @Test
    fun `when JSON has sensitive fields of any type then only their values are masked`() {
        val body = """{"user":"ana","password":"a\"b,}","accessToken" : 123,"secret":{"a":[1,"}"]},"ok":true}"""

        assertEquals(
            """{"user":"ana","password":"██","accessToken" : "██","secret":"██","ok":true}""",
            redactBody(body, "application/json"),
        )
    }

    @Test
    fun `when truncated JSON ends inside a secret then the rest is masked and the mark is kept`() {
        assertEquals(
            """[{"token":"██"""" + TRUNCATION_MARK,
            redactBody("""[{"token":"abcdef""" + TRUNCATION_MARK, "application/json"),
        )
    }

    @Test
    fun `when a value merely equals a sensitive name then nothing changes`() {
        val body = """{"field":"password","items":["token"]}"""

        assertEquals(body, redactBody(body, "application/json"))
    }

    @Test
    fun `when a form has sensitive fields then they are masked`() {
        assertEquals(
            "user=ana&password=██&client%5Fsecret=██",
            redactBody("user=ana&password=123&client%5Fsecret=x", "application/x-www-form-urlencoded"),
        )
    }

    @Test
    fun `when a multipart part is sensitive then its content is masked`() {
        fun part(name: String, value: String) =
            "--b\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n"

        assertEquals(
            part("user", "ana") + part("password", "██") + "--b--\r\n",
            redactBody(part("user", "ana") + part("password", "123") + "--b--\r\n", "multipart/form-data"),
        )
    }

    @Test
    fun `when an error or a header mentions a secret URL then it is masked`() {
        val entry = redactor.redact(
            NetworkLogEntry(
                url = "https://host.com",
                method = "GET",
                responseHeaders = mapOf("Location" to "https://host.com/cb?token=abc&page=1"),
                error = "failed: https://host.com/a?password=1 timed out",
            ),
        )

        assertEquals("https://host.com/cb?token=██&page=1", entry.responseHeaders["Location"])
        assertEquals("failed: https://host.com/a?password=██ timed out", entry.error)
    }

    @Test
    fun `when redactFields is empty then content is kept`() {
        val config = NetworkInspectorConfig.Builder().apply { redactFields = emptySet() }.build()
        val entry = NetworkLogEntry(url = "https://host.com?token=1", method = "GET", requestBody = """{"pin":1}""")

        assertEquals(entry, Redactor(config).redact(entry))
    }

    private fun redact(url: String) = redactor.redact(NetworkLogEntry(url = url, method = "GET"))

    private fun redactBody(body: String, contentType: String) = redactor.redact(
        NetworkLogEntry(
            url = "https://host.com",
            method = "POST",
            requestHeaders = mapOf("Content-Type" to contentType),
            requestBody = body,
        ),
    ).requestBody
}
