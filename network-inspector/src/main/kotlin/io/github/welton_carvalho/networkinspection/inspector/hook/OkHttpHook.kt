package io.github.welton_carvalho.networkinspection.inspector.hook

import io.github.welton_carvalho.networkinspection.inspector.InternalNetworkInspectorApi
import io.github.welton_carvalho.networkinspection.inspector.internal.okhttp.installInspector

/** Called by instrumented `OkHttpClient` constructors. Part of the bytecode contract with the Gradle plugin. */
@InternalNetworkInspectorApi
public object OkHttpHook {

    /** Adds the inspector as the last application interceptor. Safe to call repeatedly. */
    @JvmStatic
    public fun onClientBuilding(builder: okhttp3.OkHttpClient.Builder) {
        runCatching { builder.installInspector() }
    }
}
