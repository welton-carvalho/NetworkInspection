package io.github.welton_carvalho.networkinspection.inspector.hook

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.Proxy
import java.net.URL
import java.net.URLConnection

/** Test doubles with the exact signatures of the bytecode contract. */
object OkHttpHook {
    @JvmField
    val calls: MutableList<OkHttpClient.Builder> = mutableListOf()
    private val marker = Interceptor { chain -> chain.proceed(chain.request()) }

    @JvmStatic
    fun onClientBuilding(builder: OkHttpClient.Builder) {
        calls += builder
        if (marker !in builder.interceptors()) builder.addInterceptor(marker)
    }
}

object UrlConnectionHook {
    @JvmField
    val calls: MutableList<String> = mutableListOf()

    @JvmStatic
    fun openConnection(url: URL): URLConnection {
        calls += "openConnection $url"
        return FakeConnection(url)
    }

    @JvmStatic
    fun openConnection(url: URL, proxy: Proxy): URLConnection {
        calls += "openConnection $url $proxy"
        return FakeConnection(url)
    }

    @JvmStatic
    fun openStream(url: URL): InputStream {
        calls += "openStream $url"
        return ByteArrayInputStream(byteArrayOf(42))
    }

    private class FakeConnection(url: URL) : URLConnection(url) {
        override fun connect() = Unit
    }
}
