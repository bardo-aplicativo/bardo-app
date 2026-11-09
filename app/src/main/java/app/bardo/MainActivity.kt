package app.bardo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.bardo.ui.dev.TarsosTestScreen
import app.bardo.ui.theme.BardoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BardoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // TEMPORARY: the app opens on the TarsosDSP test screen until the first real
                    // screens exist (docs/teste-tarsos.md).
                    TarsosTestScreen()
                }
            }
        }
    }
}
