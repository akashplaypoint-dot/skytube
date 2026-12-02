package com.edureminder.skytube.feature.home

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.SystemClock
import android.view.MotionEvent
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.atomic.AtomicLong

@Composable
internal actual fun AdsterraAdPlatform(format: AdsterraFormat, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            val lastUserTouch = AtomicLong(0L)
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isHorizontalScrollBarEnabled = false
                isVerticalScrollBarEnabled = false
                isScrollbarFadingEnabled = true
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        lastUserTouch.set(SystemClock.elapsedRealtime())
                    }
                    false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        if (!request.isForMainFrame) return false
                        val uri = request.url
                        val wasTapped = request.hasGesture() && SystemClock.elapsedRealtime() - lastUserTouch.get() < 3_000L
                        if (wasTapped && (uri.scheme == "https" || uri.scheme == "http")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                        }
                        // Do not allow ad scripts to navigate the containing app view without a user gesture.
                        return true
                    }
                }
                loadDataWithBaseURL(
                    "https://bellnewyork.org/",
                    adHtml(format),
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
    )
}

private fun adHtml(format: AdsterraFormat): String = """
    <!doctype html>
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
        <meta charset="utf-8">
        <style>
          html, body { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background:transparent; }
          body { display:flex; align-items:center; justify-content:center; }
        </style>
      </head>
      <body>
        <script>
          atOptions = {
            'key': '${format.key}',
            'format': 'iframe',
            'height': ${format.height},
            'width': ${format.width},
            'params': {}
          };
        </script>
        <script data-cfasync="false" src="https://bellnewyork.org/22/${format.key}"></script>
      </body>
    </html>
""".trimIndent()
