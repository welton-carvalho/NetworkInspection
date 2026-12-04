package io.github.welton_carvalho.networkinspection.inspector

private const val DEFAULT_MAX_ENTRIES = 200
private const val DEFAULT_MAX_BODY_BYTES = 512L * 1024L
private const val DEFAULT_MAX_TOTAL_BODY_BYTES = 16L * 1024L * 1024L
private const val DEFAULT_REDACTION_MASK = "██"
private const val MAX_SUPPORTED_BODY_BYTES = 64L * 1024L * 1024L
private val DEFAULT_REDACT_FIELDS = setOf(
    "password", "passwd", "pwd", "senha", "pin", "cvv", "card_number",
    "secret", "client_secret", "token", "access_token", "refresh_token", "id_token", "auth",
    "api_key", "signature", "sig",
)
private val DEFAULT_REDACT_HEADERS = setOf("Authorization", "Proxy-Authorization", "Cookie", "Set-Cookie")

/** Immutable inspector configuration, created through [NetworkInspector.configure]. */
public class NetworkInspectorConfig internal constructor(builder: Builder) {

    public val enabled: Boolean = builder.enabled
    public val maxEntries: Int = builder.maxEntries.coerceAtLeast(1)
    public val maxBodyBytes: Long = builder.maxBodyBytes.coerceIn(0L, MAX_SUPPORTED_BODY_BYTES)
    public val maxTotalBodyBytes: Long = builder.maxTotalBodyBytes.coerceAtLeast(0L)
    public val redactHeaders: Set<String> = builder.redactHeaders.toSet()
    public val redactFields: Set<String> = builder.redactFields.toSet()
    public val redactionMask: String = builder.redactionMask
    public val captureUrlConnection: Boolean = builder.captureUrlConnection
    public val secureScreen: Boolean = builder.secureScreen
    public val theme: NetworkInspectorThemeConfig = builder.theme

    internal fun toBuilder(): Builder = Builder().also { builder ->
        builder.enabled = enabled
        builder.maxEntries = maxEntries
        builder.maxBodyBytes = maxBodyBytes
        builder.maxTotalBodyBytes = maxTotalBodyBytes
        builder.redactHeaders = redactHeaders
        builder.redactFields = redactFields
        builder.redactionMask = redactionMask
        builder.captureUrlConnection = captureUrlConnection
        builder.secureScreen = secureScreen
        builder.theme = theme
    }

    /** Mutable configuration used inside [NetworkInspector.configure]. */
    public class Builder internal constructor() {
        /** Turns capture and UI off. It cannot enable a build made with `networkInspector.enabled=false`. */
        public var enabled: Boolean = true

        /** Maximum number of requests kept in memory. */
        public var maxEntries: Int = DEFAULT_MAX_ENTRIES

        /** Maximum number of bytes captured per request or response body. */
        public var maxBodyBytes: Long = DEFAULT_MAX_BODY_BYTES

        /** Approximate memory budget for all captured bodies; the oldest requests are evicted first. */
        public var maxTotalBodyBytes: Long = DEFAULT_MAX_TOTAL_BODY_BYTES

        /** Header names (case insensitive) whose values are replaced by [redactionMask]. */
        public var redactHeaders: Set<String> = DEFAULT_REDACT_HEADERS

        /**
         * Names of URL parameters and of JSON, form and multipart fields whose values are replaced by
         * [redactionMask]. Case, `_` and `-` are ignored. URL credentials are masked while it is not empty.
         */
        public var redactFields: Set<String> = DEFAULT_REDACT_FIELDS

        /** Replacement for redacted values. */
        public var redactionMask: String = DEFAULT_REDACTION_MASK

        /** Captures `HttpURLConnection` traffic instrumented by the Gradle plugin. */
        public var captureUrlConnection: Boolean = true

        /** Blocks screenshots and screen recording of the inspector (`FLAG_SECURE`). */
        public var secureScreen: Boolean = true

        /** Theme of the inspector UI. */
        public var theme: NetworkInspectorThemeConfig = NetworkInspectorThemeConfig()

        internal fun build(): NetworkInspectorConfig = NetworkInspectorConfig(this)
    }
}
