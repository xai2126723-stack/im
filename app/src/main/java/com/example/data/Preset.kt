package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class Preset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val speedMultiplier: Float = 1.0f,
    val orbitStyle: String = "REALISTIC", // "REALISTIC", "NEON", "MINIMAL"
    val trailLength: Int = 50, // 0 to 100
    val starDensity: Int = 150, // 50 to 300
    val sunColorHex: String = "#FFB300",
    val selectedPlanetsString: String = "Mercury,Venus,Earth,Mars,Jupiter,Saturn,Uranus,Neptune",
    val systemScale: Float = 1.0f,
    val isMoonEnabled: Boolean = true,
    val interactiveGravity: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    // Utility to get list of active planets
    fun getActivePlanets(): List<String> {
        if (selectedPlanetsString.isBlank()) return emptyList()
        return selectedPlanetsString.split(",").map { it.trim() }
    }
}
