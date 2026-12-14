package app.bardo.ui.sound

/**
 * Reads the app's sound files: WAV with 16-bit samples (the format of `ui/src/commonMain/sounds`).
 * Stereo is mixed down to mono. No library: a WAV file is a short header and the samples.
 */
object WavFile {
    /** The samples, from −1 to 1, and how many per second. */
    class Pcm(val samples: FloatArray, val sampleRate: Int)

    fun decode(bytes: ByteArray): Pcm {
        require(bytes.size >= 12 && text(bytes, 0) == "RIFF" && text(bytes, 8) == "WAVE") { "not a WAV file" }
        var channels = 0
        var sampleRate = 0
        var bits = 0
        var at = 12
        while (at + 8 <= bytes.size) {
            val id = text(bytes, at)
            val size = int32(bytes, at + 4)
            val body = at + 8
            when (id) {
                "fmt " -> {
                    require(int16(bytes, body) == PCM) { "only plain PCM WAV files" }
                    channels = int16(bytes, body + 2)
                    sampleRate = int32(bytes, body + 4)
                    bits = int16(bytes, body + 14)
                }
                "data" -> {
                    require(bits == 16 && channels in 1..2) { "only 16-bit mono or stereo" }
                    val frames = minOf(size, bytes.size - body) / (2 * channels)
                    val samples = FloatArray(frames) { f ->
                        var sum = 0
                        for (c in 0 until channels) sum += int16Signed(bytes, body + 2 * (f * channels + c))
                        sum / (channels * 32768f)
                    }
                    return Pcm(samples, sampleRate)
                }
            }
            at = body + size + (size and 1)
        }
        error("WAV file without samples")
    }

    private const val PCM = 1

    private fun text(b: ByteArray, at: Int) = (0 until 4).map { b[at + it].toInt().toChar() }.joinToString("")
    private fun int16(b: ByteArray, at: Int) = (b[at].toInt() and 0xFF) or ((b[at + 1].toInt() and 0xFF) shl 8)
    private fun int16Signed(b: ByteArray, at: Int) = int16(b, at).toShort().toInt()
    private fun int32(b: ByteArray, at: Int) = int16(b, at) or (int16(b, at + 2) shl 16)
}
