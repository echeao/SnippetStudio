package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.BrandBlue
import java.io.File
import java.io.FileOutputStream

enum class PreviewBackground(val label: String, val bgHex: String, val textHex: String) {
    LIGHT("浅色", "#FFFFFF", "#1E293B"),
    DARK("深色", "#0F172A", "#F8FAFC"),
    TRANSPARENT("透明", "transparent", "#0F172A")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlPreviewView(
    htmlContent: String,
    modifier: Modifier = Modifier,
    previewBg: PreviewBackground = PreviewBackground.LIGHT,
    reloadTrigger: Int = 0,
    hasRoundedCorners: Boolean = true,
    hasBorder: Boolean = true,
    onToast: ((String) -> Unit)? = null
) {
    var isLoading by remember { mutableStateOf(true) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val processedHtml = remember(htmlContent, previewBg) {
        prepareHtml(htmlContent, previewBg)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let {
                it.stopLoading()
                it.destroy()
            }
            webViewRef = null
        }
    }

    LaunchedEffect(processedHtml, reloadTrigger) {
        webViewRef?.let { webView ->
            isLoading = true
            lastError = null
            webView.loadDataWithBaseURL(
                "https://snippetstudio.local/",
                processedHtml,
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    val shape = if (hasRoundedCorners) RoundedCornerShape(16.dp) else RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (hasRoundedCorners) Modifier.clip(shape) else Modifier)
            .then(
                if (hasBorder) Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    shape
                ) else Modifier
            )
            .background(
                when (previewBg) {
                    PreviewBackground.LIGHT -> Color(0xFFFFFFFF)
                    PreviewBackground.DARK -> Color(0xFF0F172A)
                    PreviewBackground.TRANSPARENT -> Color(0xFFF1F5F9)
                }
            )
            .testTag("html_preview_container")
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(0) // Transparent to let Compose container color show through
                    // Use software layer rendering to avoid virtualized GPU/MESA rendernode missing errors in emulator
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        setSupportZoom(true)
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        allowContentAccess = true
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            isLoading = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isLoading = false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                lastError = error?.description?.toString()
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            isLoading = false
                            lastError = "渲染进程已恢复"
                            try {
                                (view?.parent as? ViewGroup)?.removeView(view)
                                view?.destroy()
                            } catch (_: Exception) {}
                            webViewRef = null
                            return true
                        }
                    }

                    webViewRef = this
                    loadDataWithBaseURL(
                        "https://snippetstudio.local/",
                        processedHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Loading indicator
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = BrandBlue
                )
            }
        }

        // Error Message Banner if error occurs
        if (lastError != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "渲染提示: $lastError",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

/**
 * Ensures the HTML string is valid HTML5 with responsive viewport
 * and adheres to user-selected light/dark canvas if not explicitly overridden by the code.
 */
private fun prepareHtml(raw: String, bg: PreviewBackground): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        height: 90vh;
                        color: #94a3b8;
                        text-align: center;
                        margin: 0;
                    }
                </style>
            </head>
            <body>
                <div>
                    <h3 style="margin:0 0 6px 0; color:#64748b;">(空 HTML 内容)</h3>
                    <p style="margin:0; font-size:13px;">请在代码中添加 HTML 标签以实时预览</p>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    val hasHtmlTag = trimmed.contains("<html", ignoreCase = true) || trimmed.contains("<!DOCTYPE", ignoreCase = true)

    if (hasHtmlTag) {
        return raw
    }

    // Wrap snippet in a clean responsive container
    return """
        <!DOCTYPE html>
        <html lang="zh-CN">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                *, *::before, *::after {
                    box-sizing: border-box;
                }
                body {
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                    margin: 0;
                    padding: 16px;
                    background-color: ${bg.bgHex};
                    color: ${bg.textHex};
                    line-height: 1.6;
                    -webkit-font-smoothing: antialiased;
                }
            </style>
        </head>
        <body>
            $raw
        </body>
        </html>
    """.trimIndent()
}
