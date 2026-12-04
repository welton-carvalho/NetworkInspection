package io.github.welton_carvalho.networkinspection.inspector

import android.content.Context
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.okhttp.NetworkInspectorInterceptor
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorActivity

/** Entry point of the in-app network inspector. */
public object NetworkInspector {

    /** Whether traffic is being captured and the inspector UI is available. Always `false` when built with `networkInspector.enabled=false`. */
    public val isEnabled: Boolean
        get() = InspectorRuntime.current.enabled

    internal val themeConfig: NetworkInspectorThemeConfig
        get() = InspectorRuntime.current.theme

    /**
     * Changes the configuration. Values not set in [block] keep their current value.
     * Usually called from `Application.onCreate`.
     */
    public fun configure(block: NetworkInspectorConfig.Builder.() -> Unit) {
        InspectorRuntime.configure(block)
    }

    /** Opens the inspector screen. Does nothing when the inspector is disabled. */
    public fun launch(context: Context) {
        if (isEnabled) NetworkInspectorActivity.start(context)
    }

    /** Discards every captured request. */
    public fun clear() {
        InspectorRuntime.repository.clear()
    }

    /**
     * Interceptor for manual OkHttp setup, when the Gradle plugin is not used.
     * Add it as an application interceptor (`addInterceptor`). Requires OkHttp on the classpath.
     */
    public fun interceptor(): okhttp3.Interceptor = NetworkInspectorInterceptor(automatic = false)
}
