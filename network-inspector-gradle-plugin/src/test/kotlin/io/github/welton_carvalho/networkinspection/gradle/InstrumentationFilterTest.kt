package io.github.welton_carvalho.networkinspection.gradle

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class InstrumentationFilterTest {

    private fun instrumentable(
        name: String,
        okHttp: Boolean = true,
        url: Boolean = true,
        excludes: Set<String> = emptySet(),
    ) = isInstrumentableClass(name, okHttp, url, excludes)

    private fun check(expected: Boolean, vararg names: String, excludes: Set<String> = emptySet()) {
        names.forEach { assertWithMessage(it).that(instrumentable(it, excludes = excludes)).isEqualTo(expected) }
    }

    @Test
    fun `libraries are excluded by default`() = check(
        false,
        "io.github.welton_carvalho.networkinspection.inspector.hook.UrlConnectionHook",
        "kotlin.io.TextStreamsKt",
        "kotlinx.coroutines.Job",
        "androidx.core.app.A",
        "android.support.A",
        "okio.Buffer",
        "com.google.android.gms.A",
        "com.google.firebase.A",
        "okhttp3.OkHttpClient\$Builder",
        "okhttp3.internal.platform.Platform",
    )

    @Test
    fun `app and third party classes are instrumented`() = check(
        true,
        "okhttp3.OkHttpClient",
        "io.github.welton_carvalho.networkinspection.sample.MainActivity",
        "com.example.Api",
        "com.google.gson.Gson",
        "kotlinfoo.A",
    )

    @Test
    fun `user excludes match packages and classes but not name prefixes`() {
        val excludes = setOf("com.example.a.", "com.example.b.*", "com.example.Api", " ")
        check(false, "com.example.a.X", "com.example.b.c.Y", "com.example.Api", "com.example.Api\$1", excludes = excludes)
        check(true, "com.example.ab.X", "com.example.ApiClient", excludes = excludes)
    }

    @Test
    fun `flags select what is instrumentable`() {
        assertWithMessage("okhttp off").that(instrumentable("okhttp3.OkHttpClient", okHttp = false)).isFalse()
        assertWithMessage("url off").that(instrumentable("com.example.A", url = false)).isFalse()
        assertWithMessage("okhttp only").that(instrumentable("okhttp3.OkHttpClient", url = false)).isTrue()
    }
}
