package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import android.content.ClipData
import android.os.PersistableBundle

/** Value of `ClipDescription.EXTRA_IS_SENSITIVE`, a constant that only exists from API 33 on. */
internal const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"

/** Captured traffic may hold secrets: the system must not show it in the clipboard preview. */
internal fun sensitiveClipData(label: String, content: String): ClipData =
    ClipData.newPlainText(label, content).apply {
        description.extras = PersistableBundle().apply { putBoolean(EXTRA_IS_SENSITIVE, true) }
    }
