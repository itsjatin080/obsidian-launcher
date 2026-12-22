package com.obsidian.launcher.link

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

@Immutable
data class LinkContact(
    val obsidianId: String,
    val nickname: String
)

@Immutable
data class LinkMessage(
    val id: String,
    val peerId: String,
    val text: String,
    val isOutgoing: Boolean,
    val timestampMs: Long
)

object ObsidianLinkStore {
    private const val PREFS_NAME = "obsidian_link"
    private var prefs: SharedPreferences? = null

    private val _myId = MutableStateFlow("")
    val myId: StateFlow<String> = _myId.asStateFlow()

    private val _signalingUrl = MutableStateFlow("wss://rms.metered.ca/v1")
    val signalingUrl: StateFlow<String> = _signalingUrl.asStateFlow()

    private val _contacts = MutableStateFlow<List<LinkContact>>(emptyList())
    val contacts: StateFlow<List<LinkContact>> = _contacts.asStateFlow()

    private val _messages = MutableStateFlow<List<LinkMessage>>(emptyList())
    val messages: StateFlow<List<LinkMessage>> = _messages.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val existingId = sp.getString("my_id", null)
        _myId.value = existingId ?: generateId().also {
            sp.edit().putString("my_id", it).apply()
        }
        _signalingUrl.value = sp.getString("sig_url", "wss://rms.metered.ca/v1") ?: "wss://rms.metered.ca/v1"
        loadContacts(sp)
        loadMessages(sp)
    }

    fun regenerateId(): String {
        val next = generateId()
        _myId.value = next
        prefs?.edit()?.putString("my_id", next)?.apply()
        return next
    }

    fun setSignalingUrl(url: String) {
        val clean = url.trim().ifEmpty { "wss://rms.metered.ca/v1" }
        _signalingUrl.value = clean
        prefs?.edit()?.putString("sig_url", clean)?.apply()
    }

    fun addContact(obsidianId: String, nickname: String) {
        val cleanId = obsidianId.trim().uppercase()
        if (cleanId.isEmpty()) return
        val next = _contacts.value.filterNot { it.obsidianId == cleanId } +
            LinkContact(cleanId, nickname.trim().ifEmpty { cleanId })
        _contacts.value = next
        saveContacts(next)
    }

    fun addMessage(peerId: String, text: String, isOutgoing: Boolean) {
        val msg = LinkMessage(
            id = "m_${System.currentTimeMillis()}_${text.hashCode()}",
            peerId = peerId,
            text = text,
            isOutgoing = isOutgoing,
            timestampMs = System.currentTimeMillis()
        )
        val next = (_messages.value + msg).takeLast(200)
        _messages.value = next
        saveMessages(next)
    }

    fun clearChat(peerId: String) {
        val next = _messages.value.filterNot { it.peerId == peerId }
        _messages.value = next
        saveMessages(next)
    }

    fun channelHash(obsidianId: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(obsidianId.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun generateId(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val p1 = (1..4).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        val p2 = (1..2).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        return "OBS-$p1-$p2"
    }

    private fun loadContacts(sp: SharedPreferences) {
        val raw = sp.getString("contacts", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            _contacts.value = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                LinkContact(obj.getString("id"), obj.getString("nick"))
            }
        }
    }

    private fun saveContacts(list: List<LinkContact>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply { put("id", it.obsidianId); put("nick", it.nickname) })
        }
        prefs?.edit()?.putString("contacts", arr.toString())?.apply()
    }

    private fun loadMessages(sp: SharedPreferences) {
        val raw = sp.getString("messages", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            _messages.value = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                LinkMessage(
                    id = obj.getString("id"),
                    peerId = obj.getString("peer"),
                    text = obj.getString("text"),
                    isOutgoing = obj.getBoolean("out"),
                    timestampMs = obj.getLong("ts")
                )
            }
        }
    }

    private fun saveMessages(list: List<LinkMessage>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("peer", it.peerId)
                    put("text", it.text)
                    put("out", it.isOutgoing)
                    put("ts", it.timestampMs)
                }
            )
        }
        prefs?.edit()?.putString("messages", arr.toString())?.apply()
    }
}
