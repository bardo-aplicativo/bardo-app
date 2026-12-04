package app.bardo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.bardo.ui.navigation.BardoNavHost
import app.bardo.ui.theme.BardoTheme
import app.bardo.ui.tuner.TunerRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BardoTheme {
                if (BuildConfig.TUNER_ONLY) {
                    // "Bardo Afinador" test APK (CLAUDE.md, section 14): only the tuner.
                    TunerRoute(
                        onBack = { finish() },
                        onHowTo = { soon(R.string.tuner_how_to) },
                        onPractice = { soon(R.string.tuner_practice) },
                    )
                } else {
                    // Splash -> onboarding -> account screens -> Home.
                    BardoNavHost()
                }
            }
        }
    }

    /** "Como afinar?" and "Praticar" have no screen in the tuner test APK yet. */
    private fun soon(label: Int) {
        Toast.makeText(this, getString(R.string.tuner_soon, getString(label)), Toast.LENGTH_SHORT).show()
    }
}
