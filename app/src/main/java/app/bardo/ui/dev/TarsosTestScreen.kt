package app.bardo.ui.dev

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.bardo.R
import app.bardo.domain.GuitarString
import app.bardo.domain.NoteMapper
import app.bardo.domain.audio.PitchAlgorithm
import app.bardo.domain.audio.PitchDiagnostics
import app.bardo.domain.audio.TarsosPitchDetector
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

// Algorithms worth comparing in the test.
private val algorithmOptions = listOf(
    PitchAlgorithm.YIN to R.string.tarsos_test_algorithm_yin,
    PitchAlgorithm.FFT_YIN to R.string.tarsos_test_algorithm_fft_yin,
    PitchAlgorithm.MPM to R.string.tarsos_test_algorithm_mpm,
)

// Up to this deviation (in cents) the note counts as in tune.
private const val IN_TUNE_CENTS = 5.0

/**
 * TEMPORARY developer screen to check whether TarsosDSP works on Android (docs/teste-tarsos.md).
 * Not part of the Bardo design: it uses the default theme tokens only.
 * Remove it, or move it to a developer menu, when the test is over.
 */
@Composable
fun TarsosTestScreen(onOpenPractice: (() -> Unit)? = null) {
    val context = LocalContext.current
    val detector = remember { TarsosPitchDetector() }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    var running by remember { mutableStateOf(false) }
    var algorithm by remember { mutableStateOf(PitchAlgorithm.YIN) }
    var minConfidence by remember { mutableFloatStateOf(TarsosPitchDetector.DEFAULT_MIN_PROBABILITY) }
    var reading by remember { mutableStateOf<PitchDiagnostics?>(null) }
    var readingsPerSecond by remember { mutableIntStateOf(0) }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var hasError by remember { mutableStateOf(false) }

    // While "running" is true, read the microphone. Changing the algorithm restarts the reading.
    LaunchedEffect(running, algorithm) {
        if (!running) return@LaunchedEffect
        hasError = false
        errorDetail = null
        var count = 0
        var windowStart = System.currentTimeMillis()
        try {
            detector.diagnostics(algorithm).collect { r ->
                reading = r
                count++
                val now = System.currentTimeMillis()
                if (now - windowStart >= 1000) {
                    readingsPerSecond = count
                    count = 0
                    windowStart = now
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            hasError = true
            errorDetail = e.message
            running = false
        }
    }

    val r = reading
    // Same filter the app uses (TarsosPitchDetector.toReading), with the confidence from the slider.
    val filtered = r?.let { TarsosPitchDetector.toReading(it, minConfidence, TarsosPitchDetector.DEFAULT_SILENCE_RMS) }
    val heardHz = if (running) filtered?.frequencyHz else null
    val note = heardHz?.let { NoteMapper.fromFrequency(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Provisional way into the lesson 3 practice, until the Home screen exists.
        onOpenPractice?.let {
            Button(onClick = it, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_open)) }
        }
        Text(stringResource(R.string.tarsos_test_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.tarsos_test_instructions), style = MaterialTheme.typography.bodyMedium)

        // Permission and main button
        if (!hasPermission) {
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.tarsos_test_allow_mic)) }
        } else {
            Button(
                onClick = {
                    running = !running
                    if (!running) reading = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (running) R.string.tarsos_test_stop else R.string.tarsos_test_start)) }
        }

        if (hasError) {
            Text(
                stringResource(R.string.tarsos_test_audio_error, errorDetail ?: "—"),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // Detected note
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val centsText = note?.let { centsDescription(it.cents) }
                val noteDescription = when {
                    !running -> stringResource(R.string.tarsos_test_listening_stopped)
                    note == null -> stringResource(R.string.tarsos_test_no_note)
                    else -> stringResource(R.string.tarsos_test_note_description, note.solfege, centsText ?: "")
                }
                Text(
                    text = note?.label ?: "—",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { contentDescription = noteDescription },
                )
                Text(
                    text = when {
                        !running -> stringResource(R.string.tarsos_test_stopped)
                        note == null || heardHz == null -> stringResource(R.string.tarsos_test_waiting)
                        else -> stringResource(R.string.tarsos_test_note_detail, note.solfege, heardHz, note.targetHz)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                CentsMeter(cents = note?.cents)
                Text(text = centsText ?: " ", style = MaterialTheme.typography.bodyMedium)
            }
        }

        // Guitar strings: highlights the string whose note was detected
        Text(stringResource(R.string.tarsos_test_standard_tuning), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            GuitarString.entries.forEach { string ->
                val openNote = NoteMapper.fromFrequency(string.openFrequencyHz)
                val active = note != null && note.midi == openNote?.midi
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.tarsos_test_string_number, string.number), style = MaterialTheme.typography.labelSmall)
                    Text(string.openNote, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                    Text(openNote?.solfege ?: "", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Algorithm
        Text(stringResource(R.string.tarsos_test_algorithm), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            algorithmOptions.forEach { (option, label) ->
                FilterChip(
                    selected = algorithm == option,
                    onClick = { algorithm = option },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        // Minimum confidence
        Text(
            stringResource(R.string.tarsos_test_min_confidence, minConfidence),
            style = MaterialTheme.typography.titleMedium,
        )
        Slider(value = minConfidence, onValueChange = { minConfidence = it }, valueRange = 0f..1f)

        // Technical diagnostics
        Text(stringResource(R.string.tarsos_test_diagnostics), style = MaterialTheme.typography.titleMedium)
        DiagnosticRow(R.string.tarsos_test_volume, r?.let { "%.3f".format(it.rms) } ?: "—")
        LinearProgressIndicator(
            progress = { ((r?.rms ?: 0f) * 5f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        DiagnosticRow(
            R.string.tarsos_test_raw_frequency,
            r?.let { stringResource(R.string.tarsos_test_hz_value, it.frequencyHz) } ?: "—",
        )
        DiagnosticRow(R.string.tarsos_test_confidence, r?.let { "%.2f".format(it.probability) } ?: "—")
        DiagnosticRow(
            R.string.tarsos_test_analysis_time,
            r?.let { stringResource(R.string.tarsos_test_analysis_time_value, it.processingMs) } ?: "—",
        )
        DiagnosticRow(R.string.tarsos_test_analyses_per_second, if (running) "$readingsPerSecond" else "—")

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { reading = null; readingsPerSecond = 0; hasError = false; errorDetail = null },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.tarsos_test_clear)) }
    }
}

@Composable
private fun centsDescription(cents: Double): String = when {
    abs(cents) <= IN_TUNE_CENTS -> stringResource(R.string.tarsos_test_in_tune, cents)
    cents < 0 -> stringResource(R.string.tarsos_test_below, abs(cents))
    else -> stringResource(R.string.tarsos_test_above, cents)
}

/** Bar from -50 to +50 cents. The center is the note in tune. */
@Composable
private fun CentsMeter(cents: Double?) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val center = MaterialTheme.colorScheme.onSurface
    val marker = when {
        cents == null -> Color.Transparent
        abs(cents) <= IN_TUNE_CENTS -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val midY = size.height / 2
        drawLine(track, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 4f)
        drawLine(center, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 3f)
        if (cents != null) {
            val x = (size.width / 2) + (cents.coerceIn(-50.0, 50.0) / 50.0 * size.width / 2).toFloat()
            drawCircle(marker, radius = size.height / 2.5f, center = Offset(x, midY))
        }
    }
}

@Composable
private fun DiagnosticRow(@StringRes label: Int, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
