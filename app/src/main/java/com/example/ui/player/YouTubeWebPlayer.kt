package com.example.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.YouTubeApiService
import com.example.ui.theme.BrandRed

private const val TAG_YT_WEB = "PlayTubeWebPlayer"

/**
 * Custom WebView that keeps YouTube media playing when background / screen-off playback is enabled,
 * while safely releasing visibility when disposing or detached so Chromium's renderer never crashes.
 */
class BackgroundAwareWebView(context: Context) : WebView(context) {
    var keepPlayingInBackground: Boolean = true
    var isDisposing: Boolean = false

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepPlayingInBackground && !isDisposing && isAttachedToWindow && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }
}

/**
 * Official YouTube IFrame Embedded Player using youtube-nocookie.com.
 * Handles WebView renderer crashes gracefully via onRenderProcessGone (auto software-layer fallback)
 * so Chromium renderer crashes never terminate the host Android app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebPlayer(
    youtubeVideoId: String,
    playbackSpeed: Float,
    backgroundPlayEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!YouTubeApiService.isValidYouTubeId(youtubeVideoId)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("Invalid YouTube video ID", color = Color.White)
        }
        return
    }

    val context = LocalContext.current
    // 0 = normal hardware-accelerated WebView, 1 = software-layer safe retry, >= 2 = clean fallback UI
    var crashCount by remember(youtubeVideoId) { mutableIntStateOf(0) }

    if (crashCount >= 2) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Video renderer paused on this device",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap Retry or open directly in YouTube.",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { crashCount = 0 },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://youtu.be/$youtubeVideoId"))
                                )
                            }
                        },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open YouTube", color = Color.White)
                    }
                }
            }
        }
        return
    }

    val useSoftwareFallback = crashCount == 1

    key(crashCount) {
        val webView = remember(context, crashCount) {
            BackgroundAwareWebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(AndroidColor.BLACK)
                if (useSoftwareFallback) {
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                }
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.setSupportZoom(false)
                settings.builtInZoomControls = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                settings.userAgentString =
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

                val blackPoster = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(AndroidColor.BLACK)
                }
                webChromeClient = object : WebChromeClient() {
                    override fun getDefaultVideoPoster(): Bitmap = blackPoster
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val safe = request?.url?.toString().orEmpty()
                        return !(safe.startsWith("https://www.youtube-nocookie.com/") ||
                            safe.startsWith("https://www.youtube.com/embed/") ||
                            safe.startsWith("https://m.youtube.com/"))
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        Log.w(
                            TAG_YT_WEB,
                            "WebView renderer gone (didCrash=${detail?.didCrash()}), recovering gracefully"
                        )
                        try {
                            (view as? BackgroundAwareWebView)?.isDisposing = true
                            (view?.parent as? ViewGroup)?.removeView(view)
                            view?.destroy()
                        } catch (_: Exception) {
                            // Safe teardown
                        }
                        crashCount += 1
                        // Return true so Android never terminates the host app process
                        return true
                    }
                }
            }
        }

        LaunchedEffect(backgroundPlayEnabled, webView) {
            webView.keepPlayingInBackground = backgroundPlayEnabled
        }

        LaunchedEffect(youtubeVideoId, webView) {
            val html = if (useSoftwareFallback) {
                buildLightweightYouTubeIframeHtml(youtubeVideoId)
            } else {
                buildYouTubeEmbedHtml(youtubeVideoId, playbackSpeed)
            }
            webView.loadDataWithBaseURL(
                "https://www.youtube-nocookie.com",
                html,
                "text/html",
                "UTF-8",
                null
            )
        }

        LaunchedEffect(playbackSpeed, webView) {
            if (!useSoftwareFallback) {
                val clamped = playbackSpeed.coerceIn(0.25f, 2.0f)
                webView.evaluateJavascript(
                    "if (window.setPlayTubeRate) { window.setPlayTubeRate($clamped); }",
                    null
                )
            }
        }

        DisposableEffect(webView) {
            onDispose {
                try {
                    webView.isDisposing = true
                    webView.stopLoading()
                    webView.onPause()
                    webView.webChromeClient = null
                    webView.webViewClient = WebViewClient()
                    webView.loadUrl("about:blank")
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView.removeAllViews()
                    webView.destroy()
                } catch (_: Exception) {
                    // Safe teardown
                }
            }
        }

        AndroidView(
            factory = { webView },
            modifier = modifier
        )
    }
}

private fun buildLightweightYouTubeIframeHtml(videoId: String): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { position: fixed; top: 0; left: 0; width: 100%; height: 100%; border: 0; }
            </style>
        </head>
        <body>
            <iframe
                src="https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&iv_load_policy=3"
                allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
                allowfullscreen>
            </iframe>
        </body>
        </html>
    """.trimIndent()
}

private fun buildYouTubeEmbedHtml(videoId: String, initialSpeed: Float): String {
    val clampedRate = initialSpeed.coerceIn(0.25f, 2.0f)
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    background-color: #000000;
                    overflow: hidden;
                }
                #player {
                    position: fixed;
                    top: 0;
                    left: 0;
                    width: 100%;
                    height: 100%;
                    border: 0;
                }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
                var ytPlayer = null;
                var pendingRate = $clampedRate;
                function onYouTubeIframeAPIReady() {
                    ytPlayer = new YT.Player('player', {
                        host: 'https://www.youtube-nocookie.com',
                        videoId: '$videoId',
                        playerVars: {
                            autoplay: 1,
                            playsinline: 1,
                            rel: 0,
                            modestbranding: 1,
                            iv_load_policy: 3,
                            fs: 1,
                            enablejsapi: 1,
                            origin: 'https://www.youtube-nocookie.com'
                        },
                        events: {
                            onReady: function(event) {
                                try {
                                    event.target.setPlaybackRate(pendingRate);
                                    event.target.playVideo();
                                } catch (e) {}
                            }
                        }
                    });
                }
                window.setPlayTubeRate = function(rate) {
                    pendingRate = rate;
                    if (ytPlayer && ytPlayer.setPlaybackRate) {
                        try { ytPlayer.setPlaybackRate(rate); } catch (e) {}
                    }
                };
            </script>
        </body>
        </html>
    """.trimIndent()
}
