package com.cleanlive.player

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import com.cleanlive.player.databinding.ActivityStreamPlayerBinding

class StreamPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStreamPlayerBinding
    private var player: ExoPlayer? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var isMuted = false
    private var isLandscape = false
    private var resizeIndex = 0
    private val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Fill",
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch"
    )

    private val hideControlsRunnable = Runnable {
        binding.streamControlPill.animate().alpha(0f).setDuration(250).withEndAction {
            binding.streamControlPill.visibility = View.GONE
            binding.btnShowStreamControls.visibility = View.VISIBLE
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityStreamPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        enterImmersiveMode()
        setupControls(streamUrl)
        initializePlayer(streamUrl)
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

    private fun initializePlayer(streamUrl: String) {
        player?.release()
        binding.tvStreamError.visibility = View.GONE
        binding.streamLoading.visibility = View.VISIBLE

        val exoPlayer = ExoPlayer.Builder(this).build().also { exo ->
            binding.playerView.player = exo
            exo.setMediaItem(MediaItem.fromUri(streamUrl))
            exo.volume = if (isMuted) 0f else 1f
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    binding.streamLoading.visibility =
                        if (playbackState == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
                }

                override fun onPlayerError(error: PlaybackException) {
                    binding.streamLoading.visibility = View.GONE
                    binding.tvStreamError.visibility = View.VISIBLE
                    binding.tvStreamError.text =
                        "Could not play stream.\nCheck the URL and try again.\n(${error.errorCodeName})"
                }
            })
            exo.prepare()
            exo.playWhenReady = true
        }
        player = exoPlayer
    }

    private fun setupControls(streamUrl: String) {
        binding.playerView.setOnClickListener {
            showControls()
        }

        binding.btnShowStreamControls.setOnClickListener {
            showControls()
        }

        binding.btnStreamBack.setOnClickListener {
            finish()
        }

        binding.btnResizeMode.setOnClickListener {
            resizeIndex = (resizeIndex + 1) % resizeModes.size
            val (mode, label) = resizeModes[resizeIndex]
            binding.playerView.resizeMode = mode
            binding.btnResizeMode.text = label
            scheduleHideControls()
        }

        binding.btnStreamMute.setOnClickListener {
            isMuted = !isMuted
            player?.volume = if (isMuted) 0f else 1f
            binding.btnStreamMute.text = if (isMuted) "Muted" else "Sound"
            scheduleHideControls()
        }

        binding.btnStreamRotate.setOnClickListener {
            isLandscape = !isLandscape
            requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            scheduleHideControls()
        }

        binding.btnStreamReload.setOnClickListener {
            initializePlayer(streamUrl)
            scheduleHideControls()
        }
    }

    private fun showControls() {
        uiHandler.removeCallbacks(hideControlsRunnable)
        binding.btnShowStreamControls.visibility = View.GONE
        binding.streamControlPill.visibility = View.VISIBLE
        binding.streamControlPill.alpha = 1f
        scheduleHideControls()
    }

    private fun scheduleHideControls() {
        uiHandler.removeCallbacks(hideControlsRunnable)
        uiHandler.postDelayed(hideControlsRunnable, 3500)
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        player?.release()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_STREAM_URL = "extra_stream_url"
    }
}
