package app.bardo.domain.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Where the rest of the app gets a [PitchDetector] without naming the TarsosDSP implementation
 * (CLAUDE.md, section 4: only this package knows it).
 */
object PitchDetectors {
    /**
     * The real detector: microphone with VOICE_RECOGNITION and YIN. Needs RECORD_AUDIO.
     * With [context], a missing permission is reported as [MicrophoneError.PERMISSION_DENIED].
     */
    fun microphone(context: Context? = null): PitchDetector {
        val appContext = context?.applicationContext ?: return TarsosPitchDetector()
        return TarsosPitchDetector(isPermissionGranted = {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        })
    }
}
