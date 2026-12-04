package br.com.networkinspection.inspector.hook

import br.com.networkinspection.inspector.InternalNetworkInspectorApi
import br.com.networkinspection.inspector.internal.okhttp.installInspector

/** Called by instrumented `OkHttpClient` constructors. Part of the bytecode contract with the Gradle plugin. */
@InternalNetworkInspectorApi
public object OkHttpHook {

    /** Adds the inspector as the last application interceptor. Safe to call repeatedly. */
    @JvmStatic
    public fun onClientBuilding(builder: okhttp3.OkHttpClient.Builder) {
        runCatching { builder.installInspector() }
    }
}
