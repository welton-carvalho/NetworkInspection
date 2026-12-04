package io.github.welton_carvalho.networkinspection.inspector.internal

import android.content.Context
import androidx.startup.Initializer

/** Installs the inspector with the default configuration at app startup. */
internal class NetworkInspectorInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        runCatching { InspectorRuntime.install(context) }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
