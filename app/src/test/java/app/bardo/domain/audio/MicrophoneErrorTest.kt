package app.bardo.domain.audio

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A microphone problem becomes one of the two errors of docs/componentes.md (section 3) instead of
 * closing the app. On the computer there is no real microphone, so opening it always fails.
 */
class MicrophoneErrorTest {

    private fun firstError(detector: PitchDetector): MicrophoneError? {
        val errors = mutableListOf<MicrophoneError>()
        val done = CountDownLatch(1)
        detector.start(object : PitchDetector.Listener {
            override fun onReading(reading: PitchReading) = Unit
            override fun onError(error: MicrophoneError) {
                errors += error
                done.countDown()
            }
        })
        assertTrue("no error reported", done.await(5, TimeUnit.SECONDS))
        detector.stop()
        return errors.single()
    }

    @Test
    fun `without permission the detector reports PERMISSION_DENIED and does not open the microphone`() {
        assertEquals(MicrophoneError.PERMISSION_DENIED, firstError(TarsosPitchDetector(isPermissionGranted = { false })))
    }

    @Test
    fun `a microphone that cannot be opened reports MIC_BUSY instead of crashing`() {
        assertEquals(MicrophoneError.MIC_BUSY, firstError(TarsosPitchDetector()))
    }

    @Test
    fun `there are only two errors`() {
        assertEquals(setOf("PERMISSION_DENIED", "MIC_BUSY"), MicrophoneError.entries.map { it.name }.toSet())
    }
}
