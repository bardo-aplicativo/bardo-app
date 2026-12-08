package app.bardo.ui.components

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.app.Activity
import android.content.ContextWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import kotlinx.coroutines.delay

/** If the player has not loaded after this long, the screen offers "Abrir no YouTube". */
private const val LOAD_TIMEOUT_MILLIS = 25_000L

/**
 * Plays a stretch of a YouTube video, filling the space it gets (decided on 2026-12-04, "Partes do
 * violão"). Uses YouTube's own player API in the phone's web view, without a new library, so the
 * app knows when the stretch ends ([onEnded]).
 *
 * YouTube's rules: nothing of the app is drawn over the player, and the player shows YouTube's own
 * controls. The page names the app to YouTube by its address ([YouTubeEmbed.BASE_URL]); without
 * that, YouTube refuses to play inside an app.
 *
 * If the video cannot play (no internet, or the owner does not allow other apps), the player gives
 * way to a message, "Abrir no YouTube" and, after that, "Já assisti" ([onWatchedOutside]).
 *
 * @param onReady called once the player loaded (used by the test on the emulator).
 * @param onPlaying called each time the video starts playing (used by the test on the emulator).
 * @param onError YouTube's error code, or -1 (no internet) or -2 (took too long).
 * @param autoplay false only in the emulator test: a playing video never lets the test runner rest.
 * @param webViewSetup extra settings of the web view, for the tests on the emulator.
 */
@SuppressLint("SetJavaScriptEnabled") // YouTube's player only works with JavaScript.
@Composable
fun YouTubeSegmentPlayer(
    videoId: String,
    title: String,
    startFraction: Double,
    endFraction: Double,
    onEnded: () -> Unit,
    onWatchedOutside: () -> Unit,
    modifier: Modifier = Modifier,
    startSeconds: Int? = null,
    endSeconds: Int? = null,
    onReady: () -> Unit = {},
    onPlaying: () -> Unit = {},
    onError: (Int) -> Unit = {},
    autoplay: Boolean = true,
    webViewSetup: (WebView) -> Unit = {},
) {
    val context = LocalContext.current
    var failed by remember(videoId) { mutableStateOf(false) }
    var ready by remember(videoId) { mutableStateOf(false) }
    var openedOutside by remember(videoId) { mutableStateOf(false) }
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnReady by rememberUpdatedState(onReady)
    val currentOnPlaying by rememberUpdatedState(onPlaying)
    val currentOnError by rememberUpdatedState(onError)

    LaunchedEffect(videoId, ready) {
        if (ready) return@LaunchedEffect
        delay(LOAD_TIMEOUT_MILLIS)
        if (!ready) {
            failed = true
            currentOnError(-2)
        }
    }

    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (failed) {
            Column(
                modifier = Modifier.padding(24.dp).widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.video_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = {
                    openedOutside = true
                    openOutside(context, Uri.parse(YouTubeEmbed.watchUrl(videoId)))
                }) {
                    Text(stringResource(Res.string.video_open_youtube), color = MaterialTheme.colorScheme.secondary)
                }
                if (openedOutside) {
                    TextButton(onClick = onWatchedOutside) {
                        Text(stringResource(Res.string.video_watched_outside), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        } else {
            // The web view goes straight onto the app's window, over everything, and not inside the
            // drawing of the screens: on some phones a web view drawn inside the screens stays black
            // (2026-12-05: sound but no picture, and no YouTube controls on a tap).
            Box(Modifier.fillMaxSize().testTag(PLAYER_TAG))
            val loading = stringResource(Res.string.video_loading)
            DisposableEffect(videoId, startFraction, endFraction, startSeconds, endSeconds, autoplay) {
                val activity = context.findActivity()
                val decor = activity?.window?.decorView as? FrameLayout
                if (decor == null) {
                    failed = true
                    return@DisposableEffect onDispose {}
                }
                val main = Handler(Looper.getMainLooper())
                val webView = WebView(activity).apply {
                    contentDescription = title
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // The stretch starts by itself when the screen opens.
                    settings.mediaPlaybackRequiresUserGesture = false
                    // Without this, Android's web view shows a black box in place of the video.
                    webChromeClient = FullScreenVideoClient(activity)
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) main.post { failed = true; currentOnError(-1) }
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            // A tap on the YouTube logo or title leaves the player: open it outside the app.
                            if (!request.isForMainFrame) return false
                            openOutside(context, request.url)
                            return true
                        }
                    }
                    addJavascriptInterface(
                        object : SegmentPlayerBridge {
                            @JavascriptInterface
                            override fun ready(value: Int) {
                                main.post { ready = true; currentOnReady() }
                            }

                            @JavascriptInterface
                            override fun playing(value: Int) {
                                main.post { currentOnPlaying() }
                            }

                            @JavascriptInterface
                            override fun ended(value: Int) {
                                main.post { currentOnEnded() }
                            }

                            @JavascriptInterface
                            override fun error(code: Int) {
                                main.post { failed = true; currentOnError(code) }
                            }
                        },
                        "Bardo",
                    )
                    webViewSetup(this)
                    val page = YouTubeEmbed.segmentHtml(
                        videoId, startFraction, endFraction, startSeconds, endSeconds, autoplay, loadingText = loading,
                    )
                    loadDataWithBaseURL(YouTubeEmbed.BASE_URL, page, "text/html", "utf-8", null)
                }
                decor.addView(webView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                webView.requestFocus()
                onDispose {
                    (webView.webChromeClient as? FullScreenVideoClient)?.close()
                    decor.removeView(webView)
                    webView.removeJavascriptInterface("Bardo")
                    webView.destroy()
                }
            }
        }
    }
}

@Composable
actual fun SegmentVideoPlayer(
    videoId: String,
    title: String,
    startFraction: Double,
    endFraction: Double,
    startSeconds: Int?,
    endSeconds: Int?,
    onEnded: () -> Unit,
    onWatchedOutside: () -> Unit,
    modifier: Modifier,
) = YouTubeSegmentPlayer(
    videoId = videoId,
    title = title,
    startFraction = startFraction,
    endFraction = endFraction,
    onEnded = onEnded,
    onWatchedOutside = onWatchedOutside,
    modifier = modifier,
    startSeconds = startSeconds,
    endSeconds = endSeconds,
)

/** Finds the player in tests. */
const val PLAYER_TAG = "youtube-player"

private fun openOutside(context: Context, uri: Uri) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No YouTube app and no browser on the phone: nothing else to open it with.
    }
}

/**
 * When the page puts the video in full screen, Android's web view moves the picture into a separate
 * view and leaves black in its place; the sound goes on. This shows that view over the whole app,
 * and takes it away when the video leaves full screen or the screen closes.
 */
private class FullScreenVideoClient(private val activity: Activity?) : WebChromeClient() {
    private var shown: View? = null
    private var callback: CustomViewCallback? = null

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        val decor = activity?.window?.decorView as? FrameLayout
        if (decor == null) {
            callback.onCustomViewHidden()
            return
        }
        close()
        decor.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        shown = view
        this.callback = callback
    }

    override fun onHideCustomView() = close()

    fun close() {
        val view = shown ?: return
        (view.parent as? ViewGroup)?.removeView(view)
        shown = null
        callback?.onCustomViewHidden()
        callback = null
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

