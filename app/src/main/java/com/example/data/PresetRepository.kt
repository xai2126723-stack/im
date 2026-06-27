package com.example.data

import kotlinx.coroutines.flow.Flow

class PresetRepository(private val presetDao: PresetDao) {
    val allPresets: Flow<List<Preset>> = presetDao.getAllPresets()

    suspend fun getPresetById(id: Int): Preset? = presetDao.getPresetById(id)

    suspend fun insert(preset: Preset): Long = presetDao.insertPreset(preset)

    suspend fun delete(preset: Preset) = presetDao.deletePreset(preset)

    suspend fun deleteById(id: Int) = presetDao.deletePresetById(id)
}
