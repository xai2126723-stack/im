package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Preset
import com.example.data.PresetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SolarSystemViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = PresetRepository(db.presetDao)
    
    private val prefs = application.getSharedPreferences(
        "solar_system_wallpaper_prefs",
        Context.MODE_PRIVATE
    )

    // Room database query
    val presets: StateFlow<List<Preset>> = repository.allPresets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI customizer states (Live sync)
    private val _speedMultiplier = MutableStateFlow(1.0f)
    val speedMultiplier: StateFlow<Float> = _speedMultiplier.asStateFlow()

    private val _orbitStyle = MutableStateFlow("REALISTIC")
    val orbitStyle: StateFlow<String> = _orbitStyle.asStateFlow()

    private val _trailLength = MutableStateFlow(40)
    val trailLength: StateFlow<Int> = _trailLength.asStateFlow()

    private val _starDensity = MutableStateFlow(120)
    val starDensity: StateFlow<Int> = _starDensity.asStateFlow()

    private val _sunColorHex = MutableStateFlow("#FFB300")
    val sunColorHex: StateFlow<String> = _sunColorHex.asStateFlow()

    private val _systemScale = MutableStateFlow(1.0f)
    val systemScale: StateFlow<Float> = _systemScale.asStateFlow()

    private val _isMoonEnabled = MutableStateFlow(true)
    val isMoonEnabled: StateFlow<Boolean> = _isMoonEnabled.asStateFlow()

    private val _interactiveGravity = MutableStateFlow(false)
    val interactiveGravity: StateFlow<Boolean> = _interactiveGravity.asStateFlow()

    private val _activePlanets = MutableStateFlow<Set<String>>(
        SolarSystemRenderer.PLANETS.map { it.name }.toSet()
    )
    val activePlanets: StateFlow<Set<String>> = _activePlanets.asStateFlow()

    private val _currentPresetId = MutableStateFlow<Int?>(null)
    val currentPresetId: StateFlow<Int?> = _currentPresetId.asStateFlow()

    init {
        // Load initially-configured values from prefs or fall back to preset values
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        val speed = prefs.getFloat("pref_speed_factor", 1.0f)
        val style = prefs.getString("pref_orbit_style", "REALISTIC") ?: "REALISTIC"
        val trail = prefs.getInt("pref_trail_length", 40)
        val density = prefs.getInt("pref_star_density", 120)
        val color = prefs.getString("pref_sun_color", "#FFB300") ?: "#FFB300"
        val scale = prefs.getFloat("pref_system_scale", 1.0f)
        val moons = prefs.getBoolean("is_moon_enabled", true)
        val gravity = prefs.getBoolean("interactive_gravity", false)
        val planetsStr = prefs.getString(
            "pref_active_planets",
            "Mercury,Venus,Earth,Mars,Jupiter,Saturn,Uranus,Neptune"
        ) ?: ""

        _speedMultiplier.value = speed
        _orbitStyle.value = style
        _trailLength.value = trail
        _starDensity.value = density
        _sunColorHex.value = color
        _systemScale.value = scale
        _isMoonEnabled.value = moons
        _interactiveGravity.value = gravity
        _activePlanets.value = planetsStr.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        _currentPresetId.value = if (prefs.contains("active_preset_id")) {
            prefs.getInt("active_preset_id", -1).let { if (it == -1) null else it }
        } else {
            null
        }
    }

    // Continuous state savers called instantly when slider is moved
    fun setSpeedMultiplier(value: Float) {
        _speedMultiplier.value = value
        prefs.edit().putFloat("pref_speed_factor", value).apply()
        clearPresetMatch()
    }

    fun setOrbitStyle(value: String) {
        _orbitStyle.value = value
        prefs.edit().putString("pref_orbit_style", value).apply()
        clearPresetMatch()
    }

    fun setTrailLength(value: Int) {
        _trailLength.value = value
        prefs.edit().putInt("pref_trail_length", value).apply()
        clearPresetMatch()
    }

    fun setStarDensity(value: Int) {
        _starDensity.value = value
        prefs.edit().putInt("pref_star_density", value).apply()
        clearPresetMatch()
    }

    fun setSunColorHex(value: String) {
        _sunColorHex.value = value
        prefs.edit().putString("pref_sun_color", value).apply()
        clearPresetMatch()
    }

    fun setSystemScale(value: Float) {
        _systemScale.value = value
        prefs.edit().putFloat("pref_system_scale", value).apply()
        clearPresetMatch()
    }

    fun setMoonEnabled(value: Boolean) {
        _isMoonEnabled.value = value
        prefs.edit().putBoolean("is_moon_enabled", value).apply()
        clearPresetMatch()
    }

    fun setInteractiveGravity(value: Boolean) {
        _interactiveGravity.value = value
        prefs.edit().putBoolean("interactive_gravity", value).apply()
        clearPresetMatch()
    }

    fun togglePlanet(planetName: String) {
        val current = _activePlanets.value.toMutableSet()
        if (current.contains(planetName)) {
            // Keep at least 1 planet
            if (current.size > 1) {
                current.remove(planetName)
            }
        } else {
            current.add(planetName)
        }
        _activePlanets.value = current
        prefs.edit().putString("pref_active_planets", current.joinToString(",")).apply()
        clearPresetMatch()
    }

    private fun clearPresetMatch() {
        _currentPresetId.value = null
        prefs.edit().remove("active_preset_id").apply()
    }

    // Database Actions
    fun applyPreset(preset: Preset) {
        _speedMultiplier.value = preset.speedMultiplier
        _orbitStyle.value = preset.orbitStyle
        _trailLength.value = preset.trailLength
        _starDensity.value = preset.starDensity
        _sunColorHex.value = preset.sunColorHex
        _systemScale.value = preset.systemScale
        _isMoonEnabled.value = preset.isMoonEnabled
        _interactiveGravity.value = preset.interactiveGravity
        _activePlanets.value = preset.getActivePlanets().toSet()
        _currentPresetId.value = preset.id

        // Flush all to SharedPreferences so Live Wallpaper reacts immediately!
        prefs.edit().apply {
            putFloat("pref_speed_factor", preset.speedMultiplier)
            putString("pref_orbit_style", preset.orbitStyle)
            putInt("pref_trail_length", preset.trailLength)
            putInt("pref_star_density", preset.starDensity)
            putString("pref_sun_color", preset.sunColorHex)
            putFloat("pref_system_scale", preset.systemScale)
            putBoolean("is_moon_enabled", preset.isMoonEnabled)
            putBoolean("interactive_gravity", preset.interactiveGravity)
            putString("pref_active_planets", preset.selectedPlanetsString)
            putInt("active_preset_id", preset.id)
            apply()
        }
    }

    fun saveCurrentConfiguration(presetName: String) {
        viewModelScope.launch {
            val config = Preset(
                name = presetName,
                speedMultiplier = _speedMultiplier.value,
                orbitStyle = _orbitStyle.value,
                trailLength = _trailLength.value,
                starDensity = _starDensity.value,
                sunColorHex = _sunColorHex.value,
                selectedPlanetsString = _activePlanets.value.joinToString(","),
                systemScale = _systemScale.value,
                isMoonEnabled = _isMoonEnabled.value,
                interactiveGravity = _interactiveGravity.value
            )
            val insertedId = repository.insert(config)
            _currentPresetId.value = insertedId.toInt()
            prefs.edit().putInt("active_preset_id", insertedId.toInt()).apply()
        }
    }

    fun deletePreset(preset: Preset) {
        viewModelScope.launch {
            repository.delete(preset)
            if (_currentPresetId.value == preset.id) {
                clearPresetMatch()
            }
        }
    }
}
