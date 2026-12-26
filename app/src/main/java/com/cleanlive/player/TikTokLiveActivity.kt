package com.cleanlive.player

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cleanlive.player.databinding.ActivityTiktokLiveBinding

class TikTokLiveActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTiktokLiveBinding
    private val uiHandler = Handler(Looper.getMainLooper())
    private var cleanModeEnabled = true
    private var isMuted = false
    private var zoomIndex = 0
    private val zoomLevels = floatArrayOf(1.0f, 1.15f, 1.3f, 1.45f)
    private var isLandscape = false

    private val hideControlsRunnable = Runnable {
        binding.controlPill.animate().alpha(0f).setDuration(250).withEndAction {
            binding.controlPill.visibility = View.GONE
            binding.btnShowControls.visibility = View.VISIBLE
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityTiktokLiveBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cleanModeEnabled = intent.getBooleanExtra(EXTRA_AUTO_CLEAN, true)
        val targetUrl = intent.getStringExtra(EXTRA_URL) ?: "https://www.tiktok.com/live"

        enterImmersiveMode()
        setupWebView()
        setupControls()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })

        binding.webView.loadUrl(targetUrl)
        scheduleHideControls()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(binding.webView, true)

        binding.webView.setBackgroundColor(Color.BLACK)
        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            // Desktop Chrome UA delivers the most reliable TikTok Live web player
            userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }

        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.progressBar.progress = newProgress
                binding.progressBar.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString().orEmpty()
                return !(url.startsWith("http://") || url.startsWith("https://"))
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (cleanModeEnabled) {
                    applyCleanModeScript(true)
                    // Re-apply after dynamic React player finishes mounting
                    uiHandler.postDelayed({ applyCleanModeScript(true) }, 1800)
                    uiHandler.postDelayed({ applyCleanModeScript(true) }, 4000)
                }
                if (isMuted) {
                    applyMuteScript(true)
                }
            }
        }
    }

    private fun setupControls() {
        updateCleanLabel()

        binding.btnShowControls.setOnClickListener {
            showControls()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnCleanToggle.setOnClickListener {
            cleanModeEnabled = !cleanModeEnabled
            updateCleanLabel()
            applyCleanModeScript(cleanModeEnabled)
            Toast.makeText(
                this,
                if (cleanModeEnabled) R.string.clean_mode_on else R.string.clean_mode_off,
                Toast.LENGTH_SHORT
            ).show()
            scheduleHideControls()
        }

        binding.btnZoom.setOnClickListener {
            zoomIndex = (zoomIndex + 1) % zoomLevels.size
            val scale = zoomLevels[zoomIndex]
            binding.webView.scaleX = scale
            binding.webView.scaleY = scale
            binding.btnZoom.text = "${(scale * 100).toInt()}%"
            scheduleHideControls()
        }

        binding.btnMute.setOnClickListener {
            isMuted = !isMuted
            applyMuteScript(isMuted)
            binding.btnMute.text = if (isMuted) "Muted" else "Sound"
            scheduleHideControls()
        }

        binding.btnRotate.setOnClickListener {
            isLandscape = !isLandscape
            requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            scheduleHideControls()
        }

        binding.btnReload.setOnClickListener {
            binding.webView.reload()
            scheduleHideControls()
        }
    }

    private fun updateCleanLabel() {
        binding.btnCleanToggle.setTextColor(
            getColor(if (cleanModeEnabled) R.color.accent_cyan else R.color.text_secondary)
        )
        binding.btnCleanToggle.text = if (cleanModeEnabled) "Clean" else "Normal"
    }

    private fun applyCleanModeScript(enable: Boolean) {
        val js = if (enable) {
            """
            (function() {
              const styleId = 'cleanlive-fullscreen-style';
              let style = document.getElementById(styleId);
              if (!style) {
                style = document.createElement('style');
                style.id = styleId;
                document.head.appendChild(style);
              }
              style.textContent = `
                html, body {
                  overflow: hidden !important;
                  background: #000 !important;
                }
                header, nav, footer,
                [data-e2e="live-chat"],
                [class*="DivHeaderContainer"],
                [class*="DivSideNavContainer"],
                [class*="DivChatRoom"],
                [class*="DivLiveRoomBanner"],
                [class*="DivFooter"],
                [class*="DivGiftBar"],
                [class*="DivRightContainer"] {
                  display: none !important;
                }
                video {
                  position: fixed !important;
                  top: 0 !important;
                  left: 0 !important;
                  width: 100vw !important;
                  height: 100vh !important;
                  object-fit: cover !important;
                  z-index: 2147483640 !important;
                  background: #000 !important;
                }
              `;
              const v = document.querySelector('video');
              if (v && v.paused) {
                v.play().catch(function(){});
              }
            })();
            """.trimIndent()
        } else {
            """
            (function() {
              const style = document.getElementById('cleanlive-fullscreen-style');
              if (style) style.remove();
            })();
            """.trimIndent()
        }
        binding.webView.evaluateJavascript(js, null)
    }

    private fun applyMuteScript(mute: Boolean) {
        val js = """
            (function() {
              document.querySelectorAll('video, audio').forEach(function(el) {
                el.muted = ${if (mute) "true" else "false"};
              });
            })();
        """.trimIndent()
        binding.webView.evaluateJavascript(js, null)
    }

    private fun showControls() {
        uiHandler.removeCallbacks(hideControlsRunnable)
        binding.btnShowControls.visibility = View.GONE
        binding.controlPill.visibility = View.VISIBLE
        binding.controlPill.alpha = 1f
        scheduleHideControls()
    }

    private fun scheduleHideControls() {
        uiHandler.removeCallbacks(hideControlsRunnable)
        uiHandler.postDelayed(hideControlsRunnable, 3500)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        binding.webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_AUTO_CLEAN = "extra_auto_clean"
    }
}
