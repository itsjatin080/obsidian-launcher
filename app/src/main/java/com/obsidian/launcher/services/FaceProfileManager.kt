package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.sqrt

enum class ProfileRole {
    OWNER,
    TRUSTED
}

@Immutable
data class FaceProfile(
    val id: String,
    val role: ProfileRole,
    val nickname: String,
    val embedding: List<Float>
)

object FaceProfileManager {
    private const val PREFS_NAME = "obsidian_face_profiles"
    private var prefs: SharedPreferences? = null

    private val _profiles = MutableStateFlow<List<FaceProfile>>(emptyList())
    val profiles: StateFlow<List<FaceProfile>> = _profiles.asStateFlow()

    private val _activeRole = MutableStateFlow(ProfileRole.OWNER)
    val activeRole: StateFlow<ProfileRole> = _activeRole.asStateFlow()

    private val _ownerOnlySettingsLock = MutableStateFlow(false)
    val ownerOnlySettingsLock: StateFlow<Boolean> = _ownerOnlySettingsLock.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _ownerOnlySettingsLock.value = sp.getBoolean("owner_lock", false)
        loadProfiles(sp)
    }

    fun setOwnerOnlySettingsLock(enabled: Boolean) {
        _ownerOnlySettingsLock.value = enabled
        prefs?.edit()?.putBoolean("owner_lock", enabled)?.apply()
    }

    fun setActiveRole(role: ProfileRole) {
        _activeRole.value = role
    }

    fun enrollProfile(role: ProfileRole, nickname: String, embedding: List<Float>) {
        val clean = if (role == ProfileRole.OWNER) {
            _profiles.value.filterNot { it.role == ProfileRole.OWNER }
        } else {
            _profiles.value
        }
        val next = clean + FaceProfile(
            id = "fp_${System.currentTimeMillis()}",
            role = role,
            nickname = nickname.trim().ifEmpty { if (role == ProfileRole.OWNER) "Owner" else "Trusted" },
            embedding = embedding
        )
        _profiles.value = next
        saveProfiles(next)
        if (role == ProfileRole.OWNER) setOwnerOnlySettingsLock(true)
    }

    fun removeProfile(id: String) {
        val next = _profiles.value.filterNot { it.id == id }
        _profiles.value = next
        saveProfiles(next)
    }

    fun matchEmbedding(live: List<Float>, threshold: Float = 0.72f): FaceProfile? {
        var best: FaceProfile? = null
        var bestScore = threshold
        for (p in _profiles.value) {
            val score = cosineSimilarity(live, p.embedding)
            if (score >= bestScore) {
                bestScore = score
                best = p
            }
        }
        return best
    }

    fun handleUnauthorizedSettingsAttempt() {
        ObsidianVolumeAccessibilityService.lockScreen()
    }

    private fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom > 0f) dot / denom else 0f
    }

    private fun loadProfiles(sp: SharedPreferences) {
        val stored = sp.getString("profiles", null) ?: return
        val raw = ObsidianSecurePrefs.decrypt(stored)
        if (raw.isEmpty()) return
        runCatching {
            val arr = JSONArray(raw)
            _profiles.value = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val embArr = obj.getJSONArray("emb")
                val emb = (0 until embArr.length()).map { j -> embArr.getDouble(j).toFloat() }
                FaceProfile(
                    id = obj.getString("id"),
                    role = ProfileRole.valueOf(obj.getString("role")),
                    nickname = obj.getString("nick"),
                    embedding = emb
                )
            }
        }
    }

    private fun saveProfiles(list: List<FaceProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("role", p.role.name)
                    put("nick", p.nickname)
                    put("emb", JSONArray(p.embedding.map { it.toDouble() }))
                }
            )
        }
        prefs?.edit()?.putString("profiles", ObsidianSecurePrefs.encrypt(arr.toString()))?.apply()
    }
}
