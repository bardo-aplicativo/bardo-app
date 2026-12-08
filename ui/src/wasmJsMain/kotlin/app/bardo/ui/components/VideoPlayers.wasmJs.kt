package app.bardo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.platform.WebBack
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.back
import app.bardo.ui.resources.video_loading
import app.bardo.ui.resources.video_open_youtube
import app.bardo.ui.resources.video_unavailable
import app.bardo.ui.resources.video_watched_outside
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** If the player has not loaded after this long, the screen offers "Abrir no YouTube". */
private const val LOAD_TIMEOUT_MILLIS = 25_000L

/**
 * The site's video in a lesson: YouTube's frame (youtube-nocookie.com, as on Android) laid over the
 * place the screen keeps for it. The page's own address names the site to YouTube.
 */
@Composable
actual fun YouTubeVideoPlayer(videoId: String, title: String, modifier: Modifier) {
    val density = LocalDensity.current.density
    val frame = remember(videoId) { createInlineFrame(YouTubeEmbed.playerUrl(videoId), title) }
    DisposableEffect(frame) { onDispose { removeElement(frame) } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black).onGloballyPositioned { c ->
                val clip = c.boundsInWindow()
                val full = c.positionInWindow()
                placeFrame(
                    frame,
                    clip.left / density, clip.top / density, clip.width / density, clip.height / density,
                    (full.x - clip.left) / density, (full.y - clip.top) / density,
                    c.size.width / density, c.size.height / density,
                )
            },
        )
        TextButton(onClick = { openInNewTab(YouTubeEmbed.watchUrl(videoId)) }) {
            Text(stringResource(Res.string.video_open_youtube))
        }
    }
}

/**
 * The tutorial video of the site, over the whole window, with YouTube's player API, like the Android
 * YouTubeSegmentPlayer. Above the player there is a "Voltar" bar (nothing is drawn over the player).
 */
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
) {
    require(YouTubeEmbed.isValidId(videoId)) { "Not a YouTube video id: $videoId" }
    var failed by remember(videoId) { mutableStateOf(false) }
    var ready by remember(videoId) { mutableStateOf(false) }
    var openedOutside by remember(videoId) { mutableStateOf(false) }
    val currentOnEnded by rememberUpdatedState(onEnded)
    val backLabel = stringResource(Res.string.back)
    val loading = stringResource(Res.string.video_loading)

    LaunchedEffect(videoId, ready) {
        if (ready) return@LaunchedEffect
        delay(LOAD_TIMEOUT_MILLIS)
        if (!ready) failed = true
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
                    openInNewTab(YouTubeEmbed.watchUrl(videoId))
                }) {
                    Text(stringResource(Res.string.video_open_youtube), color = MaterialTheme.colorScheme.secondary)
                }
                if (openedOutside) {
                    TextButton(onClick = onWatchedOutside) {
                        Text(stringResource(Res.string.video_watched_outside), color = MaterialTheme.colorScheme.secondary)
                    }
                }
                // The site has no Back button of its own on screen: the same "Voltar" as over the player.
                TextButton(onClick = { WebBack.press() }) {
                    Text(backLabel, color = Color.White)
                }
            }
        } else {
            Box(Modifier.fillMaxSize())
            DisposableEffect(videoId, startFraction, endFraction, startSeconds, endSeconds) {
                val handle = openSegmentPlayer(
                    videoId = videoId,
                    title = title,
                    startFraction = startFraction,
                    endFraction = endFraction,
                    startSeconds = startSeconds ?: -1,
                    endSeconds = endSeconds ?: -1,
                    backLabel = backLabel,
                    loadingText = loading,
                    onReady = { ready = true },
                    onEnded = { currentOnEnded() },
                    onError = { failed = true },
                    onBack = { WebBack.press() },
                )
                onDispose { closeSegmentPlayer(handle) }
            }
        }
    }
}

private fun createInlineFrame(src: String, title: String): JsAny = js(
    """(() => {
        const box = document.createElement('div');
        box.style.cssText = 'position:fixed;overflow:hidden;z-index:5;left:0;top:0;width:0;height:0;';
        const f = document.createElement('iframe');
        f.src = src;
        f.title = title;
        f.referrerPolicy = 'strict-origin';
        f.allow = 'autoplay; encrypted-media; picture-in-picture';
        f.style.cssText = 'position:absolute;border:0;';
        box.appendChild(f);
        document.body.appendChild(box);
        return box;
    })()"""
)

private fun placeFrame(
    box: JsAny,
    left: Float, top: Float, width: Float, height: Float,
    dx: Float, dy: Float, fullWidth: Float, fullHeight: Float,
): Unit = js(
    """{
        const root = document.getElementById('bardo');
        const r = root ? root.getBoundingClientRect() : { left: 0, top: 0 };
        box.style.left = (r.left + left) + 'px';
        box.style.top = (r.top + top) + 'px';
        box.style.width = width + 'px';
        box.style.height = height + 'px';
        const f = box.firstChild;
        f.style.left = dx + 'px';
        f.style.top = dy + 'px';
        f.style.width = fullWidth + 'px';
        f.style.height = fullHeight + 'px';
    }"""
)

private fun removeElement(element: JsAny): Unit = js("{ if (element.parentNode) element.parentNode.removeChild(element); }")

private fun openInNewTab(url: String): Unit = js("{ window.open(url, '_blank', 'noopener'); }")

/** Opens the full-window player; [closeSegmentPlayer] takes the handle it returns. */
private fun openSegmentPlayer(
    videoId: String,
    title: String,
    startFraction: Double,
    endFraction: Double,
    startSeconds: Int,
    endSeconds: Int,
    backLabel: String,
    loadingText: String,
    onReady: () -> Unit,
    onEnded: () -> Unit,
    onError: () -> Unit,
    onBack: () -> Unit,
): JsAny = js(
    """(() => {
        const h = { closed: false, player: null, timer: null, finished: false, segStart: null, segEnd: null };
        const overlay = document.createElement('div');
        overlay.style.cssText = 'position:fixed;inset:0;z-index:10;background:#000;display:flex;flex-direction:column;';
        overlay.setAttribute('role', 'dialog');
        overlay.setAttribute('aria-label', title);
        const bar = document.createElement('div');
        bar.style.cssText = 'flex:0 0 auto;display:flex;align-items:center;padding:6px 8px;background:#000;';
        const back = document.createElement('button');
        back.textContent = '← ' + backLabel;
        back.style.cssText = 'font:600 16px sans-serif;color:#fff;background:transparent;border:1px solid #666;border-radius:20px;padding:8px 16px;cursor:pointer;';
        back.onclick = () => onBack();
        bar.appendChild(back);
        const stage = document.createElement('div');
        stage.style.cssText = 'flex:1 1 auto;position:relative;';
        const loading = document.createElement('div');
        loading.textContent = loadingText;
        loading.style.cssText = 'position:absolute;top:50%;width:100%;text-align:center;color:#bbb;font:16px sans-serif;';
        const slot = document.createElement('div');
        slot.style.cssText = 'position:absolute;inset:0;';
        const target = document.createElement('div');
        slot.appendChild(target);
        stage.appendChild(loading);
        stage.appendChild(slot);
        overlay.appendChild(bar);
        overlay.appendChild(stage);
        document.body.appendChild(overlay);
        h.overlay = overlay;

        const measure = () => {
          if (h.segEnd !== null) return true;
          const d = h.player.getDuration();
          if (!d) return false;
          h.segStart = startSeconds >= 0 ? startSeconds : d * startFraction;
          h.segEnd = endSeconds >= 0 ? endSeconds : d * endFraction;
          if (h.segEnd > d - 0.5) h.segEnd = Infinity;
          return true;
        };
        const finish = () => { if (h.finished || h.closed) return; h.finished = true; onEnded(); };
        const watch = () => {
          if (!h.player || h.finished || h.closed || !h.player.getCurrentTime) return;
          if (!measure()) return;
          if (h.segEnd !== Infinity && h.player.getCurrentTime() >= h.segEnd - 0.25) { h.player.pauseVideo(); finish(); }
        };
        const create = () => {
          if (h.closed) return;
          h.player = new YT.Player(target, {
            host: 'https://www.youtube-nocookie.com',
            videoId: videoId,
            width: '100%', height: '100%',
            playerVars: { playsinline: 1, rel: 0, fs: 0, autoplay: 1, start: startSeconds >= 0 ? startSeconds : 0, origin: window.location.origin },
            events: {
              onReady: () => {
                if (h.closed) return;
                onReady();
                if (measure() && h.segStart > 1) h.player.seekTo(h.segStart, true);
                h.player.playVideo();
              },
              onStateChange: (e) => {
                if (h.closed) return;
                if (e.data === 1 && h.segStart === null && measure() && h.segStart > 1 && h.player.getCurrentTime() < h.segStart - 1) {
                  h.player.seekTo(h.segStart, true);
                }
                if (e.data === 0) finish();
              },
              onError: () => { if (!h.closed) onError(); },
            },
          });
          const frame = slot.querySelector('iframe');
          if (frame) frame.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;border:0;';
          h.timer = setInterval(watch, 400);
        };
        if (window.YT && window.YT.Player) {
          create();
        } else {
          const waiting = window.bardoYouTubeWaiting || (window.bardoYouTubeWaiting = []);
          waiting.push(create);
          if (!window.bardoYouTubeLoading) {
            window.bardoYouTubeLoading = true;
            const previous = window.onYouTubeIframeAPIReady;
            window.onYouTubeIframeAPIReady = () => {
              if (previous) previous();
              (window.bardoYouTubeWaiting || []).splice(0).forEach((f) => f());
            };
            const tag = document.createElement('script');
            tag.src = 'https://www.youtube.com/iframe_api';
            tag.onerror = () => { window.bardoYouTubeLoading = false; if (!h.closed) onError(); };
            document.head.appendChild(tag);
          }
        }
        return h;
    })()"""
)

private fun closeSegmentPlayer(h: JsAny): Unit = js(
    """{
        h.closed = true;
        if (h.timer) clearInterval(h.timer);
        try { if (h.player && h.player.destroy) h.player.destroy(); } catch (e) {}
        if (h.overlay && h.overlay.parentNode) h.overlay.parentNode.removeChild(h.overlay);
    }"""
)
