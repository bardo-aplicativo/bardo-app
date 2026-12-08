package app.bardo.ui.components

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.bardo.ui.resources.*

/**
 * Plays a YouTube video inside the app (decided on 2026-12-01, CLAUDE.md section 11).
 *
 * Uses the phone's own web view: no new library. It needs internet. If the video cannot load
 * (no internet, or the owner does not allow it inside other apps), the student still has
 * "Abrir no YouTube", which opens the same video outside the Bardo.
 *
 * [title] is read by the screen reader in place of the player.
 */
@SuppressLint("SetJavaScriptEnabled") // The YouTube player only works with JavaScript.
@Composable
actual fun YouTubeVideoPlayer(videoId: String, title: String, modifier: Modifier) {
    val context = LocalContext.current
    var failed by remember(videoId) { mutableStateOf(false) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (failed) {
            Text(stringResource(Res.string.video_unavailable), style = MaterialTheme.typography.bodyLarge)
        } else {
            AndroidView(
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        contentDescription = title
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        // Without this, Android's web view shows a black box in place of the video.
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                // Only the player itself failing counts, not a small file inside it.
                                if (request.isForMainFrame || request.url.path.orEmpty().startsWith("/embed/")) failed = true
                            }

                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                // A tap on the YouTube logo or title leaves the player: open it outside the app.
                                if (!request.isForMainFrame) return false
                                openOutside(context, request.url)
                                return true
                            }
                        }
                        loadDataWithBaseURL(YouTubeEmbed.BASE_URL, YouTubeEmbed.html(videoId), "text/html", "utf-8", null)
                    }
                },
                onRelease = { webView -> webView.destroy() },
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
        }
        TextButton(onClick = { openOutside(context, Uri.parse(YouTubeEmbed.watchUrl(videoId))) }) {
            Text(stringResource(Res.string.video_open_youtube))
        }
    }
}

private fun openOutside(context: Context, uri: Uri) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No YouTube app and no browser on the phone: nothing else to open it with.
    }
}
