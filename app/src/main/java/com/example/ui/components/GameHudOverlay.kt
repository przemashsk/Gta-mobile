package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraMode
import com.example.data.model.MissionDefinition
import com.example.engine3d.BlipType
import com.example.engine3d.CityWorldBuilder
import com.example.engine3d.HudSnapshot
import com.example.engine3d.InputControls
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.MintCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.SunsetGold
import com.example.ui.theme.ViceNightBg
import com.example.ui.theme.ViceSurface
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private class LiveControlState {
    var inVehicle: Boolean = false
    var joyX: Float = 0f
    var joyY: Float = 0f
    var gas: Boolean = false
    var brake: Boolean = false
    var nitro: Boolean = false
    var drift: Boolean = false
    var sprint: Boolean = false
}

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    cash: Int,
    cameraMode: CameraMode,
    dayCycleAuto: Boolean,
    isPaused: Boolean,
    onControlsChanged: (InputControls) -> Unit,
    onOrbitCamera: (Float) -> Unit,
    onToggleVehicle: () -> Unit,
    onSummonCar: () -> Unit,
    onCycleCamera: () -> Unit,
    onStartNearbyMission: (MissionDefinition) -> Unit,
    onCancelMission: () -> Unit,
    onSetDayTime: (Float, Boolean) -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenMissions: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val live = remember { LiveControlState() }
    live.inVehicle = hud.inVehicle
    val currentOnControlsChanged by rememberUpdatedState(onControlsChanged)
    val currentOnOrbitCamera by rememberUpdatedState(onOrbitCamera)
    var showTimePanel by remember { mutableStateOf(false) }

    fun pushControls() {
        if (live.inVehicle) {
            val stickThrottle = if (!live.gas && !live.brake && live.joyY < -0.28f) {
                ((-live.joyY - 0.28f) / 0.72f).coerceIn(0f, 1f)
            } else 0f
            val stickBrake = if (!live.gas && !live.brake && live.joyY > 0.35f) {
                ((live.joyY - 0.35f) / 0.65f).coerceIn(0f, 1f)
            } else 0f

            currentOnControlsChanged(
                InputControls(
                    throttle = if (live.gas) 1f else stickThrottle,
                    brake = if (live.brake) 1f else stickBrake,
                    steer = live.joyX.coerceIn(-1f, 1f),
                    handbrake = live.drift,
                    nitro = live.nitro
                )
            )
        } else {
            currentOnControlsChanged(
                InputControls(
                    moveX = live.joyX,
                    moveY = live.joyY,
                    sprint = live.sprint
                )
            )
        }
    }

    LaunchedEffect(hud.inVehicle) {
        live.gas = false
        live.brake = false
        live.drift = false
        live.nitro = false
        live.sprint = false
        pushControls()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Touch-drag camera orbit surface behind interactive HUD widgets
        if (!isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            currentOnOrbitCamera(-dragAmount * 0.28f)
                        }
                    }
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val isNarrow = maxWidth < 430.dp
            val isLandscape = maxWidth > maxHeight
            val isShortLandscape = isLandscape && maxHeight < 460.dp
            val radarSize = when {
                isShortLandscape -> 78.dp
                isNarrow -> 88.dp
                isLandscape -> 104.dp
                else -> 114.dp
            }
            val joySize = when {
                isShortLandscape -> 104.dp
                isNarrow -> 116.dp
                isLandscape -> 122.dp
                else -> 136.dp
            }

            // TOP BAR: Minimap + Vitals (Left) | Mission/Banner (Center on wide) | Cash + Camera + Pause (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    MinimapRadar(
                        hud = hud,
                        modifier = Modifier.size(radarSize)
                    )
                    Column(
                        modifier = Modifier
                            .width(radarSize)
                            .background(ViceNightBg.copy(alpha = 0.76f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        StatMiniBar(value = hud.health / 100f, color = MintCash, label = "HP")
                        StatMiniBar(value = hud.armor / 100f, color = NeonCyan, label = "ARM")
                        if (hud.inVehicle) {
                            StatMiniBar(value = hud.nitro / 100f, color = NeonMagenta, label = "NOS")
                        }
                    }
                }

                if (!isNarrow) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MissionAndBannerCluster(hud = hud)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = ViceNightBg.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintCash.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "$$cash",
                                style = if (isNarrow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                                color = MintCash,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }

                        IconButton(
                            onClick = onCycleCamera,
                            modifier = Modifier
                                .size(48.dp)
                                .background(ViceNightBg.copy(alpha = 0.80f), CircleShape)
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                                .testTag("camera_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = cameraMode.displayName,
                                tint = NeonCyan
                            )
                        }

                        IconButton(
                            onClick = { onPauseChanged(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .background(ViceNightBg.copy(alpha = 0.80f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = "Pauza",
                                tint = Color.White
                            )
                        }
                    }

                    val hr = hud.dayTimeHour.toInt().coerceIn(0, 23)
                    val min = ((hud.dayTimeHour - hr) * 60).toInt().coerceIn(0, 59)
                    val phaseLabel = when {
                        hud.dayTimeHour < 5.5f || hud.dayTimeHour >= 20.5f -> "NOC"
                        hud.dayTimeHour < 8.5f -> "ŚWIT"
                        hud.dayTimeHour < 16.5f -> "DZIEŃ"
                        else -> "ZACHÓD"
                    }
                    Surface(
                        color = ViceNightBg.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable { showTimePanel = !showTimePanel }
                            .testTag("time_cycle_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = "Pora dnia",
                                tint = SunsetGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "%02d:%02d • %s".format(hr, min, phaseLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    if (hud.wantedStars > 0) {
                        WantedStarsPill(hud = hud)
                    }
                }
            }

            // On narrow portrait screens, place Mission & Banner neatly below top bar so nothing overlaps radar/vitals
            if (isNarrow) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = radarSize + 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MissionAndBannerCluster(hud = hud)
                }
            }

            // Quick Day/Night Time Control Drawer
            if (showTimePanel) {
                Surface(
                    color = ViceSurface.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 98.dp)
                        .widthIn(max = 276.dp)
                        .fillMaxWidth(0.75f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CYKL DNIA I NOCY", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Auto", style = MaterialTheme.typography.labelSmall)
                                Switch(
                                    checked = dayCycleAuto,
                                    onCheckedChange = { onSetDayTime(hud.dayTimeHour, it) }
                                )
                            }
                        }
                        Slider(
                            value = hud.dayTimeHour,
                            onValueChange = { onSetDayTime(it, false) },
                            valueRange = 0f..23.9f,
                            colors = SliderDefaults.colors(thumbColor = SunsetGold, activeTrackColor = NeonCyan)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Świt" to 6.5f, "Dzień" to 12.5f, "Zachód" to 18.0f, "Noc" to 23.0f).forEach { (lbl, h) ->
                                Surface(
                                    color = ViceNightBg,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetDayTime(h, dayCycleAuto) }
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp, horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Context Prompts above bottom controls (never colliding with joystick or pedals)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isShortLandscape) 122.dp else if (hud.inVehicle) 146.dp else 132.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                hud.nearbyMission?.let { mission ->
                    Button(
                        onClick = { onStartNearbyMission(mission) },
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetGold, contentColor = ViceNightBg),
                        modifier = Modifier.testTag("start_nearby_mission_button")
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("MISJA: ${mission.title}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (hud.nearGarageBay) {
                    Button(
                        onClick = onOpenGarage,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ViceNightBg),
                        modifier = Modifier.testTag("open_garage_inworld_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WARSZTAT 3D", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            // BOTTOM CONTROLS: Zero-Slop Multi-Touch Joystick (Left) + Action Cluster (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualAnalogStick(
                    label = if (hud.inVehicle) "KIEROWNICA" else "RUCH",
                    onStickMoved = { x, y ->
                        live.joyX = x
                        live.joyY = y
                        pushControls()
                    },
                    modifier = Modifier.size(joySize)
                )

                // Speedometer Pill on wide screens stays centered; on narrow screens sits tucked above pedals
                if (hud.inVehicle && !isNarrow) {
                    SpeedometerPill(hud = hud)
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (hud.inVehicle && isNarrow) {
                        SpeedometerPill(hud = hud)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (!hud.inVehicle) {
                            TapControlButton(
                                label = "AUTO",
                                icon = Icons.Default.DirectionsCar,
                                accent = SunsetGold,
                                onClick = onSummonCar,
                                widthDp = if (isNarrow) 62 else 70,
                                testTag = "summon_car_button"
                            )
                        }
                        if (hud.inVehicle || hud.canEnterVehicle) {
                            TapControlButton(
                                label = if (hud.inVehicle) "WYJDŹ" else "WSIĄDŹ",
                                icon = Icons.Default.DirectionsCar,
                                accent = NeonCyan,
                                onClick = onToggleVehicle,
                                widthDp = if (isNarrow) 68 else 76,
                                testTag = "enter_exit_car_button"
                            )
                        }
                    }

                    if (hud.inVehicle) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HoldTouchButton(
                                label = "DRIFT",
                                icon = null,
                                accent = SunsetGold,
                                widthDp = if (isNarrow) 64 else 72,
                                heightDp = 48,
                                onPressChanged = {
                                    live.drift = it
                                    pushControls()
                                },
                                testTag = "drift_button"
                            )
                            HoldTouchButton(
                                label = "NITRO",
                                icon = Icons.Default.Bolt,
                                accent = NeonMagenta,
                                widthDp = if (isNarrow) 64 else 72,
                                heightDp = 48,
                                onPressChanged = {
                                    live.nitro = it
                                    pushControls()
                                },
                                testTag = "nitro_button"
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HoldTouchButton(
                                label = "HAMULEC",
                                icon = null,
                                accent = CrimsonAlert,
                                widthDp = if (isNarrow) 70 else 78,
                                heightDp = if (isNarrow) 54 else 60,
                                onPressChanged = {
                                    live.brake = it
                                    pushControls()
                                },
                                testTag = "brake_button"
                            )
                            HoldTouchButton(
                                label = "GAZ",
                                icon = null,
                                accent = MintCash,
                                widthDp = if (isNarrow) 76 else 86,
                                heightDp = if (isNarrow) 58 else 64,
                                onPressChanged = {
                                    live.gas = it
                                    pushControls()
                                },
                                testTag = "gas_button"
                            )
                        }
                    } else {
                        HoldTouchButton(
                            label = "SPRINT",
                            icon = Icons.Default.DirectionsRun,
                            accent = NeonMagenta,
                            widthDp = if (isNarrow) 88 else 98,
                            heightDp = 56,
                            onPressChanged = {
                                live.sprint = it
                                pushControls()
                            },
                            testTag = "sprint_button"
                        )
                    }
                }
            }

            // PAUSE MENU OVERLAY
            if (isPaused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ViceNightBg.copy(alpha = 0.86f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ViceSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "PAUZA • METRO VICE",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NeonCyan
                            )
                            Button(
                                onClick = { onPauseChanged(false) },
                                modifier = Modifier.fillMaxWidth().testTag("resume_game_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ViceNightBg)
                            ) {
                                Text("WZNÓW GRĘ", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenMissions,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("LISTA MISJI")
                            }
                            OutlinedButton(
                                onClick = onOpenGarage,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("WARSZTAT POJAZDÓW 3D")
                            }
                            OutlinedButton(
                                onClick = onOpenWardrobe,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Checkroom, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("GARDEROBA POSTACI 3D")
                            }
                            if (hud.activeMission != null) {
                                OutlinedButton(
                                    onClick = {
                                        onCancelMission()
                                        onPauseChanged(false)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("PORZUĆ AKTYWNĄ MISJĘ", color = CrimsonAlert)
                                }
                            }
                            OutlinedButton(
                                onClick = onExitToMenu,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("WRÓĆ DO MENU GŁÓWNEGO")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionAndBannerCluster(hud: HudSnapshot) {
    hud.activeMission?.let { mission ->
        Surface(
            color = ViceNightBg.copy(alpha = 0.84f),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SunsetGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = mission.title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = SunsetGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${hud.missionTimeLeft.toInt().coerceAtLeast(0)}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hud.missionTimeLeft < 15f) CrimsonAlert else Color.White
                    )
                }
                Text(
                    text = hud.missionObjectiveText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    AnimatedVisibility(
        visible = hud.statusBanner != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Surface(
            color = if (hud.statusBannerPositive) ViceNightBg.copy(alpha = 0.88f) else CrimsonAlert.copy(alpha = 0.92f),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (hud.statusBannerPositive) NeonCyan else Color.White
            )
        ) {
            Text(
                text = hud.statusBanner ?: "",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun WantedStarsPill(hud: HudSnapshot) {
    Surface(
        color = ViceNightBg.copy(alpha = 0.84f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (hud.isEvading) PoliceBlue else CrimsonAlert
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(5) { idx ->
                    val active = idx < hud.wantedStars
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Pościg",
                        tint = when {
                            !active -> Color.White.copy(alpha = 0.18f)
                            hud.isEvading -> PoliceBlue
                            else -> SunsetGold
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (hud.bustProgress > 0.05f) {
                Text(
                    text = "ZATRZYMANIE ${(hud.bustProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonAlert
                )
            } else if (hud.isEvading) {
                Text(
                    text = "GUBIENIE POŚCIGU...",
                    style = MaterialTheme.typography.labelSmall,
                    color = PoliceBlue
                )
            }
        }
    }
}

@Composable
private fun SpeedometerPill(hud: HudSnapshot) {
    Surface(
        color = ViceNightBg.copy(alpha = 0.80f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
    ) {
        Text(
            text = "${hud.speedKmh} KM/H • ${hud.vehicleName}",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun StatMiniBar(value: Float, color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = color, fontSize = 9.sp)
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color.White.copy(alpha = 0.14f)
        )
    }
}

@Composable
private fun MinimapRadar(hud: HudSnapshot, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ViceNightBg.copy(alpha = 0.86f),
        border = androidx.compose.foundation.BorderStroke(2.dp, NeonCyan.copy(alpha = 0.7f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val scale = size.minDimension / 240f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f

            val camRad = Math.toRadians(hud.camYawDeg.toDouble())
            val fwdX = sin(camRad).toFloat()
            val fwdZ = cos(camRad).toFloat()
            val rightX = -cos(camRad).toFloat()
            val rightZ = sin(camRad).toFloat()

            fun toRadar(worldX: Float, worldZ: Float): Offset {
                val dx = worldX - hud.playerX
                val dz = worldZ - hud.playerZ
                val relRight = dx * rightX + dz * rightZ
                val relFwd = dx * fwdX + dz * fwdZ
                return Offset(cx + relRight * scale, cy - relFwd * scale)
            }

            // Draw road grid lines rotated into camera radar space
            for (line in CityWorldBuilder.ROAD_LINES) {
                val hStart = toRadar(-220f, line)
                val hEnd = toRadar(220f, line)
                drawLine(color = Color(0xFF394366), start = hStart, end = hEnd, strokeWidth = 3f)

                val vStart = toRadar(line, -220f)
                val vEnd = toRadar(line, 220f)
                drawLine(color = Color(0xFF394366), start = vStart, end = vEnd, strokeWidth = 3f)
            }

            // Blips clamped cleanly inside radar bounds
            val pad = 6f
            for (blip in hud.blips) {
                val raw = toRadar(blip.x, blip.z)
                val clampedX = raw.x.coerceIn(pad, size.width - pad)
                val clampedY = raw.y.coerceIn(pad, size.height - pad)
                val color = when (blip.type) {
                    BlipType.POLICE -> if (hud.wantedStars > 0) CrimsonAlert else PoliceBlue
                    BlipType.MISSION_TARGET -> SunsetGold
                    BlipType.MISSION_START -> NeonMagenta
                    BlipType.GARAGE_PAY_SPRAY -> NeonCyan
                    BlipType.PLAYER_CAR -> MintCash
                }
                val r = if (blip.type == BlipType.MISSION_TARGET) 5.5f else 4f
                drawCircle(color = color, radius = r, center = Offset(clampedX, clampedY))
            }

            // Player directional arrow relative to camera forward
            var relYaw = (hud.playerYawDeg - hud.camYawDeg) % 360f
            if (relYaw > 180f) relYaw -= 360f
            if (relYaw < -180f) relYaw += 360f
            rotate(degrees = -relYaw, pivot = Offset(cx, cy)) {
                val path = Path().apply {
                    moveTo(cx, cy - 8f)
                    lineTo(cx + 6f, cy + 6f)
                    lineTo(cx, cy + 3f)
                    lineTo(cx - 6f, cy + 6f)
                    close()
                }
                drawPath(path, color = Color.White)
            }
        }
    }
}

@Composable
private fun VirtualAnalogStick(
    label: String,
    onStickMoved: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnStickMoved by rememberUpdatedState(onStickMoved)
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .background(ViceNightBg.copy(alpha = 0.56f), CircleShape)
            .border(2.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val centerX = size.width * 0.5f
                    val centerY = size.height * 0.5f
                    val maxR = size.width * 0.38f

                    fun updateFromPos(pos: Offset) {
                        val dx = pos.x - centerX
                        val dy = pos.y - centerY
                        val dist = hypot(dx, dy)
                        val clampedX = if (dist > maxR) dx * (maxR / dist) else dx
                        val clampedY = if (dist > maxR) dy * (maxR / dist) else dy
                        knobX = clampedX
                        knobY = clampedY
                        val normX = (clampedX / maxR).coerceIn(-1f, 1f)
                        val normY = (clampedY / maxR).coerceIn(-1f, 1f)
                        val deadX = if (abs(normX) < 0.06f) 0f else normX
                        val deadY = if (abs(normY) < 0.06f) 0f else normY
                        currentOnStickMoved(deadX, deadY)
                    }

                    updateFromPos(down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                        if (pointer == null || !pointer.pressed) {
                            knobX = 0f
                            knobY = 0f
                            currentOnStickMoved(0f, 0f)
                            break
                        }
                        pointer.consume()
                        updateFromPos(pointer.position)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = NeonCyan.copy(alpha = 0.28f),
                radius = size.minDimension * 0.38f,
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = NeonCyan.copy(alpha = 0.88f),
                radius = size.minDimension * 0.17f,
                center = Offset(center.x + knobX, center.y + knobY)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 7.dp)
        )
    }
}

@Composable
private fun HoldTouchButton(
    label: String,
    icon: ImageVector?,
    accent: Color,
    widthDp: Int = 68,
    heightDp: Int = 48,
    onPressChanged: (Boolean) -> Unit,
    testTag: String
) {
    val currentOnPressChanged by rememberUpdatedState(onPressChanged)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        color = if (pressed) accent.copy(alpha = 0.92f) else ViceNightBg.copy(alpha = 0.80f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, accent),
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentOnPressChanged(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val p = event.changes.firstOrNull { it.id == down.id }
                        if (p == null || !p.pressed) {
                            pressed = false
                            currentOnPressChanged(false)
                            break
                        }
                        p.consume()
                    }
                }
            }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (pressed) ViceNightBg else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) ViceNightBg else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TapControlButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    widthDp: Int = 68,
    heightDp: Int = 48,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = ViceNightBg.copy(alpha = 0.82f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, accent),
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
