package app.bardo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.bardo.account.SharedPreferencesKnownAccountStore
import app.bardo.domain.audio.PitchDetectors
import app.bardo.platform.BardoDevice
import app.bardo.storage.learnerFilesIn
import app.bardo.ui.navigation.BardoNavHost
import app.bardo.ui.theme.BardoTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // What the shared screens need from the phone: the learner files, the last account and the microphone.
        BardoDevice.init(
            learnerFiles = learnerFilesIn(File(applicationContext.filesDir, "learner")),
            knownAccounts = SharedPreferencesKnownAccountStore(applicationContext),
            microphone = { PitchDetectors.microphone(applicationContext) },
        )
        enableEdgeToEdge()
        setContent {
            BardoTheme {
                // Splash -> onboarding -> account screens -> Home.
                BardoNavHost()
            }
        }
    }
}
