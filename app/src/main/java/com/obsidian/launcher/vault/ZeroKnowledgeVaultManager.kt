package com.obsidian.launcher.vault

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Immutable
data class VaultFileItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Int,
    val addedAtMs: Long,
    val contentB64: String
)

object ZeroKnowledgeVaultManager {
    private val MAGIC = "OBSV1".toByteArray(Charsets.US_ASCII)
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERS = 100_000
    private const val KEY_BITS = 256
    private const val MAX_FILE_BYTES = 15 * 1024 * 1024
    private const val FILE_NAME = "obsidian_vault_portable.obsvault"

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _vaultId = MutableStateFlow("")
    val vaultId: StateFlow<String> = _vaultId.asStateFlow()

    private val _items = MutableStateFlow<List<VaultFileItem>>(emptyList())
    val items: StateFlow<List<VaultFileItem>> = _items.asStateFlow()

    private var activeKey: SecretKeySpec? = null
    private var activeSalt: ByteArray? = null

    private fun vaultFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    fun hasLocalVault(context: Context): Boolean = vaultFile(context).exists()

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int = PBKDF2_ITERS): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun encryptEnvelope(
        vaultId: String,
        items: List<VaultFileItem>,
        key: SecretKeySpec,
        salt: ByteArray
    ): ByteArray {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("mime", item.mimeType)
                    put("size", item.sizeBytes)
                    put("ts", item.addedAtMs)
                    put("data", item.contentB64)
                }
            )
        }
        val root = JSONObject().apply {
            put("vaultId", vaultId)
            put("items", arr)
        }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(root.toString().toByteArray(Charsets.UTF_8))

        val out = ByteBuffer.allocate(MAGIC.size + SALT_LEN + 4 + IV_LEN + ciphertext.size)
        out.put(MAGIC)
        out.put(salt)
        out.putInt(PBKDF2_ITERS)
        out.put(iv)
        out.put(ciphertext)
        return out.array()
    }

    private fun decryptEnvelope(
        raw: ByteArray,
        password: String
    ): Triple<SecretKeySpec, ByteArray, Pair<String, List<VaultFileItem>>>? = runCatching {
        if (raw.size < MAGIC.size + SALT_LEN + 4 + IV_LEN + 16) return null
        val magic = raw.copyOfRange(0, MAGIC.size)
        if (!magic.contentEquals(MAGIC)) return null

        val buf = ByteBuffer.wrap(raw, MAGIC.size, raw.size - MAGIC.size)
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iters = buf.int.coerceIn(10_000, 1_000_000)
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        val ciphertext = ByteArray(buf.remaining()).also { buf.get(it) }

        val key = deriveKey(password, salt, iters)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(ciphertext), Charsets.UTF_8)

        val root = JSONObject(plain)
        val id = root.getString("vaultId")
        val arr = root.getJSONArray("items")
        val parsed = ArrayList<VaultFileItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            parsed.add(
                VaultFileItem(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    mimeType = obj.optString("mime", "application/octet-stream"),
                    sizeBytes = obj.optInt("size", 0),
                    addedAtMs = obj.optLong("ts", 0L),
                    contentB64 = obj.getString("data")
                )
            )
        }
        Triple(key, salt, id to parsed)
    }.getOrNull()

    fun createVault(context: Context, id: String, password: String): Boolean {
        val cleanId = id.trim()
        if (cleanId.isBlank() || password.length < 6) return false
        return runCatching {
            val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
            val key = deriveKey(password, salt)
            val encrypted = encryptEnvelope(cleanId, emptyList(), key, salt)
            vaultFile(context).writeBytes(encrypted)
            activeKey = key
            activeSalt = salt
            _vaultId.value = cleanId
            _items.value = emptyList()
            _isUnlocked.value = true
            true
        }.getOrDefault(false)
    }

    fun unlockVault(context: Context, password: String): Boolean {
        val file = vaultFile(context)
        if (!file.exists()) return false
        val raw = runCatching { file.readBytes() }.getOrNull() ?: return false
        val res = decryptEnvelope(raw, password) ?: return false
        activeKey = res.first
        activeSalt = res.second
        _vaultId.value = res.third.first
        _items.value = res.third.second
        _isUnlocked.value = true
        return true
    }

    fun lockVault() {
        activeKey = null
        activeSalt = null
        _items.value = emptyList()
        _isUnlocked.value = false
    }

    private fun persistCurrent(context: Context): Boolean {
        val key = activeKey ?: return false
        val salt = activeSalt ?: return false
        return runCatching {
            val encrypted = encryptEnvelope(_vaultId.value, _items.value, key, salt)
            vaultFile(context).writeBytes(encrypted)
            true
        }.getOrDefault(false)
    }

    fun addFileFromUri(context: Context, uri: Uri): Result<VaultFileItem> {
        if (!_isUnlocked.value || activeKey == null) {
            return Result.failure(IllegalStateException("Vault is locked"))
        }
        return runCatching {
            val cr = context.contentResolver
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Cannot read file")
            if (bytes.size > MAX_FILE_BYTES) {
                throw IllegalArgumentException("File exceeds 15 MB limit")
            }
            var displayName = "vault_item_${System.currentTimeMillis()}"
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
            }
            val mime = cr.getType(uri) ?: "application/octet-stream"
            val item = VaultFileItem(
                id = "vi_${System.currentTimeMillis()}_${bytes.size}",
                name = displayName,
                mimeType = mime,
                sizeBytes = bytes.size,
                addedAtMs = System.currentTimeMillis(),
                contentB64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            )
            _items.value = listOf(item) + _items.value
            if (!persistCurrent(context)) {
                throw IllegalStateException("Failed to encrypt and save vault")
            }
            item
        }
    }

    fun removeItem(context: Context, itemId: String) {
        if (!_isUnlocked.value) return
        _items.value = _items.value.filterNot { it.id == itemId }
        persistCurrent(context)
    }

    fun exportEncryptedBackup(context: Context, destUri: Uri): Boolean {
        val file = vaultFile(context)
        if (!file.exists()) return false
        return runCatching {
            val bytes = file.readBytes()
            context.contentResolver.openOutputStream(destUri)?.use { it.write(bytes) } ?: return false
            true
        }.getOrDefault(false)
    }

    fun restoreFromUri(context: Context, srcUri: Uri, password: String): Boolean {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(srcUri)?.use { it.readBytes() }
                ?: return false
            val res = decryptEnvelope(bytes, password) ?: return false
            vaultFile(context).writeBytes(bytes)
            activeKey = res.first
            activeSalt = res.second
            _vaultId.value = res.third.first
            _items.value = res.third.second
            _isUnlocked.value = true
            true
        }.getOrDefault(false)
    }

    fun restoreItemToUri(context: Context, item: VaultFileItem, destUri: Uri): Boolean {
        return runCatching {
            val raw = Base64.decode(item.contentB64, Base64.NO_WRAP)
            context.contentResolver.openOutputStream(destUri)?.use { it.write(raw) } ?: return false
            true
        }.getOrDefault(false)
    }

    fun deleteLocalVault(context: Context) {
        runCatching { vaultFile(context).delete() }
        lockVault()
    }
}
