package app.bardo.ui.components

/**
 * Builds the small web page that holds the YouTube player inside the app.
 *
 * YouTube refuses to play inside an Android WebView that sends no "referer" (error 153). So the page
 * is loaded with [BASE_URL] as its address and the player frame asks for `referrerpolicy="strict-origin"`:
 * YouTube then sees "https://app.bardo" as the site that is showing the video.
 * The player comes from youtube-nocookie.com, which does not keep cookies until the video plays.
 */
object YouTubeEmbed {
    /** The address the page pretends to have. It is never opened: it only names the app to YouTube. */
    const val BASE_URL = "https://app.bardo"

    /** A YouTube video id: 11 letters, digits, "-" or "_". */
    private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

    fun isValidId(videoId: String): Boolean = VIDEO_ID.matches(videoId)

    /** The normal YouTube page of the video, opened outside the app by "Abrir no YouTube". */
    fun watchUrl(videoId: String): String {
        require(isValidId(videoId)) { "Not a YouTube video id: $videoId" }
        return "https://www.youtube.com/watch?v=$videoId"
    }

    /** The player address: no related videos from other channels at the end, plays in the page, no full screen. */
    fun playerUrl(videoId: String): String {
        require(isValidId(videoId)) { "Not a YouTube video id: $videoId" }
        return "https://www.youtube-nocookie.com/embed/$videoId?playsinline=1&rel=0&fs=0"
    }

    /** The whole page: the player filling it, on a black background. */
    fun html(videoId: String): String = """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
        html, body { margin: 0; padding: 0; height: 100%; background: #000; overflow: hidden; }
        iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: 0; }
        </style>
        </head>
        <body>
        <iframe src="${playerUrl(videoId)}"
                referrerpolicy="strict-origin"
                allow="autoplay; encrypted-media; picture-in-picture"></iframe>
        </body>
        </html>
    """.trimIndent()
}
