package com.cleanlive.player

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.cleanlive.player.databinding.ActivityMainBinding
import com.google.android.material.chip.Chip

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isTikTokMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupModeToggle()
        setupActions()
        renderRecentHistory()
    }

    private fun setupModeToggle() {
        binding.modeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isTikTokMode = checkedId == R.id.btnModeTikTok
            if (isTikTokMode) {
                binding.inputLayout.hint = getString(R.string.input_hint_tiktok)
                binding.btnLaunchLive.text = getString(R.string.btn_open_tiktok)
                binding.cbAutoClean.visibility = View.VISIBLE
            } else {
                binding.inputLayout.hint = getString(R.string.input_hint_stream)
                binding.btnLaunchLive.text = getString(R.string.btn_open_stream)
                binding.cbAutoClean.visibility = View.GONE
            }
        }
    }

    private fun setupActions() {
        binding.btnPaste.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
            if (!text.isNullOrEmpty()) {
                binding.etLiveInput.setText(text)
                binding.etLiveInput.setSelection(text.length)
            } else {
                Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            }
        }

        binding.etLiveInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                launchSelectedMode()
                true
            } else {
                false
            }
        }

        binding.btnLaunchLive.setOnClickListener {
            launchSelectedMode()
        }

        binding.btnOpenTikTokApp.setOnClickListener {
            openTikTokApp()
        }
    }

    private fun launchSelectedMode() {
        val raw = binding.etLiveInput.text?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) {
            Toast.makeText(this, R.string.error_empty_input, Toast.LENGTH_SHORT).show()
            return
        }

        if (isTikTokMode) {
            val normalizedUrl = normalizeTikTokLiveUrl(raw)
            saveRecent(raw)
            val intent = Intent(this, TikTokLiveActivity::class.java).apply {
                putExtra(TikTokLiveActivity.EXTRA_URL, normalizedUrl)
                putExtra(TikTokLiveActivity.EXTRA_AUTO_CLEAN, binding.cbAutoClean.isChecked)
            }
            startActivity(intent)
        } else {
            val streamUrl = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                raw
            } else {
                "https://$raw"
            }
            saveRecent(streamUrl)
            val intent = Intent(this, StreamPlayerActivity::class.java).apply {
                putExtra(StreamPlayerActivity.EXTRA_STREAM_URL, streamUrl)
            }
            startActivity(intent)
        }
    }

    private fun normalizeTikTokLiveUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        if (trimmed.contains("tiktok.com")) {
            return "https://$trimmed"
        }
        val username = trimmed.removePrefix("@").trim()
        return "https://www.tiktok.com/@$username/live"
    }

    private fun openTikTokApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
            ?: packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/live")))
        }
    }

    private fun saveRecent(value: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getRecentList().toMutableList()
        current.remove(value)
        current.add(0, value)
        val trimmed = current.take(MAX_RECENT)
        prefs.edit().putString(KEY_RECENT, trimmed.joinToString("\n")).apply()
        renderRecentHistory()
    }

    private fun getRecentList(): List<String> {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENT, "").orEmpty()
        return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun renderRecentHistory() {
        val items = getRecentList()
        if (items.isEmpty()) {
            binding.recentSection.visibility = View.GONE
            return
        }
        binding.recentSection.visibility = View.VISIBLE
        binding.recentChipGroup.removeAllViews()
        items.forEach { item ->
            val chip = Chip(this).apply {
                text = if (item.length > 28) item.take(25) + "..." else item
                isClickable = true
                setChipBackgroundColorResource(R.color.surface_elevated)
                setTextColor(getColor(R.color.text_primary))
                setOnClickListener {
                    binding.etLiveInput.setText(item)
                    if (item.endsWith(".m3u8", ignoreCase = true) || item.endsWith(".mp4", ignoreCase = true)) {
                        binding.modeToggleGroup.check(R.id.btnModeStream)
                    } else {
                        binding.modeToggleGroup.check(R.id.btnModeTikTok)
                    }
                }
            }
            binding.recentChipGroup.addView(chip)
        }
    }

    companion object {
        private const val PREFS_NAME = "cleanlive_prefs"
        private const val KEY_RECENT = "recent_lives"
        private const val MAX_RECENT = 6
    }
}
