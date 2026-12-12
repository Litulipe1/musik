package com.example.floatingsecure.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.model.WebServiceItem
import com.example.floatingsecure.theme.AppTheme

@SuppressLint("SetJavaScriptEnabled")
class AiBrowserView(
    context: Context,
    private val prefs: PrefsManager
) : FrameLayout(context) {

    val webView: WebView
    private val progressBar: ProgressBar
    private val errorContainer: LinearLayout
    private val errorText: TextView
    private var currentActiveUrl: String = WebServiceItem.GOOGLE_SEARCH.url

    var onPageTitleChanged: ((String) -> Unit)? = null

    init {
        val colors = AppTheme.palette(context)

        webView = WebView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                setGeolocationEnabled(false)
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                userAgentString = settings.userAgentString.replace("; wv", "")
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        }

        progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, AppTheme.dp(context, 3)).apply {
                gravity = Gravity.TOP
            }
            max = 100
            visibility = View.GONE
        }

        errorContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(AppTheme.dp(context, 24), AppTheme.dp(context, 24), AppTheme.dp(context, 24), AppTheme.dp(context, 24))
            setBackgroundColor(colors.surface)
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        errorText = TextView(context).apply {
            text = "Halaman gagal dimuat."
            setTextColor(colors.textPrimary)
            textSize = 14f
            gravity = Gravity.CENTER
        }

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(context, 14)
            layoutParams = lp
        }

        val retryButton = TextView(context).apply {
            text = "Muat Ulang"
            setTextColor(colors.accentText)
            setTypeface(null, Typeface.BOLD)
            textSize = 13f
            background = AppTheme.roundedBox(context, colors.accent, radiusDp = 10f)
            setPadding(AppTheme.dp(context, 16), AppTheme.dp(context, 10), AppTheme.dp(context, 16), AppTheme.dp(context, 10))
            setOnClickListener { reload() }
        }

        val externalFallbackButton = TextView(context).apply {
            text = "Buka di Browser"
            setTextColor(colors.textPrimary)
            setTypeface(null, Typeface.BOLD)
            textSize = 13f
            background = AppTheme.roundedBox(context, colors.surfaceElevated, colors.border, radiusDp = 10f)
            setPadding(AppTheme.dp(context, 16), AppTheme.dp(context, 10), AppTheme.dp(context, 16), AppTheme.dp(context, 10))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.marginStart = AppTheme.dp(context, 8)
            layoutParams = lp
            setOnClickListener { openCurrentInExternalBrowser() }
        }

        actionRow.addView(retryButton)
        actionRow.addView(externalFallbackButton)

        errorContainer.addView(errorText)
        errorContainer.addView(actionRow)

        addView(webView)
        addView(progressBar)
        addView(errorContainer)

        setupClients()
    }

    private fun setupClients() {
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onPageTitleChanged?.invoke(title)
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return true
                val scheme = uri.scheme?.lowercase() ?: return true

                if (scheme == "intent" || scheme == "geo" || scheme == "vnd.youtube") {
                    openUriExternally(uri)
                    return true
                }

                if (scheme != "https") return true

                if (prefs.strictDomainGuard && !isTrustedHost(uri)) {
                    currentActiveUrl = uri.toString()
                    errorText.text = "Tautan berada di luar domain resmi Google/AI (${uri.host}). Buka di browser eksternal jika diperlukan."
                    errorContainer.visibility = View.VISIBLE
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                errorContainer.visibility = View.GONE
                if (!url.isNullOrBlank() && url.startsWith("https://")) {
                    currentActiveUrl = url
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    errorText.text = if (!isNetworkAvailable()) {
                        "Tidak ada koneksi internet aktif."
                    } else {
                        "Gagal memuat halaman (${error?.description ?: "Timeout"})."
                    }
                    errorContainer.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun isTrustedHost(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        return TRUSTED_DOMAIN_SUFFIXES.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
    }

    fun loadService(service: WebServiceItem) {
        currentActiveUrl = service.url
        errorContainer.visibility = View.GONE
        webView.onResume()
        webView.loadUrl(service.url)
    }

    fun openCurrentInExternalBrowser() {
        val target = webView.url?.takeIf { it.startsWith("https://") } ?: currentActiveUrl
        openUriExternally(Uri.parse(target))
    }

    private fun openUriExternally(uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ditemukan aplikasi untuk membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    fun pauseBrowser() {
        webView.onPause()
    }

    fun resumeBrowser() {
        webView.onResume()
    }

    fun goBack(): Boolean {
        return if (webView.canGoBack()) {
            webView.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(): Boolean {
        return if (webView.canGoForward()) {
            webView.goForward()
            true
        } else {
            false
        }
    }

    fun reload() {
        errorContainer.visibility = View.GONE
        webView.reload()
    }

    fun clearBrowsingData() {
        webView.clearHistory()
        webView.clearCache(true)
        webView.clearFormData()
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun destroyBrowser(wipeSession: Boolean) {
        webView.stopLoading()
        if (wipeSession) {
            clearBrowsingData()
        }
        webView.loadUrl("about:blank")
        webView.removeAllViews()
        webView.destroy()
    }

    companion object {
        private val TRUSTED_DOMAIN_SUFFIXES = listOf(
            "google.com",
            "google.co.id",
            "gstatic.com",
            "googleapis.com",
            "googleusercontent.com",
            "youtube.com",
            "youtu.be",
            "ytimg.com",
            "googlevideo.com",
            "chatgpt.com",
            "openai.com",
            "auth0.com",
            "cloudflare.com"
        )
    }
}
