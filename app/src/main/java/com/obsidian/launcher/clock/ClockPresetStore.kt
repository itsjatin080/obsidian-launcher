package com.obsidian.launcher.clock

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

object ClockPresetStore {
    private const val PREFS_NAME = "obsidian_clocks"
    private var prefs: SharedPreferences? = null

    private val _clocks = MutableStateFlow<List<ClockSpec>>(emptyList())
    val clocks: StateFlow<List<ClockSpec>> = _clocks.asStateFlow()

    private val _activeHomeClockId = MutableStateFlow("default_obsidian")
    val activeHomeClockId: StateFlow<String> = _activeHomeClockId.asStateFlow()

    private val _activeStandbyClockId = MutableStateFlow("standby_thin")
    val activeStandbyClockId: StateFlow<String> = _activeStandbyClockId.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _activeHomeClockId.value = sp.getString("home_id", "default_obsidian") ?: "default_obsidian"
        _activeStandbyClockId.value = sp.getString("standby_id", "standby_thin") ?: "standby_thin"

        val raw = sp.getString("clocks", null)
        if (raw == null) {
            val seeded = seedDefaults()
            _clocks.value = seeded
            saveClocks(seeded)
        } else {
            runCatching {
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map { i -> ClockSpec.fromJson(arr.getJSONObject(i)) }
                _clocks.value = if (list.isEmpty()) seedDefaults() else list
            }.onFailure {
                _clocks.value = seedDefaults()
            }
        }
    }

    fun getHomeClock(): ClockSpec =
        _clocks.value.firstOrNull { it.id == _activeHomeClockId.value } ?: _clocks.value.firstOrNull() ?: seedDefaults().first()

    fun getStandbyClock(): ClockSpec =
        _clocks.value.firstOrNull { it.id == _activeStandbyClockId.value } ?: _clocks.value.lastOrNull() ?: seedDefaults().last()

    fun saveClock(spec: ClockSpec) {
        val next = _clocks.value.filterNot { it.id == spec.id } + spec
        _clocks.value = next
        saveClocks(next)
    }

    fun deleteClock(id: String) {
        if (_clocks.value.size <= 1) return
        val next = _clocks.value.filterNot { it.id == id }
        _clocks.value = next
        saveClocks(next)
    }

    fun setHomeClock(id: String) {
        _activeHomeClockId.value = id
        prefs?.edit()?.putString("home_id", id)?.apply()
    }

    fun setStandbyClock(id: String) {
        _activeStandbyClockId.value = id
        prefs?.edit()?.putString("standby_id", id)?.apply()
    }

    private fun saveClocks(list: List<ClockSpec>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("clocks", arr.toString())?.apply()
    }

    private fun seedDefaults(): List<ClockSpec> = listOf(
        ClockSpec(id = "default_obsidian", name = "Obsidian Default", promptText = "Clean digital horizontal clock"),
        ClockSpec(id = "stacked_vert", name = "Stacked Vertical", promptText = "Stacked vertical bold clock", style = ClockStyle.DIGITAL_STACKED, fontWeight = 600),
        ClockSpec(id = "minimal_analog", name = "Minimal Analog", promptText = "Minimal analog dial with ticks", style = ClockStyle.ANALOG_MINIMAL),
        ClockSpec(id = "orbit_ring", name = "Orbit Ring", promptText = "Orbit ring battery clock", style = ClockStyle.ORBIT_RING, showBatteryRing = true),
        ClockSpec(id = "standby_thin", name = "Desk Standby Thin", promptText = "Huge ultra thin desk clock", style = ClockStyle.DIGITAL_HORIZONTAL, sizeScale = 1.25f, fontWeight = 200)
    )
}
