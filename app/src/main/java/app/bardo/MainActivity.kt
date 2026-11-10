package app.bardo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.bardo.ui.navigation.BardoNavHost
import app.bardo.ui.theme.BardoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BardoTheme {
                // Splash -> onboarding -> login. After signing in, the TarsosDSP test screen opens
                // (temporary home, see docs/teste-tarsos.md).
                BardoNavHost()
            }
        }
    }
}
