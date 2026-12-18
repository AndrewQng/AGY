package com.agust.agy

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var root: View
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var splashOverlay: View
    private lateinit var errorOverlay: View
    private lateinit var errorMessage: TextView

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var hasCompletedInitialLoad = false
    private var hasLoadError = false
    private lateinit var defaultMobileUserAgent: String

    private val prefs by lazy {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback ?: return@registerForActivityResult
        filePathCallback = null
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        callback.onReceiveValue(uris)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        splashOverlay = findViewById(R.id.splashOverlay)
        errorOverlay = findViewById(R.id.errorOverlay)
        errorMessage = findViewById(R.id.errorMessage)

        configureSystemBars()

        configureWebView()
        setupControls()
        setupBackNavigation()

        val initialUrl = resolveInitialUrl(intent)
        loadTargetUrl(initialUrl)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val deepLink = intent.data?.toString()
        if (!deepLink.isNullOrBlank() && isValidHttpUrl(deepLink)) {
            loadTargetUrl(deepLink)
        }
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onStop() {
        super.onStop()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        CookieManager.getInstance().flush()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
        super.onDestroy()
    }

    private fun configureSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.setBackgroundColor(Color.parseColor("#09090B"))

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportZoom(true)
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

        // Strip Android WebView markers ("; wv" and "Version/X.X") so web apps & OAuth treat it as Chrome
        defaultMobileUserAgent = buildSanitizedMobileUserAgent(settings.userAgentString)
        applyUserAgentMode()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url ?: return false
                return handleUriNavigation(uri)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                hasLoadError = false
                if (hasCompletedInitialLoad) {
                    progressBar.visibility = View.VISIBLE
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                CookieManager.getInstance().flush()

                if (!hasLoadError) {
                    errorOverlay.visibility = View.GONE
                }
                if (!hasCompletedInitialLoad) {
                    hasCompletedInitialLoad = true
                    splashOverlay.animate()
                        .alpha(0f)
                        .setDuration(220L)
                        .withEndAction { splashOverlay.visibility = View.GONE }
                        .start()
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    hasLoadError = true
                    progressBar.visibility = View.GONE
                    splashOverlay.visibility = View.GONE
                    errorMessage.text = error.description?.toString()
                        ?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.error_subtitle)
                    errorOverlay.visibility = View.VISIBLE
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress in 1..99) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    filePathCallback = null
                    false
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val popupWebView = WebView(this@MainActivity).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setSupportMultipleWindows(false)
                    settings.userAgentString = this@MainActivity.webView.settings.userAgentString
                }
                val popupDialog = Dialog(
                    this@MainActivity,
                    android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen
                )
                popupDialog.setContentView(popupWebView)

                popupWebView.webChromeClient = object : WebChromeClient() {
                    override fun onCloseWindow(window: WebView?) {
                        popupDialog.dismiss()
                    }
                }
                popupWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        popup: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        val uri = request.url ?: return false
                        val host = uri.host?.lowercase().orEmpty()
                        if (isInAppHost(host)) {
                            popupDialog.dismiss()
                            this@MainActivity.webView.loadUrl(uri.toString())
                            return true
                        }
                        return handleUriNavigation(uri)
                    }
                }

                popupDialog.setOnDismissListener {
                    popupWebView.destroy()
                }
                popupDialog.show()

                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                transport.webView = popupWebView
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    private fun setupControls() {
        findViewById<TextView>(R.id.btnRetry).setOnClickListener {
            hasLoadError = false
            errorOverlay.visibility = View.GONE
            val current = webView.url ?: getHomeUrl()
            loadTargetUrl(current)
        }

        findViewById<TextView>(R.id.btnOpenBrowser).setOnClickListener {
            openInCustomTab(webView.url ?: getHomeUrl())
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun applyUserAgentMode() {
        webView.settings.userAgentString = defaultMobileUserAgent
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = false
    }

    private fun buildSanitizedMobileUserAgent(rawUa: String): String {
        return rawUa
            .replace("; wv", "")
            .replace(Regex("\\sVersion/\\d+(?:\\.\\d+)*"), "")
            .trim()
    }

    private fun resolveInitialUrl(intent: Intent?): String {
        val deepLink = intent?.data?.toString()
        if (!deepLink.isNullOrBlank() && isValidHttpUrl(deepLink)) {
            return deepLink
        }
        return getHomeUrl()
    }

    private fun getHomeUrl(): String {
        return prefs.getString(KEY_LAST_URL, null)
            ?.takeIf { isValidHttpUrl(it) }
            ?: getString(R.string.remote_control_url)
    }

    private fun loadTargetUrl(url: String) {
        hasLoadError = false
        errorOverlay.visibility = View.GONE
        webView.loadUrl(url)
    }

    private fun handleUriNavigation(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "http" || scheme == "https") {
            val host = uri.host?.lowercase().orEmpty()
            return if (isInAppHost(host)) {
                false
            } else {
                openInCustomTab(uri.toString())
                true
            }
        }
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: Exception) {
            true
        }
    }

    private fun isInAppHost(host: String): Boolean {
        if (host.isBlank()) return false
        return host == "antigravity.google.com" ||
            host.endsWith(".antigravity.google.com") ||
            host == "antigravity.google" ||
            host.endsWith(".antigravity.google") ||
            host == "accounts.google.com" ||
            host.endsWith(".google.com") ||
            host.endsWith(".googleusercontent.com") ||
            host.endsWith(".gstatic.com")
    }

    private fun openInCustomTab(url: String) {
        try {
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(Color.parseColor("#09090B"))
                .setNavigationBarColor(Color.parseColor("#09090B"))
                .build()
            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
                .setShowTitle(true)
                .build()
            customTabsIntent.launchUrl(this, Uri.parse(url))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                Toast.makeText(this, R.string.toast_invalid_url, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isValidHttpUrl(url: String): Boolean {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        return (scheme == "https" || scheme == "http") && !parsed.host.isNullOrBlank()
    }

    companion object {
        private const val PREFS_NAME = "agy_prefs"
        private const val KEY_LAST_URL = "last_url"
    }
}
