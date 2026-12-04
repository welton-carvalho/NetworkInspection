package io.github.welton_carvalho.networkinspection.sample

import android.app.Application
import androidx.compose.ui.graphics.Color
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorColors
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorThemeConfig

class SampleApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Optional: the inspector already works with the defaults. Here the app brands its colors.
        NetworkInspector.configure {
            maxEntries = 100
            redactHeaders = redactHeaders + "X-Api-Key"
            theme = NetworkInspectorThemeConfig(
                lightColors = NetworkInspectorColors.light().copy(
                    primary = Color(0xFF00696D),
                    onPrimary = Color.White,
                ),
                darkColors = NetworkInspectorColors.dark().copy(
                    primary = Color(0xFF4CDADF),
                    onPrimary = Color(0xFF003739),
                ),
            )
        }
    }
}
