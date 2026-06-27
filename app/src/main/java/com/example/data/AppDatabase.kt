package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Preset::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract val presetDao: PresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "solar_wallpaper_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.presetDao)
                }
            }
        }

        suspend fun populateDatabase(presetDao: PresetDao) {
            // Preset 1: Orrery Classic
            presetDao.insertPreset(
                Preset(
                    name = "Orrery Classic",
                    speedMultiplier = 1.0f,
                    orbitStyle = "REALISTIC",
                    trailLength = 40,
                    starDensity = 120,
                    sunColorHex = "#FFB300",
                    selectedPlanetsString = "Mercury,Venus,Earth,Mars,Jupiter,Saturn,Uranus,Neptune",
                    systemScale = 1.0f,
                    isMoonEnabled = true,
                    interactiveGravity = false
                )
            )
            // Preset 2: Neon Digital
            presetDao.insertPreset(
                Preset(
                    name = "Neon Quantum",
                    speedMultiplier = 3.5f,
                    orbitStyle = "NEON",
                    trailLength = 80,
                    starDensity = 250,
                    sunColorHex = "#00FFFF",
                    selectedPlanetsString = "Mercury,Venus,Earth,Mars,Jupiter,Saturn,Uranus,Neptune",
                    systemScale = 1.1f,
                    isMoonEnabled = true,
                    interactiveGravity = true
                )
            )
            // Preset 3: Minimalist Zen
            presetDao.insertPreset(
                Preset(
                    name = "Minimalist Zen",
                    speedMultiplier = 0.4f,
                    orbitStyle = "MINIMAL",
                    trailLength = 15,
                    starDensity = 60,
                    sunColorHex = "#FFFFFF",
                    selectedPlanetsString = "Earth,Mars,Jupiter,Saturn",
                    systemScale = 0.9f,
                    isMoonEnabled = false,
                    interactiveGravity = false
                )
            )
            // Preset 4: Outer Giants Only
            presetDao.insertPreset(
                Preset(
                    name = "Gas Giants",
                    speedMultiplier = 2.0f,
                    orbitStyle = "NEON",
                    trailLength = 55,
                    starDensity = 180,
                    sunColorHex = "#FF5722",
                    selectedPlanetsString = "Jupiter,Saturn,Uranus,Neptune",
                    systemScale = 1.2f,
                    isMoonEnabled = true,
                    interactiveGravity = false
                )
            )
        }
    }
}
