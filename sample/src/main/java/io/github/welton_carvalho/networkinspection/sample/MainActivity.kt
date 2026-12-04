package io.github.welton_carvalho.networkinspection.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorOverlay
import io.github.welton_carvalho.networkinspection.sample.weather.WeatherRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SampleTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    val context = LocalContext.current
                    WeatherRoute(onOpenInspector = { NetworkInspector.launch(context) })
                    // Floating button; renders nothing when networkInspector.enabled=false.
                    NetworkInspectorOverlay(alignment = Alignment.BottomEnd)
                }
            }
        }
    }
}

@Composable
private fun SampleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
        content = content,
    )
}
