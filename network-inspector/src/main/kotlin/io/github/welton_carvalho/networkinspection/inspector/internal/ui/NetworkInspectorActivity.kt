package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme

/** Transparent window that shows the inspector bottom sheet over the app (launch, shortcut). */
internal class NetworkInspectorActivity : ComponentActivity() {

    private val viewModel: NetworkInspectorViewModel by viewModels { NetworkInspectorViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Reachable through a stale shortcut after being disabled.
        if (!NetworkInspector.isEnabled) {
            finish()
            return
        }
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            if (state != NetworkInspectorUiState.Closed) {
                NetworkInspectorTheme {
                    NetworkInspectorSheet(
                        state = state,
                        onUserIntent = viewModel::onUserIntent,
                        onDismiss = {
                            viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorDismissed)
                            finish()
                        },
                    )
                }
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, NetworkInspectorActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        fun start(context: Context) {
            val intent = intent(context)
            // From an Activity, stay in its task so that the app remains visible behind the sheet.
            if (context is Activity) intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            runCatching { context.startActivity(intent) }
        }
    }
}
