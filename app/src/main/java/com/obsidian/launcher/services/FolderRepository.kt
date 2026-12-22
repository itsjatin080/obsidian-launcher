package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class AppFolder(
    val id: String,
    val name: String,
    val packages: List<String>
)

object FolderRepository {
    private const val PREFS_NAME = "obsidian_folders"
    private var prefs: SharedPreferences? = null

    private val _folders = MutableStateFlow<List<AppFolder>>(emptyList())
    val folders: StateFlow<List<AppFolder>> = _folders.asStateFlow()

    private val _homeShortcuts = MutableStateFlow<List<String>>(emptyList())
    val homeShortcuts: StateFlow<List<String>> = _homeShortcuts.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        load(sp)
    }

    fun createFolder(name: String, packages: List<String>) {
        val next = _folders.value + AppFolder(
            id = "f_${System.currentTimeMillis()}",
            name = name.trim().ifEmpty { "Folder" },
            packages = packages
        )
        _folders.value = next
        saveFolders(next)
    }

    fun deleteFolder(id: String) {
        val next = _folders.value.filterNot { it.id == id }
        _folders.value = next
        saveFolders(next)
    }

    fun toggleHomeShortcut(packageName: String) {
        val next = _homeShortcuts.value.toMutableList()
        if (packageName in next) next.remove(packageName) else if (next.size < 5) next.add(packageName)
        _homeShortcuts.value = next
        prefs?.edit()?.putString("home_shortcuts", JSONArray(next).toString())?.apply()
    }

    private fun load(sp: SharedPreferences) {
        runCatching {
            val fRaw = sp.getString("folders", null)
            if (fRaw != null) {
                val arr = JSONArray(fRaw)
                val list = ArrayList<AppFolder>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val pkgs = obj.getJSONArray("pkgs")
                    val pkgList = (0 until pkgs.length()).map { pkgs.getString(it) }
                    list.add(AppFolder(obj.getString("id"), obj.getString("name"), pkgList))
                }
                _folders.value = list
            }
            val sRaw = sp.getString("home_shortcuts", null)
            if (sRaw != null) {
                val arr = JSONArray(sRaw)
                _homeShortcuts.value = (0 until arr.length()).map { arr.getString(it) }
            }
        }
    }

    private fun saveFolders(list: List<AppFolder>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("pkgs", JSONArray(f.packages))
                }
            )
        }
        prefs?.edit()?.putString("folders", arr.toString())?.apply()
    }
}
