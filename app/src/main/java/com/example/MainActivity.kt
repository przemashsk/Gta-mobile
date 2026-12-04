package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.VehicleTuning
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.components.GameHudOverlay
import com.example.ui.components.OpenWorldGlSurface
import com.example.ui.screens.GarageStudioScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsBoardScreen
import com.example.ui.screens.WardrobeStudioScreen
import com.example.ui.theme.MetroViceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MetroViceTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.currentScreen.collectAsStateWithLifecycle()
                val profile by vm.profileState.collectAsStateWithLifecycle()
                val vehicles by vm.vehiclesState.collectAsStateWithLifecycle()
                val missionProgress by vm.missionProgressState.collectAsStateWithLifecycle()
                val hud by vm.hudState.collectAsStateWithLifecycle()
                val isPaused by vm.isPaused.collectAsStateWithLifecycle()

                val activeVehicle = vehicles.firstOrNull { it.model.id == profile.activeVehicleId }
                    ?: vehicles.firstOrNull()
                    ?: VehicleTuning()

                when (screen) {
                    AppScreen.MENU -> {
                        MainMenuScreen(
                            profile = profile,
                            onPlayCity = { vm.navigateTo(AppScreen.PLAY_WORLD) },
                            onOpenGarage = { vm.navigateTo(AppScreen.GARAGE_3D) },
                            onOpenWardrobe = { vm.navigateTo(AppScreen.WARDROBE_3D) },
                            onOpenMissions = { vm.navigateTo(AppScreen.MISSIONS) }
                        )
                    }

                    AppScreen.PLAY_WORLD -> {
                        BackHandler {
                            vm.togglePause(!isPaused)
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            OpenWorldGlSurface(
                                worldData = vm.worldData,
                                simulation = vm.simulation,
                                onHudTick = vm::updateHudFromRenderer,
                                modifier = Modifier.fillMaxSize()
                            )
                            GameHudOverlay(
                                hud = hud,
                                cash = profile.cash,
                                cameraMode = profile.cameraMode,
                                dayCycleAuto = profile.dayCycleAuto,
                                isPaused = isPaused,
                                onControlsChanged = vm::updateControls,
                                onOrbitCamera = vm::orbitCamera,
                                onToggleVehicle = vm::toggleVehicle,
                                onSummonCar = vm::summonCar,
                                onCycleCamera = vm::cycleCameraMode,
                                onStartNearbyMission = vm::startMission,
                                onCancelMission = vm::cancelMission,
                                onSetDayTime = vm::setDayTime,
                                onPauseChanged = vm::togglePause,
                                onOpenGarage = { vm.navigateTo(AppScreen.GARAGE_3D) },
                                onOpenWardrobe = { vm.navigateTo(AppScreen.WARDROBE_3D) },
                                onOpenMissions = { vm.navigateTo(AppScreen.MISSIONS) },
                                onExitToMenu = { vm.navigateTo(AppScreen.MENU) }
                            )
                        }
                    }

                    AppScreen.GARAGE_3D -> {
                        GarageStudioScreen(
                            cash = profile.cash,
                            activeVehicleId = profile.activeVehicleId,
                            vehicles = vehicles,
                            characterConfig = profile.character,
                            onSelectOrBuyVehicle = vm::selectOrBuyVehicle,
                            onSaveTuning = vm::saveVehicleTuning,
                            onUpgradePart = vm::upgradeVehiclePart,
                            onBack = { vm.navigateTo(AppScreen.MENU) },
                            onDriveOut = { vm.navigateTo(AppScreen.PLAY_WORLD) }
                        )
                    }

                    AppScreen.WARDROBE_3D -> {
                        WardrobeStudioScreen(
                            cash = profile.cash,
                            characterConfig = profile.character,
                            activeVehicleTuning = activeVehicle,
                            onSaveCharacter = vm::saveCharacter,
                            onUpgradeStat = vm::upgradeCharacterStat,
                            onBack = { vm.navigateTo(AppScreen.MENU) },
                            onEnterCity = { vm.navigateTo(AppScreen.PLAY_WORLD) }
                        )
                    }

                    AppScreen.MISSIONS -> {
                        MissionsBoardScreen(
                            cash = profile.cash,
                            progressMap = missionProgress,
                            onStartMission = vm::startMission,
                            onBack = { vm.navigateTo(AppScreen.MENU) }
                        )
                    }
                }
            }
        }
    }
}
