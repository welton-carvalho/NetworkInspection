package io.github.welton_carvalho.networkinspection.gradle

internal const val OKHTTP_CLIENT_CLASS_NAME: String = "okhttp3.OkHttpClient"

private val DEFAULT_EXCLUDED_PREFIXES = listOf(
    "io.github.welton_carvalho.networkinspection.inspector.",
    "kotlin.",
    "kotlinx.",
    "androidx.",
    "android.",
    "okio.",
    "com.google.android.gms.",
    "com.google.firebase.",
)

/** @param className fully qualified, dot separated (as in `ClassData.className`). */
internal fun isInstrumentableClass(
    className: String,
    instrumentOkHttp: Boolean,
    instrumentUrlConnection: Boolean,
    excludePackages: Set<String>,
): Boolean = when {
    DEFAULT_EXCLUDED_PREFIXES.any(className::startsWith) -> false
    excludePackages.any { className.isWithin(it) } -> false
    // The only class of OkHttp that is touched.
    className == OKHTTP_CLIENT_CLASS_NAME -> instrumentOkHttp
    className.startsWith("okhttp3.") -> false
    else -> instrumentUrlConnection
}

/** Whether this class is [entry] itself, is nested in it or belongs to the package [entry]. */
private fun String.isWithin(entry: String): Boolean {
    val name = entry.trim().removeSuffix("*").removeSuffix(".")
    if (name.isEmpty()) return false
    return this == name || startsWith("$name.") || startsWith("$name\$")
}
