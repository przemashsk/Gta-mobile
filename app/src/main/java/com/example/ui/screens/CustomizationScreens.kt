package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CharacterConfig
import com.example.data.model.EyewearStyle
import com.example.data.model.HairStyle
import com.example.data.model.HeadgearStyle
import com.example.data.model.JacketStyle
import com.example.data.model.NeonUnderglow
import com.example.data.model.PaintFinish
import com.example.data.model.RimStyle
import com.example.data.model.SpoilerType
import com.example.data.model.VehicleModel
import com.example.data.model.VehicleTuning
import com.example.engine3d.PreviewGlRenderer
import com.example.ui.VehicleUpgradePart
import com.example.ui.components.TurntablePreviewGlSurface
import com.example.ui.theme.JakartaFamily
import com.example.ui.theme.MintCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.SunsetGold
import com.example.ui.theme.ViceNightBg
import com.example.ui.theme.ViceSurface
import com.example.ui.theme.ViceSurfaceElevated

private val VEHICLE_COLORS = listOf(
    0xFF00D2FFL, 0xFFFF2E93L, 0xFFFFB800L, 0xFF2CE68BL,
    0xFFFF3B5CL, 0xFF7B2CBFL, 0xFFF8FAFCL, 0xFF13182BL,
    0xFF2979FFL, 0xFFFF6B35L
)

private val SKIN_TONES = listOf(
    0xFFF5CBA7L, 0xFFE0AC69L, 0xFFC68642L, 0xFF8D5524L, 0xFF5C3824L
)

private val HAIR_AND_OUTFIT_COLORS = listOf(
    0xFF1F1B24L, 0xFF5A3825L, 0xFFD4A017L, 0xFFE11D48L,
    0xFF00B4D8L, 0xFFFF2E93L, 0xFF2CE68BL, 0xFFF4F6FCL,
    0xFF1E2436L, 0xFFFFB800L
)

@Composable
private fun ResponsiveStudioTabBar(
    tabs: List<String>,
    selectedTab: Int,
    accentColor: Color,
    onSelectTab: (Int) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useScrollable = maxWidth < 340.dp || fontScale > 1.15f
        val compact = maxWidth < 400.dp
        val labelFontSize = if (compact) 12.5.sp else 13.5.sp

        if (useScrollable) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ViceSurfaceElevated,
                contentColor = accentColor,
                edgePadding = 8.dp,
                indicator = { tabPositions ->
                    if (selectedTab in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = accentColor
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        selectedContentColor = accentColor,
                        unselectedContentColor = Color.White.copy(alpha = 0.72f)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontFamily = JakartaFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = labelFontSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ViceSurfaceElevated,
                contentColor = accentColor,
                indicator = { tabPositions ->
                    if (selectedTab in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = accentColor
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        selectedContentColor = accentColor,
                        unselectedContentColor = Color.White.copy(alpha = 0.72f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontFamily = JakartaFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = labelFontSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPreviewTopBar(
    title: String,
    subtitle: String,
    accentColor: Color,
    cash: Int,
    isNight: Boolean,
    backTestTag: String,
    onBack: () -> Unit,
    onToggleNight: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(ViceNightBg.copy(alpha = 0.72f), CircleShape)
                    .testTag(backTestTag)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleNight,
                modifier = Modifier
                    .size(48.dp)
                    .background(ViceNightBg.copy(alpha = 0.72f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isNight) Icons.Default.NightsStay else Icons.Default.WbSunny,
                    contentDescription = "Oświetlenie",
                    tint = SunsetGold
                )
            }
            Surface(
                color = ViceNightBg.copy(alpha = 0.8f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MintCash)
            ) {
                Text(
                    text = "$$cash",
                    style = MaterialTheme.typography.titleMedium,
                    color = MintCash,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageStudioScreen(
    cash: Int,
    activeVehicleId: String,
    vehicles: List<VehicleTuning>,
    characterConfig: CharacterConfig,
    onSelectOrBuyVehicle: (VehicleModel) -> Boolean,
    onSaveTuning: (VehicleTuning) -> Unit,
    onUpgradePart: (VehicleTuning, VehicleUpgradePart) -> Boolean,
    onBack: () -> Unit,
    onDriveOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var isNight by remember { mutableStateOf(true) }
    val currentTuning = vehicles.firstOrNull { it.model.id == activeVehicleId }
        ?: vehicles.firstOrNull()
        ?: VehicleTuning()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ViceNightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isSideBySide = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)

        val previewPane: @Composable (Modifier) -> Unit = { mod ->
            Box(modifier = mod) {
                TurntablePreviewGlSurface(
                    mode = PreviewGlRenderer.Mode.VEHICLE,
                    vehicleTuning = currentTuning,
                    characterConfig = characterConfig,
                    isNight = isNight,
                    modifier = Modifier.fillMaxSize()
                )
                StudioPreviewTopBar(
                    title = "WARSZTAT 3D",
                    subtitle = "Przeciągnij, aby obrócić pojazd",
                    accentColor = NeonCyan,
                    cash = cash,
                    isNight = isNight,
                    backTestTag = "garage_back_button",
                    onBack = onBack,
                    onToggleNight = { isNight = !isNight }
                )
            }
        }

        val controlsPane: @Composable (Modifier) -> Unit = { mod ->
            Surface(color = ViceSurface, modifier = mod) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ResponsiveStudioTabBar(
                        tabs = listOf("Modele", "Lakier", "Tuning", "Osiągi"),
                        selectedTab = selectedTab,
                        accentColor = NeonCyan,
                        onSelectTab = { selectedTab = it }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                vehicles.forEach { v ->
                                    val selected = v.model.id == currentTuning.model.id
                                    Surface(
                                        color = if (selected) ViceSurfaceElevated else ViceNightBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.5.dp,
                                            if (selected) NeonCyan else Color.White.copy(alpha = 0.14f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectOrBuyVehicle(v.model) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = v.model.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = v.model.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            if (v.unlocked) {
                                                Text(
                                                    text = if (selected) "AKTYWNE" else "WYBIERZ",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) MintCash else Color.White,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            } else {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Lock, contentDescription = null, tint = SunsetGold, modifier = Modifier.size(16.dp))
                                                    Text("$${v.model.price}", style = MaterialTheme.typography.labelLarge, color = SunsetGold, maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                Text("Kolor główny nadwozia", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(VEHICLE_COLORS, currentTuning.primaryColorArgb) {
                                    onSaveTuning(currentTuning.copy(primaryColorArgb = it))
                                }
                                Text("Kolor pasów i akcentów", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(VEHICLE_COLORS, currentTuning.secondaryColorArgb) {
                                    onSaveTuning(currentTuning.copy(secondaryColorArgb = it))
                                }
                                Text("Kolor felg", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(VEHICLE_COLORS, currentTuning.rimColorArgb) {
                                    onSaveTuning(currentTuning.copy(rimColorArgb = it))
                                }
                                Text("Wykończenie lakieru", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PaintFinish.entries.forEach { fin ->
                                        FilterChip(
                                            selected = currentTuning.finish == fin,
                                            onClick = { onSaveTuning(currentTuning.copy(finish = fin)) },
                                            label = { Text(fin.displayName) }
                                        )
                                    }
                                }
                            }
                            2 -> {
                                Text("Spojler aerodynamiczny", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SpoilerType.entries.forEach { sp ->
                                        FilterChip(
                                            selected = currentTuning.spoiler == sp,
                                            onClick = { onSaveTuning(currentTuning.copy(spoiler = sp)) },
                                            label = { Text(sp.displayName) }
                                        )
                                    }
                                }
                                Text("Styl felg", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RimStyle.entries.forEach { rim ->
                                        FilterChip(
                                            selected = currentTuning.rimStyle == rim,
                                            onClick = { onSaveTuning(currentTuning.copy(rimStyle = rim)) },
                                            label = { Text(rim.displayName) }
                                        )
                                    }
                                }
                                Text("Neon podwozia (Underglow)", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonUnderglow.entries.forEach { glow ->
                                        FilterChip(
                                            selected = currentTuning.underglow == glow,
                                            onClick = { onSaveTuning(currentTuning.copy(underglow = glow)) },
                                            label = { Text(glow.displayName) }
                                        )
                                    }
                                }
                            }
                            3 -> {
                                UpgradeRow("Silnik (V-Max)", currentTuning.engineLevel, cash) {
                                    onUpgradePart(currentTuning, VehicleUpgradePart.ENGINE)
                                }
                                UpgradeRow("Turbo / Nitro", currentTuning.turboLevel, cash) {
                                    onUpgradePart(currentTuning, VehicleUpgradePart.TURBO)
                                }
                                UpgradeRow("Opony i zawieszenie", currentTuning.handlingLevel, cash) {
                                    onUpgradePart(currentTuning, VehicleUpgradePart.HANDLING)
                                }
                                UpgradeRow("Pancerz nadwozia", currentTuning.armorLevel, cash) {
                                    onUpgradePart(currentTuning, VehicleUpgradePart.ARMOR)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onDriveOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .height(50.dp)
                            .testTag("garage_drive_out_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ViceNightBg)
                    ) {
                        Text(
                            text = "WYJEDŹ NA ULICE MIASTA",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isSideBySide) {
            Row(modifier = Modifier.fillMaxSize()) {
                previewPane(Modifier.weight(1.05f).fillMaxHeight())
                controlsPane(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                previewPane(Modifier.weight(0.88f).fillMaxWidth())
                controlsPane(Modifier.weight(1.12f).fillMaxWidth())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WardrobeStudioScreen(
    cash: Int,
    characterConfig: CharacterConfig,
    activeVehicleTuning: VehicleTuning,
    onSaveCharacter: (CharacterConfig) -> Unit,
    onUpgradeStat: (Boolean) -> Boolean,
    onBack: () -> Unit,
    onEnterCity: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var isNight by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ViceNightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isSideBySide = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)

        val previewPane: @Composable (Modifier) -> Unit = { mod ->
            Box(modifier = mod) {
                TurntablePreviewGlSurface(
                    mode = PreviewGlRenderer.Mode.CHARACTER,
                    vehicleTuning = activeVehicleTuning,
                    characterConfig = characterConfig,
                    isNight = isNight,
                    modifier = Modifier.fillMaxSize()
                )
                StudioPreviewTopBar(
                    title = "GARDEROBA 3D",
                    subtitle = "Przeciągnij, aby obejrzeć postać",
                    accentColor = NeonMagenta,
                    cash = cash,
                    isNight = isNight,
                    backTestTag = "wardrobe_back_button",
                    onBack = onBack,
                    onToggleNight = { isNight = !isNight }
                )
            }
        }

        val controlsPane: @Composable (Modifier) -> Unit = { mod ->
            Surface(color = ViceSurface, modifier = mod) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ResponsiveStudioTabBar(
                        tabs = listOf("Wygląd", "Ubranie", "Akcesoria", "Atrybuty"),
                        selectedTab = selectedTab,
                        accentColor = NeonMagenta,
                        onSelectTab = { selectedTab = it }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                Text("Karnacja", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(SKIN_TONES, characterConfig.skinToneArgb) {
                                    onSaveCharacter(characterConfig.copy(skinToneArgb = it))
                                }
                                Text("Fryzura", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HairStyle.entries.forEach { hs ->
                                        FilterChip(
                                            selected = characterConfig.hairStyle == hs,
                                            onClick = { onSaveCharacter(characterConfig.copy(hairStyle = hs)) },
                                            label = { Text(hs.displayName) }
                                        )
                                    }
                                }
                                Text("Kolor włosów", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(HAIR_AND_OUTFIT_COLORS, characterConfig.hairColorArgb) {
                                    onSaveCharacter(characterConfig.copy(hairColorArgb = it))
                                }
                            }
                            1 -> {
                                Text("Styl kurtki / stroju", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    JacketStyle.entries.forEach { js ->
                                        FilterChip(
                                            selected = characterConfig.jacketStyle == js,
                                            onClick = { onSaveCharacter(characterConfig.copy(jacketStyle = js)) },
                                            label = { Text(js.displayName) }
                                        )
                                    }
                                }
                                Text("Kolor główny kurtki", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(HAIR_AND_OUTFIT_COLORS, characterConfig.jacketPrimaryArgb) {
                                    onSaveCharacter(characterConfig.copy(jacketPrimaryArgb = it))
                                }
                                Text("Kolor detali", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(HAIR_AND_OUTFIT_COLORS, characterConfig.jacketAccentArgb) {
                                    onSaveCharacter(characterConfig.copy(jacketAccentArgb = it))
                                }
                                Text("Spodnie", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(HAIR_AND_OUTFIT_COLORS, characterConfig.pantsColorArgb) {
                                    onSaveCharacter(characterConfig.copy(pantsColorArgb = it))
                                }
                                Text("Buty", style = MaterialTheme.typography.titleMedium)
                                ColorSwatchRow(HAIR_AND_OUTFIT_COLORS, characterConfig.shoesColorArgb) {
                                    onSaveCharacter(characterConfig.copy(shoesColorArgb = it))
                                }
                            }
                            2 -> {
                                Text("Okulary / Wizjer", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EyewearStyle.entries.forEach { ew ->
                                        FilterChip(
                                            selected = characterConfig.eyewear == ew,
                                            onClick = { onSaveCharacter(characterConfig.copy(eyewear = ew)) },
                                            label = { Text(ew.displayName) }
                                        )
                                    }
                                }
                                Text("Nakrycie głowy", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HeadgearStyle.entries.forEach { hg ->
                                        FilterChip(
                                            selected = characterConfig.headgear == hg,
                                            onClick = { onSaveCharacter(characterConfig.copy(headgear = hg)) },
                                            label = { Text(hg.displayName) }
                                        )
                                    }
                                }
                            }
                            3 -> {
                                UpgradeRow("Kondycja (Prędkość biegu)", characterConfig.staminaLevel, cash, costPerLevel = 750) {
                                    onUpgradeStat(true)
                                }
                                UpgradeRow("Kamizelka kuloodporna", characterConfig.armorLevel, cash, costPerLevel = 750) {
                                    onUpgradeStat(false)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onEnterCity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .height(50.dp)
                            .testTag("wardrobe_play_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White)
                    ) {
                        Text(
                            text = "WEJDŹ DO MIASTA",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isSideBySide) {
            Row(modifier = Modifier.fillMaxSize()) {
                previewPane(Modifier.weight(1.05f).fillMaxHeight())
                controlsPane(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                previewPane(Modifier.weight(0.88f).fillMaxWidth())
                controlsPane(Modifier.weight(1.12f).fillMaxWidth())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    colors: List<Long>,
    selectedColor: Long,
    onSelect: (Long) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { argb ->
            val isSel = argb == selectedColor
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (isSel) 3.dp else 1.dp,
                        color = if (isSel) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center
            ) {
                if (isSel) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Wybrano",
                        tint = if (argb == 0xFFF8FAFCL || argb == 0xFFF4F6FCL) ViceNightBg else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    title: String,
    level: Int,
    cash: Int,
    costPerLevel: Int = 900,
    onUpgrade: () -> Unit
) {
    val cost = level * costPerLevel
    val maxed = level >= 5
    Surface(
        color = ViceNightBg,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$title (Poz. $level/5)", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { level / 5f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = NeonCyan,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onUpgrade,
                enabled = !maxed && cash >= cost,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunsetGold,
                    contentColor = ViceNightBg
                )
            ) {
                Text(if (maxed) "MAX" else "$$cost", fontWeight = FontWeight.Bold)
            }
        }
    }
}
