package io.github.welton_carvalho.networkinspection.inspector.internal

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.R
import io.github.welton_carvalho.networkinspection.inspector.internal.data.InMemoryNetworkLogRepository
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process wide state. Must stay free of OkHttp references (it is optional in the host app) and must
 * not touch Android APIs while being initialized (the hooks may run before [install]).
 */
internal object InspectorRuntime {

    private val readFlagFromResources: (Context) -> Boolean =
        { context -> context.resources.getBoolean(R.bool.netinspect_enabled) }

    private var buildFlagReader = readFlagFromResources

    /** `networkInspector.enabled` of the build. Off until [install] reads it (fail closed). */
    private var buildEnabled = false

    /** What the app asked for through `configure`; it can only turn the inspector off. */
    private var requestedEnabled = true

    private val mutableConfig = MutableStateFlow(NetworkInspectorConfig.Builder().apply { enabled = false }.build())
    val config: StateFlow<NetworkInspectorConfig> = mutableConfig.asStateFlow()

    val current: NetworkInspectorConfig get() = mutableConfig.value

    val repository: NetworkLogRepository = InMemoryNetworkLogRepository { current }

    @Volatile
    private var application: Context? = null

    fun activeConfig(): NetworkInspectorConfig? = current.takeIf { it.enabled }

    @Synchronized
    fun configure(block: NetworkInspectorConfig.Builder.() -> Unit) {
        val builder = current.toBuilder().also { it.enabled = requestedEnabled }.apply(block)
        requestedEnabled = builder.enabled
        publish(builder)
        if (!current.enabled) repository.clear()
        application?.let(::scheduleShortcutSync)
    }

    @Synchronized
    fun install(context: Context) {
        if (application != null) return
        val appContext = context.applicationContext ?: context
        application = appContext
        buildEnabled = runCatching { buildFlagReader(appContext) }.getOrDefault(false)
        publish(current.toBuilder())
        scheduleShortcutSync(appContext)
    }

    private fun publish(builder: NetworkInspectorConfig.Builder) {
        builder.enabled = requestedEnabled && buildEnabled
        mutableConfig.value = builder.build()
    }

    /** Posted so that a `configure` call in `Application.onCreate` is applied before anything is shown. */
    private fun scheduleShortcutSync(context: Context) {
        runCatching { Handler(Looper.getMainLooper()).post { InspectorShortcut.sync(context, current) } }
    }

    /** Resets the state as if the app had been built with `networkInspector.enabled=[flag]`. */
    @Synchronized
    fun resetForTest(flag: Boolean = true) {
        application = null
        buildFlagReader = { flag }
        buildEnabled = flag
        requestedEnabled = true
        mutableConfig.value = NetworkInspectorConfig.Builder().apply { enabled = flag }.build()
        repository.clear()
    }

    /** Restores the production flag reader, for tests of the packaged default. */
    @Synchronized
    fun useResourceFlagForTest() {
        resetForTest(flag = false)
        buildFlagReader = readFlagFromResources
    }
}
