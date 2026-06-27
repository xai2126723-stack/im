package com.example.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Preset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarSystemScreen(viewModel: SolarSystemViewModel) {

    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isTablet = config.screenWidthDp >= 600

    // Collect slider settings
    val speedMultiplier by viewModel.speedMultiplier.collectAsStateWithLifecycle()
    val orbitStyle by viewModel.orbitStyle.collectAsStateWithLifecycle()
    val trailLength by viewModel.trailLength.collectAsStateWithLifecycle()
    val starDensity by viewModel.starDensity.collectAsStateWithLifecycle()
    val sunColorHex by viewModel.sunColorHex.collectAsStateWithLifecycle()
    val systemScale by viewModel.systemScale.collectAsStateWithLifecycle()
    val isMoonEnabled by viewModel.isMoonEnabled.collectAsStateWithLifecycle()
    val interactiveGravity by viewModel.interactiveGravity.collectAsStateWithLifecycle()
    val activePlanets by viewModel.activePlanets.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val currentPresetId by viewModel.currentPresetId.collectAsStateWithLifecycle()

    // Screen dynamic states
    var activeTab by remember { mutableStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    // Setup an infinite loop reference to refresh live pre-render
    val infiniteTransition = rememberInfiniteTransition(label = "CanvasRefresher")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tick"
    )

    // Setup one-off native renderer inside in-app preview
    val inlineRenderer = remember { SolarSystemRenderer() }
    
    // Sync UI settings into our inline renderer on changes
    LaunchedEffect(
        speedMultiplier, orbitStyle, trailLength, starDensity,
        sunColorHex, systemScale, isMoonEnabled, interactiveGravity, activePlanets
    ) {
        inlineRenderer.speedMultiplier = speedMultiplier
        inlineRenderer.orbitStyle = orbitStyle
        inlineRenderer.trailLength = trailLength
        inlineRenderer.starDensity = starDensity
        try {
            inlineRenderer.sunColor = android.graphics.Color.parseColor(sunColorHex)
        } catch (_: Exception) {
            inlineRenderer.sunColor = android.graphics.Color.parseColor("#FFB300")
        }
        inlineRenderer.systemScale = systemScale
        inlineRenderer.isMoonEnabled = isMoonEnabled
        inlineRenderer.interactiveGravity = interactiveGravity
        inlineRenderer.activePlanets = activePlanets.toList()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cosmic Canvas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF070913),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF070913)
    ) { innerPadding ->

        if (isTablet) {
            // Adaptive Side-by-Side Tablet Canvas Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Left interactive preview panel (55% width)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1.1f)
                        .background(Color.Black)
                        .border(1.dp, Color(0xFF1E2135))
                ) {
                    CanvasPreviewBlock(
                        renderer = inlineRenderer,
                        tick = tick
                    )
                    
                    // Trigger comet tip
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xE6070913))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "💡 Tap preview space to craft interactive orbits!",
                            fontSize = 11.sp,
                            color = Color.Cyan
                        )
                    }
                }

                // Right configurations form (45% width)
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.9f)
                        .background(Color(0xFF0B0E1B))
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    ActionControlHub(
                        viewModel = viewModel,
                        currentPresetId = currentPresetId,
                        onSavePresetClicked = { showSaveDialog = true }
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    DesignTabPanel(
                        activeTab = activeTab,
                        onTabSelection = { activeTab = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(modifier = Modifier.weight(1.1f)) {
                        ActiveTabContent(
                            tabIndex = activeTab,
                            viewModel = viewModel,
                            presets = presets,
                            currentPresetId = currentPresetId,
                            speedMultiplier = speedMultiplier,
                            orbitStyle = orbitStyle,
                            trailLength = trailLength,
                            starDensity = starDensity,
                            sunColorHex = sunColorHex,
                            systemScale = systemScale,
                            isMoonEnabled = isMoonEnabled,
                            interactiveGravity = interactiveGravity,
                            activePlanets = activePlanets
                        )
                    }
                }
            }
        } else {
            // Portrait Mobile Canvas Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Interactive dynamic Preview (40% weight)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.9f)
                        .background(Color.Black)
                ) {
                    CanvasPreviewBlock(
                        renderer = inlineRenderer,
                        tick = tick
                    )

                    // Overlay Tip
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x99000000))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "✨ Tap stars to craft comets",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                }

                // Custom control layout dashboard (60% weight)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.1f),
                    color = Color(0xFF0A0D1A),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        ActionControlHub(
                            viewModel = viewModel,
                            currentPresetId = currentPresetId,
                            onSavePresetClicked = { showSaveDialog = true }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        DesignTabPanel(
                            activeTab = activeTab,
                            onTabSelection = { activeTab = it }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            ActiveTabContent(
                                tabIndex = activeTab,
                                viewModel = viewModel,
                                presets = presets,
                                currentPresetId = currentPresetId,
                                speedMultiplier = speedMultiplier,
                                orbitStyle = orbitStyle,
                                trailLength = trailLength,
                                starDensity = starDensity,
                                sunColorHex = sunColorHex,
                                systemScale = systemScale,
                                isMoonEnabled = isMoonEnabled,
                                interactiveGravity = interactiveGravity,
                                activePlanets = activePlanets
                            )
                        }
                    }
                }
            }
        }

        // Save preset configuration Dialog
        if (showSaveDialog) {
            Dialog(onDismissRequest = { showSaveDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2139))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.Cyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Save Custom Solar Set",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        TextField(
                            value = newPresetName,
                            onValueChange = { newPresetName = it },
                            placeholder = { Text("E.g. Golden Halo, Hyper Neon") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preset_name_input"),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF090D1A),
                                unfocusedContainerColor = Color(0xFF090D1A),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showSaveDialog = false }) {
                                Text("Cancel", color = Color.LightGray)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newPresetName.isNotBlank()) {
                                        viewModel.saveCurrentConfiguration(newPresetName.trim())
                                        newPresetName = ""
                                        showSaveDialog = false
                                        Toast.makeText(context, "Preset created! Check Presets Tab", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("save_preset_confirm")
                            ) {
                                Text("Save Preset")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanvasPreviewBlock(
    renderer: SolarSystemRenderer,
    tick: Float
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    renderer.handleTouch(offset.x, offset.y)
                }
            }
            .testTag("solar_system_canvas")
    ) {
        // Evaluate ticker to force animation redraw loops
        val ticker = tick
        drawIntoCanvas { canvas ->
            renderer.draw(
                canvas.nativeCanvas,
                size.width,
                size.height,
                SystemClock.uptimeMillis()
            )
        }
    }
}

@Composable
fun ActionControlHub(
    viewModel: SolarSystemViewModel,
    currentPresetId: Int?,
    onSavePresetClicked: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Save preset controller
        OutlinedButton(
            onClick = onSavePresetClicked,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Cyan),
            border = BorderStroke(1.dp, Color(0xFF225577)),
            modifier = Modifier
                .testTag("save_preset_button")
                .weight(1f)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Save Preset", fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Set live wallpaper trigger
        Button(
            onClick = {
                try {
                    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                        putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            ComponentName(context, "com.example.service.SolarSystemWallpaperService")
                        )
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Open Settings -> Wallpaper -> Live Wallpapers and select: Solar System Dynamic Live Wallpaper",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .testTag("apply_wallpaper_button")
                .weight(1.1f)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Apply Wallpaper", fontSize = 13.sp)
        }
    }
}

@Composable
fun DesignTabPanel(
    activeTab: Int,
    onTabSelection: (Int) -> Unit
) {
    val tabs = listOf("Presets", "Cosmos", "Planets")
    TabRow(
        selectedTabIndex = activeTab,
        containerColor = Color.Transparent,
        contentColor = Color.White,
        divider = { Divider(color = Color(0xFF1E2135)) }
    ) {
        tabs.forEachIndexed { index, label ->
            Tab(
                selected = activeTab == index,
                onClick = { onTabSelection(index) },
                text = {
                    Text(
                        text = label,
                        fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier.testTag("tab_$label")
            )
        }
    }
}

@Composable
fun ActiveTabContent(
    tabIndex: Int,
    viewModel: SolarSystemViewModel,
    presets: List<Preset>,
    currentPresetId: Int?,
    speedMultiplier: Float,
    orbitStyle: String,
    trailLength: Int,
    starDensity: Int,
    sunColorHex: String,
    systemScale: Float,
    isMoonEnabled: Boolean,
    interactiveGravity: Boolean,
    activePlanets: Set<String>
) {
    when (tabIndex) {
        0 -> PresetsTab(
            viewModel = viewModel,
            presets = presets,
            currentPresetId = currentPresetId
        )
        1 -> CosmosTab(
            viewModel = viewModel,
            speedMultiplier = speedMultiplier,
            orbitStyle = orbitStyle,
            trailLength = trailLength,
            starDensity = starDensity,
            sunColorHex = sunColorHex,
            systemScale = systemScale,
            isMoonEnabled = isMoonEnabled,
            interactiveGravity = interactiveGravity
        )
        2 -> PlanetsTab(
            viewModel = viewModel,
            activePlanets = activePlanets
        )
    }
}

@Composable
fun PresetsTab(
    viewModel: SolarSystemViewModel,
    presets: List<Preset>,
    currentPresetId: Int?
) {
    if (presets.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(presets) { preset ->
                val isActive = currentPresetId == preset.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.applyPreset(preset) }
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) Color.Cyan else Color(0xFF1E2135),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("preset_card_${preset.name}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) Color(0xFF161A33) else Color(0xFF111424)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.name,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Speed: ${String.format("%.1fx", preset.speedMultiplier)} • Style: ${preset.orbitStyle.lowercase()}",
                                fontSize = 12.sp,
                                color = Color.LightGray
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Cyan)
                                        .size(8.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            
                            // Delete button (Prevent deleting first 3 system templates for safety)
                            if (preset.id > 4) {
                                IconButton(
                                    onClick = { viewModel.deletePreset(preset) },
                                    modifier = Modifier.testTag("delete_preset_${preset.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete style",
                                        tint = Color(0xFFFF5252),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CosmosTab(
    viewModel: SolarSystemViewModel,
    speedMultiplier: Float,
    orbitStyle: String,
    trailLength: Int,
    starDensity: Int,
    sunColorHex: String,
    systemScale: Float,
    isMoonEnabled: Boolean,
    interactiveGravity: Boolean
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Orbit Style selection
        item {
            Column {
                Text(
                    text = "Cosmo Style",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("REALISTIC", "NEON", "MINIMAL").forEach { style ->
                        val selected = orbitStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color(0xFF161A30))
                                .border(1.dp, if (selected) Color.Cyan else Color(0xFF2E324A), RoundedCornerShape(8.dp))
                                .clickable { viewModel.setOrbitStyle(style) }
                                .padding(vertical = 10.dp)
                                .testTag("style_button_$style"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style,
                                color = if (selected) Color.White else Color.LightGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Section: Color Picker for Sun
        item {
            Column {
                Text(
                    text = "Sun Flare Color",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val colors = listOf(
                        "#FFB300" to "Orange",   // Classic orange sun
                        "#00E5FF" to "E-Cyan",   // Cyber sun
                        "#FF3D00" to "Flare",    // Solar flare red
                        "#E040FB" to "Fuchsia",  // Nebula pink
                        "#FFFFFF" to "White"     // Minimal star white
                    )
                    items(colors) { (hex, name) ->
                        val isActive = sunColorHex == hex
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(hex)))
                                .size(36.dp)
                                .border(
                                    width = if (isActive) 3.dp else 1.dp,
                                    color = if (isActive) Color.Cyan else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setSunColorHex(hex) }
                                .testTag("color_picker_$name")
                        )
                    }
                }
            }
        }

        // Slider: System Rotation Speed
        item {
            CustomSliderCard(
                title = "Warp speed factor",
                value = speedMultiplier,
                valueRange = 0.1f..5.0f,
                label = "${String.format("%.1f", speedMultiplier)}x",
                onValueChange = { viewModel.setSpeedMultiplier(it) },
                icon = Icons.Default.PlayArrow,
                testTagName = "speed_slider"
            )
        }

        // Slider: Trail length
        item {
            CustomSliderCard(
                title = "Tail orbit glow buffer",
                value = trailLength.toFloat(),
                valueRange = 0f..100f,
                label = "${trailLength} units",
                onValueChange = { viewModel.setTrailLength(it.roundToInt()) },
                icon = Icons.Default.Favorite,
                testTagName = "trail_slider"
            )
        }

        // Slider: Twinkles density
        item {
            CustomSliderCard(
                title = "Atmosphere stars count",
                value = starDensity.toFloat(),
                valueRange = 50f..300f,
                label = "${starDensity} stars",
                onValueChange = { viewModel.setStarDensity(it.roundToInt()) },
                icon = Icons.Default.Star,
                testTagName = "star_slider"
            )
        }

        // Slider: Space core scale
        item {
            CustomSliderCard(
                title = "Compactness ratio",
                value = systemScale,
                valueRange = 0.7f..1.5f,
                label = "${String.format("%.1f", systemScale)}x",
                onValueChange = { viewModel.setSystemScale(it) },
                icon = Icons.Default.Menu,
                testTagName = "scale_slider"
            )
        }

        // Switches: Moon and Gravity Event
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Moons Switch
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141728))
                        .padding(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Render Moons", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = isMoonEnabled,
                                onCheckedChange = { viewModel.setMoonEnabled(it) },
                                modifier = Modifier.testTag("moon_switch")
                            )
                        }
                        Text("Show orbiting satellites", fontSize = 11.sp, color = Color.LightGray)
                    }
                }

                // Gravity Switch
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141728))
                        .padding(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Warp Gravity", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = interactiveGravity,
                                onCheckedChange = { viewModel.setInteractiveGravity(it) },
                                modifier = Modifier.testTag("gravity_switch")
                            )
                        }
                        Text("Slightly warp trails on touch", fontSize = 11.sp, color = Color.LightGray)
                    }
                }
            }
        }
    }
}

@Composable
fun PlanetsTab(
    viewModel: SolarSystemViewModel,
    activePlanets: Set<String>
) {
    Column {
        Text(
            text = "Celestial Body Visibility",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 10.dp)
        )
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val planetsList = SolarSystemRenderer.PLANETS
            items(planetsList) { planet ->
                val isVisible = activePlanets.contains(planet.name)
                val color = Color(android.graphics.Color.parseColor(planet.colorHex))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (isVisible) Color(0xFF2F324D) else Color(0xFF151829),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.togglePlanet(planet.name) }
                        .testTag("planet_item_${planet.name}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isVisible) Color(0xFF131628) else Color(0xFF0C0E1C)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Colored badge representing planet
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(color)
                                    .size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = planet.name,
                                color = if (isVisible) Color.White else Color.Gray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        // Checkbox indicators
                        Checkbox(
                            checked = isVisible,
                            onCheckedChange = { viewModel.togglePlanet(planet.name) },
                            modifier = Modifier.testTag("planet_checkbox_${planet.name}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomSliderCard(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    label: String,
    onValueChange: (Float) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTagName: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141728))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.Cyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = label,
                    color = Color.Cyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTagName)
            )
        }
    }
}
