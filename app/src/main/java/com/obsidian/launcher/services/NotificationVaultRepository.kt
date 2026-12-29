package com.obsidian.launcher.services

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class VaultNotificationEntry(
    val id: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val otpCode: String?
)

object NotificationVaultRepository {
    private const val PREFS_NAME = "obsidian_vault"
    private const val KEY_ITEMS = "vault_items"
    private const val MAX_ITEMS = 100

    private val OTP_CONTEXT_REGEX = Regex("(?i)(otp|code|verification|verify|pin|passcode)")
    private val OTP_DIGITS_REGEX = Regex("\\b(\\d{4,8})\\b")

    private val _entries = MutableStateFlow<List<VaultNotificationEntry>>(emptyList())
    val entries: StateFlow<List<VaultNotificationEntry>> = _entries.asStateFlow()

    private var prefs: SharedPreferences? = null
    private val pendingIntents = mutableMapOf<String, PendingIntent>()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadFromPrefs()
    }

    fun record(packageName: String, title: String, text: String, contentIntent: PendingIntent? = null) {
        val combined = "$title $text"
        val otp = extractOtp(combined)
        val id = "${packageName}_${System.currentTimeMillis()}_${title.hashCode()}"
        if (contentIntent != null) pendingIntents[id] = contentIntent
        val entry = VaultNotificationEntry(
            id = id,
            packageName = packageName,
            title = title,
            text = text,
            timestampMs = System.currentTimeMillis(),
            otpCode = otp
        )

        val current = _entries.value
        val duplicate = current.firstOrNull()?.let {
            it.packageName == entry.packageName &&
                it.title == entry.title &&
                it.text == entry.text &&
                (entry.timestampMs - it.timestampMs) < 3000L
        } ?: false
        if (duplicate) return

        val updated = (listOf(entry) + current).take(MAX_ITEMS)
        _entries.value = updated
        saveToPrefs(updated)
    }

    fun openNotification(context: Context, item: VaultNotificationEntry) {
        val pi = pendingIntents[item.id]
        val launched = runCatching {
            if (pi != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic().apply {
                        pendingIntentBackgroundActivityStartMode =
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    }.toBundle()
                    pi.send(context, 0, null, null, null, null, opts)
                } else {
                    pi.send()
                }
                true
            } else false
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                context.packageManager.getLaunchIntentForPackage(item.packageName)?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
        }
    }

    fun clearAll() {
        _entries.value = emptyList()
        prefs?.edit()?.remove(KEY_ITEMS)?.apply()
    }

    fun extractOtp(text: String): String? {
        if (!OTP_CONTEXT_REGEX.containsMatchIn(text)) return null
        return OTP_DIGITS_REGEX.find(text)?.groupValues?.getOrNull(1)
    }

    fun copyOtpToClipboard(context: Context, otp: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("OTP", otp))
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

    private fun loadFromPrefs() {
        val stored = prefs?.getString(KEY_ITEMS, null) ?: return
        val raw = ObsidianSecurePrefs.decrypt(stored)
        if (raw.isEmpty()) return
        runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<VaultNotificationEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    VaultNotificationEntry(
                        id = obj.getString("id"),
                        packageName = obj.getString("pkg"),
                        title = obj.getString("title"),
                        text = obj.getString("text"),
                        timestampMs = obj.getLong("ts"),
                        otpCode = obj.optString("otp").takeIf { it.isNotEmpty() }
                    )
                )
            }
            _entries.value = list
        }
    }

    private fun saveToPrefs(list: List<VaultNotificationEntry>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("pkg", item.packageName)
                    put("title", item.title)
                    put("text", item.text)
                    put("ts", item.timestampMs)
                    put("otp", item.otpCode ?: "")
                }
            )
        }
        prefs?.edit()?.putString(KEY_ITEMS, ObsidianSecurePrefs.encrypt(arr.toString()))?.apply()
    }
}
