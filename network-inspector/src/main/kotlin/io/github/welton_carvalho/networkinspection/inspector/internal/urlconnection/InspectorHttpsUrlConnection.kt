package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import java.io.InputStream
import java.io.OutputStream
import java.security.Permission
import java.security.Principal
import java.security.cert.Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory

@Suppress("TooManyFunctions")
internal class InspectorHttpsUrlConnection(
    private val delegate: HttpsURLConnection,
    recorder: UrlConnectionRecorder
) : HttpsURLConnection(delegate.url) {

    private val inspected = InspectorHttpUrlConnection(delegate, recorder)

    override fun connect() = inspected.connect()

    override fun disconnect() = inspected.disconnect()

    override fun usingProxy(): Boolean = inspected.usingProxy()

    override fun getOutputStream(): OutputStream = inspected.outputStream

    override fun getInputStream(): InputStream = inspected.inputStream

    override fun getErrorStream(): InputStream? = inspected.errorStream

    override fun getResponseCode(): Int = inspected.responseCode

    override fun getResponseMessage(): String? = inspected.responseMessage

    override fun setRequestMethod(method: String) {
        inspected.requestMethod = method
    }

    override fun getRequestMethod(): String = inspected.requestMethod

    override fun setRequestProperty(key: String?, value: String?) =
        inspected.setRequestProperty(key, value)

    override fun addRequestProperty(key: String?, value: String?) =
        inspected.addRequestProperty(key, value)

    override fun getRequestProperty(key: String?): String? = inspected.getRequestProperty(key)

    override fun getRequestProperties(): MutableMap<String, MutableList<String>> =
        inspected.requestProperties

    override fun getHeaderField(name: String?): String? = inspected.getHeaderField(name)

    override fun getHeaderField(index: Int): String? = inspected.getHeaderField(index)

    override fun getHeaderFieldKey(index: Int): String? = inspected.getHeaderFieldKey(index)

    override fun getHeaderFields(): MutableMap<String, MutableList<String>> = inspected.headerFields

    override fun getHeaderFieldInt(name: String?, defaultValue: Int): Int =
        inspected.getHeaderFieldInt(name, defaultValue)

    override fun getHeaderFieldLong(name: String?, defaultValue: Long): Long =
        inspected.getHeaderFieldLong(name, defaultValue)

    override fun getHeaderFieldDate(name: String?, defaultValue: Long): Long =
        inspected.getHeaderFieldDate(name, defaultValue)

    override fun getContent(): Any? = inspected.content

    override fun getContent(classes: Array<out Class<*>>): Any? = inspected.getContent(classes)

    override fun getContentType(): String? = inspected.contentType

    override fun getContentEncoding(): String? = inspected.contentEncoding

    override fun getContentLength(): Int = inspected.contentLength

    override fun getContentLengthLong(): Long = inspected.contentLengthLong

    override fun getDate(): Long = inspected.date

    override fun getExpiration(): Long = inspected.expiration

    override fun getLastModified(): Long = inspected.lastModified

    override fun getPermission(): Permission = inspected.permission

    override fun setConnectTimeout(timeout: Int) {
        inspected.connectTimeout = timeout
    }

    override fun getConnectTimeout(): Int = inspected.connectTimeout

    override fun setReadTimeout(timeout: Int) {
        inspected.readTimeout = timeout
    }

    override fun getReadTimeout(): Int = inspected.readTimeout

    override fun setDoInput(doInput: Boolean) {
        inspected.doInput = doInput
    }

    override fun getDoInput(): Boolean = inspected.doInput

    override fun setDoOutput(doOutput: Boolean) {
        inspected.doOutput = doOutput
    }

    override fun getDoOutput(): Boolean = inspected.doOutput

    override fun setAllowUserInteraction(allowUserInteraction: Boolean) {
        inspected.allowUserInteraction = allowUserInteraction
    }

    override fun getAllowUserInteraction(): Boolean = inspected.allowUserInteraction

    override fun setUseCaches(useCaches: Boolean) {
        inspected.useCaches = useCaches
    }

    override fun getUseCaches(): Boolean = inspected.useCaches

    override fun setDefaultUseCaches(defaultUseCaches: Boolean) {
        inspected.defaultUseCaches = defaultUseCaches
    }

    override fun getDefaultUseCaches(): Boolean = inspected.defaultUseCaches

    override fun setIfModifiedSince(ifModifiedSince: Long) {
        inspected.ifModifiedSince = ifModifiedSince
    }

    override fun getIfModifiedSince(): Long = inspected.ifModifiedSince

    override fun setInstanceFollowRedirects(followRedirects: Boolean) {
        inspected.instanceFollowRedirects = followRedirects
    }

    override fun getInstanceFollowRedirects(): Boolean = inspected.instanceFollowRedirects

    override fun setChunkedStreamingMode(chunkLength: Int) =
        inspected.setChunkedStreamingMode(chunkLength)

    override fun setFixedLengthStreamingMode(contentLength: Int) =
        inspected.setFixedLengthStreamingMode(contentLength)

    override fun setFixedLengthStreamingMode(contentLength: Long) =
        inspected.setFixedLengthStreamingMode(contentLength)

    override fun getURL(): java.net.URL = delegate.url

    override fun getCipherSuite(): String = delegate.cipherSuite

    override fun getLocalCertificates(): Array<Certificate>? = delegate.localCertificates

    override fun getServerCertificates(): Array<Certificate>? = delegate.serverCertificates

    override fun getPeerPrincipal(): Principal = delegate.peerPrincipal

    override fun getLocalPrincipal(): Principal? = delegate.localPrincipal

    override fun setHostnameVerifier(verifier: HostnameVerifier) {
        delegate.hostnameVerifier = verifier
    }

    override fun getHostnameVerifier(): HostnameVerifier = delegate.hostnameVerifier

    override fun setSSLSocketFactory(factory: SSLSocketFactory) {
        delegate.sslSocketFactory = factory
    }

    override fun getSSLSocketFactory(): SSLSocketFactory = delegate.sslSocketFactory

    override fun toString(): String = delegate.toString()
}
