package app.keepsake.camera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.keepsake.camera.camera.CameraScreen

object Keepsake {
    const val NAME = "Keepsake"
}

private val KeepsakeColors = lightColorScheme(
    primary = Color(0xFF8C5A3C),
    onPrimary = Color(0xFFFFF8F0),
    secondary = Color(0xFFB08D6E),
    background = Color(0xFFF5EBDD),
    surface = Color(0xFFF5EBDD),
    onBackground = Color(0xFF2E2118),
    onSurface = Color(0xFF2E2118),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeepsakeTheme {
                CameraScreen()
            }
        }
    }
}

@Composable
fun KeepsakeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KeepsakeColors, content = content)
}
