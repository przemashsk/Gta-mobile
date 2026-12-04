package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MissionProgressEntity
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionDefinition
import com.example.data.repository.OfflineGameData
import com.example.ui.theme.MintCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.SunsetGold
import com.example.ui.theme.ViceNightBg
import com.example.ui.theme.ViceSurface
import com.example.ui.theme.ViceSurfaceElevated

@Composable
fun MainMenuScreen(
    profile: OfflineGameData,
    onPlayCity: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenMissions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ViceNightBg)
    ) {
        // Generated Twilight Neon Metropolis Artwork
        Image(
            painter = painterResource(id = R.drawable.img_city_splash),
            contentDescription = "Panorama Metro Vice",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ViceNightBg.copy(alpha = 0.55f),
                            ViceNightBg.copy(alpha = 0.78f),
                            ViceNightBg.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            val isWide = maxWidth > 680.dp

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .align(Alignment.Center)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Offline Badge + Player Balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ViceSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.OfflineBolt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Text("TRYB OFFLINE 3D", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = ViceSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintCash.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "$${profile.cash}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintCash,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            color = ViceSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SunsetGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "REP ${profile.respect}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SunsetGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Title Hero
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "METRO VICE",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Otwarte miasto 3D • Pościgi policyjne • Cykl dnia i nocy • Zaawansowany tuning",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }

                // Actions Cluster
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onPlayCity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("play_city_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ViceNightBg)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("WEJDŹ DO MIASTA 3D", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }

                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MenuTileCard(
                                title = "WARSZTAT 3D",
                                subtitle = "Auta, lakier, neony",
                                icon = Icons.Default.Build,
                                accent = SunsetGold,
                                onClick = onOpenGarage,
                                modifier = Modifier.weight(1f).testTag("menu_garage_button")
                            )
                            MenuTileCard(
                                title = "GARDEROBA 3D",
                                subtitle = "Postać i atrybuty",
                                icon = Icons.Default.Checkroom,
                                accent = NeonMagenta,
                                onClick = onOpenWardrobe,
                                modifier = Modifier.weight(1f).testTag("menu_wardrobe_button")
                            )
                            MenuTileCard(
                                title = "MISJE",
                                subtitle = "6 zleceń w mieście",
                                icon = Icons.Default.Flag,
                                accent = MintCash,
                                onClick = onOpenMissions,
                                modifier = Modifier.weight(1f).testTag("menu_missions_button")
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MenuTileCard(
                                title = "WARSZTAT 3D",
                                subtitle = "Auta i tuning",
                                icon = Icons.Default.Build,
                                accent = SunsetGold,
                                onClick = onOpenGarage,
                                modifier = Modifier.weight(1f).testTag("menu_garage_button")
                            )
                            MenuTileCard(
                                title = "GARDEROBA 3D",
                                subtitle = "Styl postaci",
                                icon = Icons.Default.Checkroom,
                                accent = NeonMagenta,
                                onClick = onOpenWardrobe,
                                modifier = Modifier.weight(1f).testTag("menu_wardrobe_button")
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenMissions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("menu_missions_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = MintCash)
                            Spacer(Modifier.width(8.dp))
                            Text("TABLICA MISJI (6 KONTRAKTÓW)", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = ViceSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.height(86.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent)
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
fun MissionsBoardScreen(
    cash: Int,
    progressMap: Map<String, MissionProgressEntity>,
    onStartMission: (MissionDefinition) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViceNightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ViceSurfaceElevated, CircleShape)
                        .testTag("missions_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("KONTRAKTY I MISJE", style = MaterialTheme.typography.headlineMedium, color = SunsetGold)
                    Text("Zarabiaj gotówkę i odblokuj najlepsze auta", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
            Surface(
                color = ViceSurface,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MintCash)
            ) {
                Text("$$cash", style = MaterialTheme.typography.titleMedium, color = MintCash, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(MissionCatalog.missions, key = { it.id }) { mission ->
                val prog = progressMap[mission.id]
                Surface(
                    color = ViceSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(mission.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(mission.district, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            if ((prog?.completedCount ?: 0) > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MintCash, modifier = Modifier.size(18.dp))
                                    Text("${prog!!.completedCount}x", style = MaterialTheme.typography.labelLarge, color = MintCash)
                                }
                            }
                        }

                        Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("+$${mission.rewardCash}", style = MaterialTheme.typography.labelLarge, color = MintCash)
                                Text("+${mission.rewardRespect} REP", style = MaterialTheme.typography.labelLarge, color = SunsetGold)
                                if (mission.initialWantedStars > 0) {
                                    Text("★".repeat(mission.initialWantedStars), style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
                                }
                            }
                            Button(
                                onClick = { onStartMission(mission) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ViceNightBg),
                                modifier = Modifier.testTag("start_mission_${mission.id}")
                            ) {
                                Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("START", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
