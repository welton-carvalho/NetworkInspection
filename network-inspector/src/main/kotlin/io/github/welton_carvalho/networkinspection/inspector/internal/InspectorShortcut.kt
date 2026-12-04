package io.github.welton_carvalho.networkinspection.inspector.internal

import android.content.Context
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.R
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorActivity

/** Dynamic shortcut that opens the inspector, removed when it is disabled. Best effort. */
internal object InspectorShortcut {

    const val SHORTCUT_ID = "netinspect_shortcut"

    fun sync(context: Context, config: NetworkInspectorConfig) {
        runCatching {
            if (!config.enabled) {
                ShortcutManagerCompat.removeDynamicShortcuts(context, listOf(SHORTCUT_ID))
                return
            }
            val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
                .setShortLabel(context.getString(R.string.netinspect_app_label))
                .setIcon(IconCompat.createWithResource(context, R.drawable.netinspect_ic_shortcut))
                .setIntent(NetworkInspectorActivity.intent(context))
                .build()
            // `add` (not `push`) never evicts a shortcut of the host app when the limit is reached.
            ShortcutManagerCompat.addDynamicShortcuts(context, listOf(shortcut))
        }
    }
}
