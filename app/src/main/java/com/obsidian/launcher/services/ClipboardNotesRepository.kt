package com.obsidian.launcher.services

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ClipItem(
    val id: String,
    val text: String,
    val pinned: Boolean,
    val timestampMs: Long
)

object ClipboardNotesRepository {
    private const val PREFS_NAME = "obsidian_notes_clips"
    private var prefs: SharedPreferences? = null
    private var clipboardManager: ClipboardManager? = null

    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note.asStateFlow()

    private val _clips = MutableStateFlow<List<ClipItem>>(emptyList())
    val clips: StateFlow<List<ClipItem>> = _clips.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    private val listener = ClipboardManager.OnPrimaryClipChangedListener {
        if (_paused.value) return@OnPrimaryClipChangedListener
        val text = clipboardManager?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            addClip(text)
        }
    }

    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _note.value = ObsidianSecurePrefs.decrypt(sp.getString("scratchpad_note", "").orEmpty())
        _paused.value = sp.getBoolean("clip_paused", false)
        loadClips(sp)

        clipboardManager = appCtx.getSystemService(ClipboardManager::class.java)
        clipboardManager?.addPrimaryClipChangedListener(listener)
    }

    fun updateNote(text: String) {
        _note.value = text
        prefs?.edit()?.putString("scratchpad_note", ObsidianSecurePrefs.encrypt(text))?.apply()
    }

    fun togglePaused() {
        val next = !_paused.value
        _paused.value = next
        prefs?.edit()?.putBoolean("clip_paused", next)?.apply()
    }

    fun copyClip(context: Context, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("ObsidianClip", text))
        if (PrivacySettingsRepository.state.value.clipboardAutoClear) {
            val appCtx = context.applicationContext
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                val mgr = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    mgr?.clearPrimaryClip()
                } else {
                    mgr?.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }, 60_000L)
        }
    }

    fun togglePin(id: String) {
        val updated = _clips.value.map {
            if (it.id == id) it.copy(pinned = !it.pinned) else it
        }.sortedByDescending { it.pinned }
        _clips.value = updated
        saveClips(updated)
    }

    fun clearAll() {
        val pinnedOnly = _clips.value.filter { it.pinned }
        _clips.value = pinnedOnly
        saveClips(pinnedOnly)
    }

    private fun addClip(text: String) {
        val current = _clips.value
        if (current.firstOrNull()?.text == text) return
        val item = ClipItem(
            id = "c_${System.currentTimeMillis()}_${text.hashCode()}",
            text = text,
            pinned = false,
            timestampMs = System.currentTimeMillis()
        )
        val pinned = current.filter { it.pinned }
        val unpinned = (listOf(item) + current.filterNot { it.pinned || it.text == text }).take(20 - pinned.size)
        val merged = (pinned + unpinned).take(20)
        _clips.value = merged
        saveClips(merged)
    }

    private fun loadClips(sp: SharedPreferences) {
        val stored = sp.getString("clips", null) ?: return
        val raw = ObsidianSecurePrefs.decrypt(stored)
        if (raw.isEmpty()) return
        runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<ClipItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ClipItem(
                        id = obj.getString("id"),
                        text = obj.getString("text"),
                        pinned = obj.optBoolean("pinned", false),
                        timestampMs = obj.getLong("ts")
                    )
                )
            }
            _clips.value = list
        }
    }

    private fun saveClips(list: List<ClipItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("text", it.text)
                    put("pinned", it.pinned)
                    put("ts", it.timestampMs)
                }
            )
        }
        prefs?.edit()?.putString("clips", ObsidianSecurePrefs.encrypt(arr.toString()))?.apply()
    }
}
