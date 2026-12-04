package io.github.welton_carvalho.networkinspection.inspector.internal.okhttp

import okhttp3.OkHttpClient

/**
 * Adds the inspector as the last application interceptor. An interceptor added manually is left where
 * the app put it; one previously added automatically (e.g. copied by `newBuilder()`) is moved to the
 * end so that it also sees the changes of interceptors registered afterwards.
 */
internal fun OkHttpClient.Builder.installInspector() {
    val installed = interceptors().filterIsInstance<NetworkInspectorInterceptor>()
    if (installed.any { !it.automatic }) return
    if (installed.isNotEmpty()) interceptors().removeAll { it is NetworkInspectorInterceptor }
    addInterceptor(NetworkInspectorInterceptor(automatic = true))
}
