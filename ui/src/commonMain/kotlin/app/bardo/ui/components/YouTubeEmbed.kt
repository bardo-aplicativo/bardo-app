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

    /**
     * YouTube's search for [query], opened outside the app: for a chord lesson whose video the team
     * has not chosen yet, so the student still finds a video of the chord.
     */
    fun searchUrl(query: String): String = "https://www.youtube.com/results?search_query=" + encodeQuery(query)

    /** Percent-encodes [text] as UTF-8 for a URL query; spaces become "+". */
    internal fun encodeQuery(text: String): String = buildString {
        text.encodeToByteArray().forEach { byte ->
            val b = byte.toInt() and 0xFF
            val c = b.toChar()
            when {
                c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c in "-_.~" -> append(c)
                c == ' ' -> append('+')
                else -> append('%').append("0123456789ABCDEF"[b shr 4]).append("0123456789ABCDEF"[b and 0xF])
            }
        }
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

    /**
     * A page with YouTube's own player API (www.youtube.com/iframe_api), which tells the app when the
     * video is ready, when it ends and when it fails, through the `Bardo` object the app gives the page
     * ([SegmentPlayerBridge]). Plays only a stretch of the video: from [startFraction] to [endFraction]
     * of its length, or from [startSeconds] to [endSeconds] when they are known (not null).
     * YouTube's own controls stay as they are: nothing of the app is drawn over the player.
     */
    fun segmentHtml(
        videoId: String,
        startFraction: Double,
        endFraction: Double,
        startSeconds: Int? = null,
        endSeconds: Int? = null,
        autoplay: Boolean = true,
        loadingText: String = "",
    ): String {
        require(isValidId(videoId)) { "Not a YouTube video id: $videoId" }
        require(startFraction in 0.0..1.0 && endFraction in 0.0..1.0 && startFraction < endFraction) { "Bad stretch" }
        return """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
        html, body { margin: 0; padding: 0; height: 100%; background: #000; overflow: hidden; }
        #player { position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: 0; z-index: 1; }
        #loading { position: absolute; top: 50%; width: 100%; text-align: center; color: #bbb; font: 16px sans-serif; z-index: 0; }
        </style>
        </head>
        <body>
        <div id="loading">${escapeHtml(loadingText)}</div>
        <div id="player"></div>
        <script>
        var START_F = $startFraction, END_F = $endFraction;
        var START_S = ${startSeconds ?: -1}, END_S = ${endSeconds ?: -1};
        var AUTOPLAY = $autoplay;
        var player = null, segStart = null, segEnd = null, finished = false;
        function tell(name, value) { try { if (window.Bardo) Bardo[name](value === undefined ? 0 : value); } catch (e) {} }
        function measure() {
          if (segEnd !== null) return true;
          var d = player.getDuration();
          if (!d) return false;
          segStart = START_S >= 0 ? START_S : d * START_F;
          segEnd = END_S >= 0 ? END_S : d * END_F;
          if (segEnd > d - 0.5) segEnd = Infinity; // the stretch goes to the end: wait for "ended"
          return true;
        }
        function finish() { if (finished) return; finished = true; tell('ended'); }
        function watch() {
          if (!player || finished || !player.getCurrentTime) return;
          if (!measure()) return;
          if (segEnd !== Infinity && player.getCurrentTime() >= segEnd - 0.25) { player.pauseVideo(); finish(); }
        }
        function onYouTubeIframeAPIReady() {
          player = new YT.Player('player', {
            host: 'https://www.youtube-nocookie.com',
            videoId: '$videoId',
            width: '100%', height: '100%',
            playerVars: { playsinline: 1, rel: 0, fs: 0, autoplay: AUTOPLAY ? 1 : 0, start: ${startSeconds ?: 0} },
            events: {
              onReady: function () {
                tell('ready');
                if (!AUTOPLAY) return;
                if (measure() && segStart > 1) player.seekTo(segStart, true);
                player.playVideo();
              },
              onStateChange: function (e) {
                if (e.data === 1) tell('playing');
                if (e.data === 1 && segStart === null && measure() && segStart > 1 && player.getCurrentTime() < segStart - 1) {
                  player.seekTo(segStart, true);
                }
                if (e.data === 0) finish();
              },
              onError: function (e) { tell('error', e.data); }
            }
          });
          setInterval(watch, 400);
        }
        var tag = document.createElement('script');
        tag.src = 'https://www.youtube.com/iframe_api';
        tag.onerror = function () { tell('error', -1); };
        document.head.appendChild(tag);
        </script>
        </body>
        </html>
        """.trimIndent()
    }

    /** Text that goes into the page as text, never as HTML. */
    private fun escapeHtml(text: String) =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
