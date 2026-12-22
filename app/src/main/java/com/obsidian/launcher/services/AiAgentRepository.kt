package com.obsidian.launcher.services

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class AiAgentState(
    val enabled: Boolean = false,
    val wakeWordEnabled: Boolean = false,
    val apiKey: String = "",
    val connectionStatus: String = "Not Connected",
    val isRunning: Boolean = false,
    val currentStepText: String = "",
    val pendingConfirmation: String? = null
)

object AiAgentRepository {
    private const val PREFS_NAME = "obsidian_ai_secure"
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(AiAgentState())
    val state: StateFlow<AiAgentState> = _state.asStateFlow()

    @Volatile
    private var stopRequested = false

    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        val sp = runCatching {
            val masterKey = MasterKey.Builder(appCtx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appCtx,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        prefs = sp
        val enabled = sp.getBoolean("ai_enabled", false)
        val wakeWord = sp.getBoolean("ai_wake_word", false)
        val key = sp.getString("gemini_key", "").orEmpty()
        _state.value = AiAgentState(
            enabled = enabled,
            wakeWordEnabled = wakeWord,
            apiKey = key,
            connectionStatus = if (key.isNotBlank()) "Saved" else "Not Connected"
        )
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(wakeWordEnabled = enabled)
        prefs?.edit()?.putBoolean("ai_wake_word", enabled)?.apply()
    }

    fun setStatus(text: String) {
        _state.value = _state.value.copy(isRunning = true, currentStepText = text)
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        prefs?.edit()?.putBoolean("ai_enabled", enabled)?.apply()
    }

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        _state.value = _state.value.copy(apiKey = trimmed)
        prefs?.edit()?.putString("gemini_key", trimmed)?.apply()
    }

    suspend fun testConnection(key: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _state.value = _state.value.copy(connectionStatus = "Invalid Key")
            return@withContext false
        }
        _state.value = _state.value.copy(connectionStatus = "Testing...")
        val ok = runCatching {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$trimmed")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
            }
            val body = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", "Reply with OK")
                    ))
                ))
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)

        if (ok) {
            saveApiKey(trimmed)
            _state.value = _state.value.copy(connectionStatus = "Connected", enabled = true)
            prefs?.edit()?.putBoolean("ai_enabled", true)?.apply()
        } else {
            _state.value = _state.value.copy(connectionStatus = "Invalid Key")
        }
        ok
    }

    fun requestStop() {
        stopRequested = true
        _state.value = _state.value.copy(isRunning = false, currentStepText = "", pendingConfirmation = null)
    }

    suspend fun runTask(context: Context, goal: String) {
        val key = _state.value.apiKey
        if (!_state.value.enabled || key.isBlank()) return
        stopRequested = false
        _state.value = _state.value.copy(isRunning = true, currentStepText = "Planning: $goal")

        withContext(Dispatchers.IO) {
            for (step in 1..15) {
                if (stopRequested) break
                val screenSummary = ObsidianVolumeAccessibilityService.readScreenSummary()
                if (screenSummary.contains("PASSWORD_FIELD")) {
                    _state.value = _state.value.copy(
                        isRunning = false,
                        currentStepText = "Paused on password field for your safety"
                    )
                    break
                }

                val actionJson = queryNextAction(key, goal, screenSummary, step) ?: break
                val action = actionJson.optString("action", "STOP")
                val target = actionJson.optString("target", "")
                _state.value = _state.value.copy(currentStepText = "Step $step: $action $target")

                when (action) {
                    "OPEN_APP" -> {
                        val launch = context.packageManager.getLaunchIntentForPackage(target)
                        if (launch != null) {
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launch)
                        }
                    }
                    "MAKE_CALL" -> {
                        val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(callIntent)
                        break
                    }
                    "PRESS_BACK" -> ObsidianVolumeAccessibilityService.pressBack()
                    "PRESS_HOME" -> ObsidianVolumeAccessibilityService.pressHome()
                    "STOP" -> break
                    else -> break
                }
                kotlinx.coroutines.delay(900L)
            }
        }
        _state.value = _state.value.copy(isRunning = false, currentStepText = "")
    }

    private fun queryNextAction(apiKey: String, goal: String, screen: String, step: Int): JSONObject? {
        return runCatching {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
            }
            val prompt = "You are an Android phone agent. Goal: $goal. Step: $step/15. Screen: $screen. " +
                "Reply ONLY with JSON: {\"action\":\"OPEN_APP|MAKE_CALL|PRESS_BACK|PRESS_HOME|STOP\",\"target\":\"...\"}"
            val body = JSONObject().put(
                "contents",
                JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
            )
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val text = JSONObject(resp)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            JSONObject(text)
        }.getOrNull()
    }
}
