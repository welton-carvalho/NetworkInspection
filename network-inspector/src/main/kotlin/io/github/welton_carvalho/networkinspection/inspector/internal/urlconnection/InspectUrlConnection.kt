package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import java.net.HttpURLConnection
import java.net.URLConnection
import javax.net.ssl.HttpsURLConnection

/** Wraps HTTP(S) connections. Returns [connection] untouched when capture is off or anything fails. */
internal fun inspect(connection: URLConnection): URLConnection = runCatching {
    val config = InspectorRuntime.activeConfig()?.takeIf { it.captureUrlConnection }
    if (config == null || connection !is HttpURLConnection) {
        connection
    } else {
        val recorder = UrlConnectionRecorder(
            repository = InspectorRuntime.repository,
            maxBodyBytes = config.maxBodyBytes,
            url = connection.url,
        )
        if (connection is HttpsURLConnection) {
            InspectorHttpsUrlConnection(connection, recorder)
        } else {
            InspectorHttpUrlConnection(connection, recorder)
        }
    }
}.getOrDefault(connection)
