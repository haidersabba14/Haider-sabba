package com.haider.alakraf

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var root: FrameLayout
    private lateinit var chromeClient: WebChromeClient
    private var siteLoaded = false

    companion object {
        private const val RELEASE_VERSION = "2.0.0"
        private const val PREFS = "alakraf_release_notes"
        private const val PREF_SEEN_VERSION = "seen_version"
        private val BG = Color.rgb(12, 12, 12)
        private val PANEL = Color.rgb(27, 27, 27)
        private val GOLD = Color.rgb(196, 157, 91)
        private val WHITE = Color.rgb(245, 242, 235)
        private val MUTED = Color.rgb(184, 178, 166)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        root = FrameLayout(this).apply { setBackgroundColor(BG) }
        webView = WebView(this)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(GOLD)
        }
        root.addView(webView, FrameLayout.LayoutParams(-1, -1))
        root.addView(progress, FrameLayout.LayoutParams(-1, 6))

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            loadsImagesAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            useWideViewPort = true
            loadWithOverviewMode = true
            allowFileAccess = true
            allowContentAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                if (uri.scheme == "file") return false
                if (uri.host == "alakraf-library.pages.dev") {
                    val path = uri.path?.removePrefix("/")?.takeIf { it.isNotBlank() } ?: "index.html"
                    val suffix = buildString {
                        uri.encodedQuery?.let { append("?").append(it) }
                        uri.encodedFragment?.let { append("#").append(it) }
                    }
                    view?.loadUrl("file:///android_asset/site/$path$suffix")
                    return true
                }
                if (uri.scheme == "http" || uri.scheme == "https") {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                        return true
                    } catch (_: Exception) {
                        return false
                    }
                }
                return false
            }
        }

        chromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (fullscreenView != null) { callback?.onCustomViewHidden(); return }
                fullscreenView = view
                fullscreenCallback = callback
                webView.visibility = View.GONE
                progress.visibility = View.GONE
                root.addView(view, FrameLayout.LayoutParams(-1, -1))
                window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
            override fun onHideCustomView() {
                fullscreenView?.let { root.removeView(it) }
                fullscreenView = null
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCallback = null
                webView.visibility = View.VISIBLE
                window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
        }
        webView.webChromeClient = chromeClient

        if (savedInstanceState != null) {
            setContentView(root)
            webView.restoreState(savedInstanceState)
            siteLoaded = true
        } else {
            val seen = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_SEEN_VERSION, "")
            if (seen != RELEASE_VERSION) showWelcomeScreen() else openSite()
        }
    }

    private fun showWelcomeScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(BG)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        content.addView(TextView(this).apply {
            text = "AL-AKRAF ULTIMATE"
            textSize = 27f
            setTextColor(GOLD)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "الإصدار 2.0.0"
            textSize = 14f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(20))
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "اكتشف الجديد"
            textSize = 25f
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "تجربة جديدة للاستماع والمشاهدة واستكشاف أرشيف الشيخ حسين الأكرف."
            textSize = 16f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(24))
        }, matchWrap())

        addFeature(content, "🎧", "مكتبة صوتيات مطوّرة", "استمتع بالقصائد مع مشغل أسهل وتحكم أفضل.")
        addFeature(content, "🎬", "مكتبة فيديو MP4", "مشاهدة الفيديوهات مع ملء الشاشة واستكمال المشاهدة عند دعم الملف.")
        addFeature(content, "🗂️", "أرشيف وبحث", "استكشف المحتوى حسب التصنيف والسنة والمناسبة، وابحث بسرعة.")
        addFeature(content, "⬇️", "التحميل والأوفلاين", "إدارة الملفات المتاحة للتنزيل وتشغيل النسخ المحفوظة دون إنترنت.")
        addFeature(content, "⭐", "المفضلة وسجل التشغيل", "احتفظ بالمحتوى الذي تفضله وارجع إلى ما شاهدته أو استمعت إليه.")
        addFeature(content, "🌙", "واجهة محسّنة", "تجربة عربية RTL وتصميم متوافق مع أحجام الشاشات المختلفة.")
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val read = actionButton("قراءة المميزات") { showFeatureDetails() }
        page.addView(read, matchWrap(dp(12)))
        val skip = actionButton("تخطي") { markSeenAndOpen() }
        page.addView(skip, matchWrap(dp(8)),)
        setContentView(page)
    }

    private fun showFeatureDetails() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(22))
            setBackgroundColor(BG)
        }
        page.addView(TextView(this).apply {
            text = "مميزات الإصدار 2.0.0"
            textSize = 23f
            setTextColor(GOLD)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }, matchWrap())
        val scroll = ScrollView(this)
        val details = TextView(this).apply {
            text = "• مشغل صوتيات مع التحكم والتكرار وقوائم التشغيل.\n\n" +
                "• مشغل فيديو مع ملء الشاشة واستكمال المشاهدة حسب دعم المحتوى.\n\n" +
                "• تنظيم الأرشيف حسب السنوات والمناسبات والتصنيفات.\n\n" +
                "• بحث عن القصائد والإصدارات والمحتوى.\n\n" +
                "• المفضلة وسجل الاستماع والمشاهدة.\n\n" +
                "• إدارة التنزيلات والملفات المتاحة للاستخدام دون إنترنت.\n\n" +
                "• واجهة عربية محسّنة ودعم الشاشات المختلفة.\n\n" +
                "ملاحظة: ظهور هذه الميزة في شاشة التحديث لا يعني أن كل وظيفة أصبحت متاحة تلقائياً؛ بعض الوظائف تعتمد على دعم الموقع والملفات ومصدر المحتوى."
            textSize = 16f
            setTextColor(WHITE)
            setPadding(0, dp(18), 0, dp(18))
        }
        scroll.addView(details)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(actionButton("ابدأ الاستخدام") { markSeenAndOpen() }, matchWrap(dp(12)))
        page.addView(actionButton("تخطي") { markSeenAndOpen() }, matchWrap(dp(8)))
        setContentView(page)
    }

    private fun addFeature(parent: LinearLayout, emoji: String, title: String, description: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(PANEL)
        }
        card.addView(TextView(this).apply {
            text = "$emoji  $title"
            textSize = 17f
            setTextColor(GOLD)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }, matchWrap())
        card.addView(TextView(this).apply {
            text = description
            textSize = 14f
            setTextColor(MUTED)
            setPadding(0, dp(6), 0, 0)
        }, matchWrap())
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(10)
        parent.addView(card, params)
    }

    private fun actionButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.BLACK)
            backgroundTintList = android.content.res.ColorStateList.valueOf(GOLD)
            setOnClickListener { action() }
        }
    }

    private fun markSeenAndOpen() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(PREF_SEEN_VERSION, RELEASE_VERSION)
            .apply()
        openSite()
    }

    private fun openSite() {
        setContentView(root)
        if (!siteLoaded) {
            webView.loadUrl("file:///android_asset/site/index.html#home")
            siteLoaded = true
        }
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams {
        val params = LinearLayout.LayoutParams(-1, -2)
        if (top > 0) params.topMargin = top
        return params
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (fullscreenView != null) {
            chromeClient.onHideCustomView()
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
