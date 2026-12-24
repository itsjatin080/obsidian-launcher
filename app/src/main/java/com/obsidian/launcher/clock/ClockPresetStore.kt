package com.obsidian.launcher.clock

import android.content.Context
import android.content.SharedPreferences
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

object ClockPresetStore {
    private const val PREFS_NAME = "obsidian_clocks"
    private var prefs: SharedPreferences? = null

    private val _customClocks = MutableStateFlow<List<ClockSpec>>(emptyList())
    val customClocks: StateFlow<List<ClockSpec>> = _customClocks.asStateFlow()

    private val _activeHomeClockId = MutableStateFlow("tpl_obsidian_tabular")
    val activeHomeClockId: StateFlow<String> = _activeHomeClockId.asStateFlow()

    private val _activeStandbyClockId = MutableStateFlow("tpl_desk_standby_thin")
    val activeStandbyClockId: StateFlow<String> = _activeStandbyClockId.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _activeHomeClockId.value = sp.getString("active_home_clock_id", "tpl_obsidian_tabular") ?: "tpl_obsidian_tabular"
        _activeStandbyClockId.value = sp.getString("active_standby_clock_id", "tpl_desk_standby_thin") ?: "tpl_desk_standby_thin"

        val raw = sp.getString("custom_clocks_json", null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                _customClocks.value = (0 until arr.length()).mapNotNull { i ->
                    ClockSpec.fromJson(arr.getString(i))
                }
            }
        }
    }

    fun allClocks(): List<ClockSpec> = ClockTemplates.ALL + _customClocks.value

    fun getHomeClock(): ClockSpec =
        allClocks().firstOrNull { it.id == _activeHomeClockId.value } ?: ClockTemplates.ALL.first()

    fun getStandbyClock(): ClockSpec =
        allClocks().firstOrNull { it.id == _activeStandbyClockId.value } ?: ClockTemplates.ALL[13]

    fun saveCustomClock(spec: ClockSpec) {
        val clean = spec.copy(isBuiltIn = false)
        val next = _customClocks.value.filterNot { it.id == clean.id } + clean
        _customClocks.value = next
        persist(next)
    }

    fun duplicateClock(id: String) {
        val orig = allClocks().firstOrNull { it.id == id } ?: return
        val copy = orig.copy(
            id = "clk_${System.currentTimeMillis()}",
            name = "${orig.name} Copy",
            isBuiltIn = false
        )
        saveCustomClock(copy)
    }

    fun renameClock(id: String, newName: String) {
        val next = _customClocks.value.map {
            if (it.id == id) it.copy(name = newName.trim().ifEmpty { it.name }) else it
        }
        _customClocks.value = next
        persist(next)
    }

    fun deleteClock(id: String) {
        if (ClockTemplates.ALL.any { it.id == id }) return
        val next = _customClocks.value.filterNot { it.id == id }
        _customClocks.value = next
        persist(next)
    }

    fun setHomeClock(id: String) {
        _activeHomeClockId.value = id
        prefs?.edit()?.putString("active_home_clock_id", id)?.apply()
        ObsidianStateBus.bumpRevision("Applied to Home \u2713")
    }

    fun setStandbyClock(id: String) {
        _activeStandbyClockId.value = id
        prefs?.edit()?.putString("active_standby_clock_id", id)?.apply()
        ObsidianStateBus.bumpRevision("Applied to Standby \u2713")
    }

    fun exportClockJson(id: String): String? =
        allClocks().firstOrNull { it.id == id }?.toJson()

    fun importClockJson(raw: String): Boolean {
        val spec = ClockSpec.fromJson(raw) ?: return false
        saveCustomClock(spec.copy(id = "clk_${System.currentTimeMillis()}", isBuiltIn = false))
        return true
    }

    private fun persist(list: List<ClockSpec>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("custom_clocks_json", arr.toString())?.apply()
    }
}
