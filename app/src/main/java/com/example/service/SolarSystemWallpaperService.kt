package com.example.service

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.ui.SolarSystemRenderer

class SolarSystemWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return SolarWallpaperEngine()
    }

    private inner class SolarWallpaperEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private val handler = Handler(Looper.getMainLooper())
        private val renderer = SolarSystemRenderer()
        private var visible = false
        private val prefs = applicationContext.getSharedPreferences(
            "solar_system_wallpaper_prefs",
            Context.MODE_PRIVATE
        )

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
            }
        }

        init {
            prefs.registerOnSharedPreferenceChangeListener(this)
            loadPreferences()
        }

        override fun onDestroy() {
            super.onDestroy()
            handler.removeCallbacks(drawRunnable)
            prefs.unregisterOnSharedPreferenceChangeListener(this)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                drawFrame()
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            this.visible = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                renderer.handleTouch(event.x, event.y)
            }
            super.onTouchEvent(event)
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            loadPreferences()
        }

        private fun loadPreferences() {
            renderer.speedMultiplier = prefs.getFloat("pref_speed_factor", 1.0f)
            renderer.orbitStyle = prefs.getString("pref_orbit_style", "REALISTIC") ?: "REALISTIC"
            renderer.trailLength = prefs.getInt("pref_trail_length", 40)
            renderer.starDensity = prefs.getInt("pref_star_density", 120)
            
            val colorStr = prefs.getString("pref_sun_color", "#FFB300") ?: "#FFB300"
            try {
                renderer.sunColor = Color.parseColor(colorStr)
            } catch (e: Exception) {
                renderer.sunColor = Color.parseColor("#FFB300")
            }

            renderer.systemScale = prefs.getFloat("pref_system_scale", 1.0f)
            renderer.isMoonEnabled = prefs.getBoolean("is_moon_enabled", true)
            renderer.interactiveGravity = prefs.getBoolean("interactive_gravity", false)

            val activeStr = prefs.getString(
                "pref_active_planets",
                "Mercury,Venus,Earth,Mars,Jupiter,Saturn,Uranus,Neptune"
            ) ?: ""
            renderer.activePlanets = activeStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas = android.graphics.Canvas()
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val width = canvas.width.toFloat()
                    val height = canvas.height.toFloat()
                    val now = SystemClock.uptimeMillis()
                    
                    // Draw frame
                    renderer.draw(canvas, width, height, now)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            handler.removeCallbacks(drawRunnable)
            if (visible) {
                // Keep drawing at stable frame rate (~45 FPS is optimal for wallpaper battery conservation)
                handler.postDelayed(drawRunnable, 22)
            }
        }
    }
}
