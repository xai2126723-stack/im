package com.example.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

class SolarSystemRenderer {

    // Planet specs
    data class VisualPlanet(
        val name: String,
        val size: Float,          // base size
        val orbitRadius: Float,   // base orbit units (scaled dynamically)
        val speed: Float,         // angle change per ms
        val colorHex: String,     // Realistic
        val neonColorHex: String, // Neon Cyber
        val minimalColorHex: String, // Minimal
        val hasRings: Boolean = false,
        val moonCount: Int = 0
    )

    companion object {
        val PLANETS = listOf(
            VisualPlanet("Mercury", size = 6f,  orbitRadius = 55f,  speed = 0.0016f,  colorHex = "#9E9E9E", neonColorHex = "#00E5FF", minimalColorHex = "#757575"),
            VisualPlanet("Venus",   size = 11f, orbitRadius = 85f,  speed = 0.0010f,  colorHex = "#E5D1A0", neonColorHex = "#E100FF", minimalColorHex = "#9E9E9E"),
            VisualPlanet("Earth",   size = 12f, orbitRadius = 120f, speed = 0.0007f,  colorHex = "#2196F3", neonColorHex = "#00FFFF", minimalColorHex = "#BDBDBD", moonCount = 1),
            VisualPlanet("Mars",    size = 8f,  orbitRadius = 155f, speed = 0.0005f,  colorHex = "#FF5722", neonColorHex = "#FF4081", minimalColorHex = "#757575"),
            VisualPlanet("Jupiter", size = 25f, orbitRadius = 210f, speed = 0.0003f,  colorHex = "#FFA726", neonColorHex = "#FFEA00", minimalColorHex = "#9E9E9E", moonCount = 2),
            VisualPlanet("Saturn",  size = 20f, orbitRadius = 275f, speed = 0.00021f, colorHex = "#FFE082", neonColorHex = "#FF9100", minimalColorHex = "#616161", hasRings = true),
            VisualPlanet("Uranus",  size = 16f, orbitRadius = 330f, speed = 0.00014f, colorHex = "#4DD0E1", neonColorHex = "#00E676", minimalColorHex = "#BDBDBD"),
            VisualPlanet("Neptune", size = 15f, orbitRadius = 380f, speed = 0.00010f, colorHex = "#3F51B5", neonColorHex = "#651FFF", minimalColorHex = "#757575")
        )
    }

    // Interactive systems
    data class ShootingStar(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float, // 1.0 down to 0.0
        val color: Int,
        val size: Float
    )

    data class TouchRipple(
        val x: Float,
        val y: Float,
        var radius: Float,
        var maxRadius: Float,
        var alpha: Float // 1.0 to 0.0
    )

    data class Comet(
        var x: Float,
        var y: Float,
        var angle: Float,
        val orbitRadius: Float,
        val color: Int,
        var life: Float
    )

    // Star specification for background
    data class Star(
        val xRatio: Float,
        val yRatio: Float,
        val maxBrightness: Int,
        val flickerSpeed: Float,
        val size: Float
    )

    // State storage
    private var stars: List<Star>? = null
    private val random = Random()
    private val trailsMap = mutableMapOf<String, MutableList<Pair<Float, Float>>>()
    
    // Lists of active animations
    private val shootingStars = mutableListOf<ShootingStar>()
    private val touchRipples = mutableListOf<TouchRipple>()
    private val comets = mutableListOf<Comet>()

    // Paints (reused for performance)
    private val bgPaint = Paint().apply { isAntiAlias = true }
    private val orbitPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
    }
    private val planetPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    private val textPaint = Paint().apply {
        isAntiAlias = true
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }

    // Draw loops helper
    private var lastTime: Long = SystemClock.uptimeMillis()

    // Config overrides loaded dynamically from SharedPrefs/State
    var speedMultiplier: Float = 1.0f
    var orbitStyle: String = "REALISTIC" // REALISTIC, NEON, MINIMAL
    var trailLength: Int = 40
    var starDensity: Int = 150
    var sunColor: Int = Color.parseColor("#FFD700")
    var systemScale: Float = 1.0f
    var isMoonEnabled: Boolean = true
    var interactiveGravity: Boolean = false
    var activePlanets: List<String> = PLANETS.map { it.name }

    // Touch event hook to spawn interactive graphics!
    fun handleTouch(x: Float, y: Float) {
        // Spawn a touch ripple
        touchRipples.add(TouchRipple(x, y, 0f, 180f + random.nextFloat() * 100f, 1.0f))
        
        // Spawn 2 comets orbiting
        val r = 100f + random.nextFloat() * 200f
        comets.add(Comet(
            x = x,
            y = y,
            angle = random.nextFloat() * 3.1415f * 2,
            orbitRadius = r,
            color = if (orbitStyle == "NEON") Color.parseColor("#00FFDD") else Color.WHITE,
            life = 1.0f
        ))

        // Trigger shooting star nearby
        triggerShootingStar(x, y)
    }

    fun triggerShootingStar(startX: Float? = null, startY: Float? = null) {
        val x = startX ?: (random.nextFloat() * 1000f)
        val y = startY ?: (random.nextFloat() * 1500f)
        val angle = random.nextFloat() * 2 * Math.PI
        val velocity = 15f + random.nextFloat() * 25f
        val vx = (cos(angle) * velocity).toFloat()
        val vy = (sin(angle) * velocity).toFloat()
        val col = if (orbitStyle == "NEON") {
            val colors = listOf(Color.CYAN, Color.MAGENTA, Color.YELLOW, Color.GREEN)
            colors[random.nextInt(colors.size)]
        } else {
            Color.WHITE
        }
        shootingStars.add(ShootingStar(x, y, vx, vy, 1.0f, col, 2f + random.nextFloat() * 4f))
    }

    private fun generateStarsIfNeeded(density: Int) {
        if (stars == null || stars!!.size != density) {
            val sList = mutableListOf<Star>()
            for (i in 0 until density) {
                sList.add(Star(
                    xRatio = random.nextFloat(),
                    yRatio = random.nextFloat(),
                    maxBrightness = 100 + random.nextInt(155),
                    flickerSpeed = 0.5f + random.nextFloat() * 2.5f,
                    size = 1f + random.nextFloat() * 3f
                ))
            }
            stars = sList
        }
    }

    // Master render call
    fun draw(canvas: Canvas, width: Float, height: Float, timeMs: Long) {
        val deltaTime = timeMs - lastTime
        lastTime = timeMs

        // Update systems
        updateAnimations(deltaTime)

        // 1. Draw Space Background
        generateStarsIfNeeded(starDensity)
        drawBackground(canvas, width, height, timeMs)

        // Find Center and Scale factor
        val centerX = width / 2f
        val centerY = height / 3f * 1.3f // Bias slightly toward the top-middle for launcher usability
        
        // Let's cap the orbit paths to fit elegant boundaries of the screen
        val maxTargetRadius = (width.coerceAtMost(height) * 0.45f) * systemScale
        val referenceRadius = 380f // match our Neptune base orbit
        val scalePower = maxTargetRadius / referenceRadius

        // 2. Draw Sun
        drawSun(canvas, centerX, centerY, scalePower, timeMs)

        // 3. Draw Orbit Tracks, Trails, and Planets
        for (planet in PLANETS) {
            if (!activePlanets.contains(planet.name)) continue

            val orbitRadiusScaled = planet.orbitRadius * scalePower
            val angle = timeMs * planet.speed * speedMultiplier

            // Planet location
            val px = centerX + cos(angle) * orbitRadiusScaled
            val py = centerY + sin(angle) * orbitRadiusScaled

            // Draw Orbit Track
            drawOrbitTrack(canvas, centerX, centerY, orbitRadiusScaled)

            // Update & Draw Trail
            updateAndDrawTrail(canvas, planet.name, px, py)

            // Draw Moon if enabled
            if (isMoonEnabled && planet.moonCount > 0) {
                drawMoons(canvas, px, py, planet, timeMs)
            }

            // Draw Planet Body
            drawPlanet(canvas, px, py, planet, angle)
        }

        // 4. Draw interactive overlay systems
        drawInteractiveOverlays(canvas)

        // Spawn shooting stars naturally based on random threshold
        if (random.nextFloat() < 0.015f) {
            triggerShootingStar()
        }
    }

    private fun updateAnimations(deltaTime: Long) {
        val dt = if (deltaTime <= 0) 16L else deltaTime
        
        // 1. Update Ripples
        val rippleIterator = touchRipples.iterator()
        while (rippleIterator.hasNext()) {
            val rip = rippleIterator.next()
            rip.radius += 5f * (dt / 16f)
            rip.alpha = (1f - (rip.radius / rip.maxRadius)).coerceIn(0f, 1f)
            if (rip.radius >= rip.maxRadius) {
                rippleIterator.remove()
            }
        }

        // 2. Update Shooting Stars
        val starIterator = shootingStars.iterator()
        while (starIterator.hasNext()) {
            val star = starIterator.next()
            star.x += star.vx * (dt / 16f)
            star.y += star.vy * (dt / 16f)
            star.life -= 0.02f * (dt / 16f)
            if (star.life <= 0f) {
                starIterator.remove()
            }
        }

        // 3. Update Comets
        val cometIterator = comets.iterator()
        while (cometIterator.hasNext()) {
            val comet = cometIterator.next()
            // Comets drift inwards or orbit
            comet.life -= 0.005f * (dt / 16f)
            comet.angle += 0.04f * speedMultiplier * (dt / 16f)
            comet.x += (cos(comet.angle) * 2f).toFloat()
            comet.y += (sin(comet.angle) * 2f).toFloat()
            if (comet.life <= 0f) {
                cometIterator.remove()
            }
        }
    }

    private fun drawBackground(canvas: Canvas, width: Float, height: Float, timeMs: Long) {
        // Space canvas base
        bgPaint.color = Color.parseColor("#060810")
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Draw deep galactic color accents
        glowPaint.shader = RadialGradient(
            width * 0.2f, height * 0.3f, width * 0.8f,
            intArrayOf(Color.parseColor("#150A24"), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, glowPaint)

        glowPaint.shader = RadialGradient(
            width * 0.8f, height * 0.7f, width * 0.9f,
            intArrayOf(Color.parseColor("#081525"), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, glowPaint)
        glowPaint.shader = null // clear

        // Draw twinkling stars
        bgPaint.color = Color.WHITE
        stars?.forEach { star ->
            val cx = star.xRatio * width
            val cy = star.yRatio * height
            // Twinkle calculations using sine modulation
            val wave = sin(timeMs * 0.001f * star.flickerSpeed + star.xRatio * 10f)
            val brightnessOffset = (wave * 40).toInt()
            val alphaVal = (star.maxBrightness + brightnessOffset).coerceIn(40, 255)
            
            bgPaint.alpha = alphaVal
            canvas.drawCircle(cx, cy, star.size, bgPaint)
        }
        bgPaint.alpha = 255
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, scalePower: Float, timeMs: Long) {
        val sunRadius = 38f * systemScale
        
        // 1. Corona pulse radial gradients
        val glowPulse = 1.0f + 0.08f * sin(timeMs * 0.003f)
        val pulseRadius = sunRadius * 2.5f * glowPulse

        val outerColor = Color.TRANSPARENT
        val innerColor = when (orbitStyle) {
            "NEON" -> Color.parseColor("#4D00FFEA")
            "MINIMAL" -> Color.parseColor("#1AFFFFFF")
            else -> Color.parseColor("#4DFF5722") // classic solar orange
        }

        glowPaint.shader = RadialGradient(
            cx, cy, pulseRadius,
            intArrayOf(sunColor, innerColor, outerColor),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, pulseRadius, glowPaint)
        glowPaint.shader = null // Clear shader

        // 2. Draw Sun Core
        planetPaint.color = when (orbitStyle) {
            "MINIMAL" -> Color.WHITE
            "NEON" -> Color.BLACK
            else -> sunColor
        }
        
        canvas.drawCircle(cx, cy, sunRadius, planetPaint)

        // For Neon style, draw bright thin cyan border
        if (orbitStyle == "NEON") {
            planetPaint.style = Paint.Style.STROKE
            planetPaint.color = Color.parseColor("#00FFFF")
            planetPaint.strokeWidth = 3f * systemScale
            canvas.drawCircle(cx, cy, sunRadius, planetPaint)
            planetPaint.style = Paint.Style.FILL // reset
        }
    }

    private fun drawOrbitTrack(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        orbitPaint.strokeWidth = when (orbitStyle) {
            "MINIMAL" -> 1.5f
            "NEON" -> 2.2f
            else -> 1.8f
        }

        when (orbitStyle) {
            "MINIMAL" -> {
                orbitPaint.color = Color.parseColor("#25FFFFFF")
                // Dashed tracks
                orbitPaint.pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
                canvas.drawCircle(cx, cy, radius, orbitPaint)
                orbitPaint.pathEffect = null // reset
            }
            "NEON" -> {
                orbitPaint.color = Color.parseColor("#1500FFEA") // Cyber cyan tracks
                canvas.drawCircle(cx, cy, radius, orbitPaint)
            }
            else -> {
                // Realistic / Standard
                orbitPaint.color = Color.parseColor("#1AFFFFFF")
                canvas.drawCircle(cx, cy, radius, orbitPaint)
            }
        }
    }

    private fun updateAndDrawTrail(canvas: Canvas, name: String, px: Float, py: Float) {
        if (trailLength <= 0) return

        val trail = trailsMap.getOrPut(name) { mutableListOf() }
        trail.add(Pair(px, py))
        if (trail.size > trailLength) {
            trail.removeAt(0)
        }

        if (trail.size < 2) return

        orbitPaint.style = Paint.Style.STROKE
        orbitPaint.strokeWidth = 3.5f

        val path = Path()
        path.moveTo(trail[0].first, trail[0].second)
        for (i in 1 until trail.size) {
            path.lineTo(trail[i].first, trail[i].second)
        }

        // Draw multiple times or with dynamic alpha path
        val baseColor = when (orbitStyle) {
            "NEON" -> Color.parseColor("#00FFDD")
            "MINIMAL" -> Color.parseColor("#60FFFFFF")
            else -> Color.parseColor("#FFD700")
        }

        // Render fading gradient line
        orbitPaint.color = baseColor
        orbitPaint.alpha = 60
        canvas.drawPath(path, orbitPaint)
        
        // Reset paints
        orbitPaint.alpha = 255
    }

    private fun drawMoons(canvas: Canvas, px: Float, py: Float, planet: VisualPlanet, timeMs: Long) {
        val moonRadius = 3f * systemScale
        for (i in 0 until planet.moonCount) {
            val moonSpeed = 0.007f + 0.003f * i
            val moonDist = planet.size * systemScale + 12f + i * 8f
            val moonAngle = timeMs * moonSpeed * speedMultiplier + (i * 180f)

            val mx = px + cos(moonAngle) * moonDist
            val my = py + sin(moonAngle) * moonDist

            planetPaint.color = when (orbitStyle) {
                "MINIMAL" -> Color.parseColor("#9E9E9E")
                "NEON" -> Color.parseColor("#FF00FF")
                else -> Color.parseColor("#E0E0E0")
            }
            canvas.drawCircle(mx.toFloat(), my.toFloat(), moonRadius, planetPaint)
        }
    }

    private fun drawPlanet(canvas: Canvas, px: Float, py: Float, planet: VisualPlanet, currentAngle: Float) {
        val planetarySize = planet.size * systemScale

        val color = when (orbitStyle) {
            "MINIMAL" -> Color.parseColor(planet.minimalColorHex)
            "NEON" -> Color.parseColor(planet.neonColorHex)
            else -> Color.parseColor(planet.colorHex)
        }

        planetPaint.color = color

        // Draw planet sphere
        canvas.drawCircle(px, py, planetarySize, planetPaint)

        // Draw realistic sphere shadow/gradient overlay
        if (orbitStyle == "REALISTIC") {
            // Radial overlay shadow to make it 3D!
            // Source is solar light from (cx, cy), so the lit side points to Sun!
            glowPaint.shader = RadialGradient(
                px - cos(currentAngle) * (planetarySize * 0.3f),
                py - sin(currentAngle) * (planetarySize * 0.3f),
                planetarySize * 1.3f,
                intArrayOf(Color.parseColor("#00000000"), Color.parseColor("#CD000000")),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, planetarySize, glowPaint)
            glowPaint.shader = null
        } else if (orbitStyle == "NEON") {
            // Draw neon energy stroke
            orbitPaint.color = color
            orbitPaint.strokeWidth = 2.5f * systemScale
            canvas.drawCircle(px, py, planetarySize + 3f * systemScale, orbitPaint)
        }

        // Draw Saturn's Rings!
        if (planet.hasRings) {
            val ringWidth = planetarySize * 1.9f
            val ringHeight = planetarySize * 0.5f
            orbitPaint.color = when (orbitStyle) {
                "MINIMAL" -> Color.parseColor("#40FFFFFF")
                "NEON" -> Color.parseColor("#FFFF00")
                else -> Color.parseColor("#A6FFE082")
            }
            orbitPaint.strokeWidth = 4f * systemScale
            
            // Draw tilted oval rings
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(-15f) // tilt Saturn's rings slightly for aesthetic realism
            canvas.drawOval(-ringWidth, -ringHeight, ringWidth, ringHeight, orbitPaint)
            canvas.restore()
        }
    }

    private fun drawInteractiveOverlays(canvas: Canvas) {
        // 1. Draw Touch Ripples
        orbitPaint.style = Paint.Style.STROKE
        for (rip in touchRipples) {
            orbitPaint.color = if (orbitStyle == "NEON") Color.CYAN else Color.WHITE
            orbitPaint.alpha = (rip.alpha * 150).toInt().coerceIn(0, 255)
            orbitPaint.strokeWidth = 3f
            canvas.drawCircle(rip.x, rip.y, rip.radius, orbitPaint)
        }
        orbitPaint.alpha = 255

        // 2. Draw Shooting Stars
        planetPaint.style = Paint.Style.FILL
        for (ss in shootingStars) {
            planetPaint.color = ss.color
            planetPaint.alpha = (ss.life * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(ss.x, ss.y, ss.size, planetPaint)
        }
        planetPaint.alpha = 255

        // 3. Draw Captive Comets
        for (comet in comets) {
            planetPaint.color = comet.color
            planetPaint.alpha = (comet.life * 200).toInt().coerceIn(0, 255)
            canvas.drawCircle(comet.x, comet.y, 4f, planetPaint)
        }
        planetPaint.alpha = 255
    }
}
