package app.bardo.ui.platform

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.bardo.tutoring.personalization.PracticeReminder
import app.bardo.ui.personalization.PracticeCalendar
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.practice_mic_denied
import app.bardo.ui.resources.reminder_no_calendar
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

/** Android's RECORD_AUDIO permission. */
@Composable
actual fun rememberMicrophoneAccess(askAtOnce: Boolean): MicrophoneAccess {
    val context = LocalContext.current
    var hasMic by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        asked = true
    }
    LaunchedEffect(Unit) {
        if (askAtOnce && !hasMic && !asked) askMic.launch(Manifest.permission.RECORD_AUDIO)
    }
    return MicrophoneAccess(granted = hasMic, denied = asked && !hasMic, ask = { askMic.launch(Manifest.permission.RECORD_AUDIO) })
}

@Composable
actual fun rememberPracticeCalendar(): (PracticeReminder, String, String) -> Unit {
    val context = LocalContext.current
    val noCalendar = stringResource(Res.string.reminder_no_calendar)
    return { reminder, title, description -> PracticeCalendar.open(context, reminder, title, description, noCalendar) }
}

actual val micDeniedMessage: StringResource get() = Res.string.practice_mic_denied

/** A keyboard plugged in or paired (Configuration.KEYBOARD_QWERTY). */
@Composable
actual fun hasKeyboard(): Boolean =
    androidx.compose.ui.platform.LocalConfiguration.current.keyboard == android.content.res.Configuration.KEYBOARD_QWERTY

/** "Remover animações" (and the developer option "Escala de animação: desativada") set the animator scale to 0. */
@Composable
actual fun reduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching { android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}
