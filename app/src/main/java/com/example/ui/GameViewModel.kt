package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MetroViceDatabase
import com.example.data.local.MissionProgressEntity
import com.example.data.model.CameraMode
import com.example.data.model.CharacterConfig
import com.example.data.model.MissionDefinition
import com.example.data.model.VehicleModel
import com.example.data.model.VehicleTuning
import com.example.data.repository.GameRepository
import com.example.data.repository.OfflineGameData
import com.example.engine3d.CityWorldBuilder
import com.example.engine3d.CityWorldData
import com.example.engine3d.GameWorldSimulation
import com.example.engine3d.HudSnapshot
import com.example.engine3d.InputControls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    MENU,
    PLAY_WORLD,
    GARAGE_3D,
    WARDROBE_3D,
    MISSIONS
}

enum class VehicleUpgradePart { ENGINE, TURBO, HANDLING, ARMOR }

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MetroViceDatabase.getInstance(application)
    private val repository = GameRepository(
        db.playerProfileDao(),
        db.vehicleConfigDao(),
        db.missionProgressDao()
    )

    val profileState: StateFlow<OfflineGameData> = repository.profileFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        OfflineGameData()
    )

    val vehiclesState: StateFlow<List<VehicleTuning>> = repository.vehiclesFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val missionProgressState: StateFlow<Map<String, MissionProgressEntity>> =
        repository.missionProgressFlow.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyMap()
        )

    private val _currentScreen = MutableStateFlow(AppScreen.MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    val worldData: CityWorldData = CityWorldBuilder.build()

    val simulation: GameWorldSimulation = GameWorldSimulation(worldData.colliders) { event ->
        when (event) {
            is GameWorldSimulation.SimEvent.MissionCompleted -> {
                viewModelScope.launch {
                    repository.addCashAndRespect(event.mission.rewardCash, event.mission.rewardRespect)
                    repository.recordMissionCompletion(event.mission.id, event.clearTimeSec)
                }
            }
            is GameWorldSimulation.SimEvent.MissionFailed -> Unit
            is GameWorldSimulation.SimEvent.CashEarned -> {
                viewModelScope.launch {
                    repository.addCashAndRespect(event.amount, 25)
                }
            }
            is GameWorldSimulation.SimEvent.PlayerBustedOrWasted -> {
                viewModelScope.launch {
                    repository.addCashAndRespect(-event.fine, 0)
                }
            }
            is GameWorldSimulation.SimEvent.DayHourSynced -> {
                viewModelScope.launch {
                    repository.saveDayTime(event.hour, simulation.dayCycleAuto)
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            combine(profileState, vehiclesState) { profile, vehicles ->
                val activeTuning = vehicles.firstOrNull { it.model.id == profile.activeVehicleId }
                    ?: vehicles.firstOrNull()
                    ?: VehicleTuning()
                Triple(profile, activeTuning, vehicles)
            }.collect { (profile, activeTuning, _) ->
                simulation.updatePlayerEquipment(profile.character, activeTuning)
                simulation.cameraMode = profile.cameraMode
                simulation.dayTimeHour = profile.dayTimeHour
                simulation.dayCycleAuto = profile.dayCycleAuto
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _isPaused.value = (screen != AppScreen.PLAY_WORLD)
        simulation.isPaused = (screen != AppScreen.PLAY_WORLD)
        _currentScreen.value = screen
    }

    fun togglePause(paused: Boolean) {
        _isPaused.value = paused
        simulation.isPaused = paused
    }

    fun updateHudFromRenderer(snapshot: HudSnapshot) {
        _hudState.value = snapshot
    }

    fun updateControls(controls: InputControls) {
        simulation.controls = controls
    }

    fun orbitCamera(deltaDeg: Float) {
        simulation.orbitCamera(deltaDeg)
    }

    fun toggleVehicle() = simulation.toggleEnterExitVehicle()
    fun summonCar() = simulation.summonPersonalCar()
    fun triggerHorn() = simulation.triggerHornOrSiren()

    fun startMission(mission: MissionDefinition) {
        simulation.startMission(mission)
        navigateTo(AppScreen.PLAY_WORLD)
    }

    fun cancelMission() {
        simulation.cancelMission()
    }

    fun cycleCameraMode() {
        val modes = CameraMode.entries
        val next = modes[(profileState.value.cameraMode.ordinal + 1) % modes.size]
        simulation.cameraMode = next
        viewModelScope.launch {
            repository.saveCameraMode(next)
        }
    }

    fun setDayTime(hour: Float, autoCycle: Boolean) {
        simulation.dayTimeHour = hour
        simulation.dayCycleAuto = autoCycle
        viewModelScope.launch {
            repository.saveDayTime(hour, autoCycle)
        }
    }

    fun saveCharacter(config: CharacterConfig) {
        viewModelScope.launch {
            repository.updateCharacter(config)
        }
    }

    fun upgradeCharacterStat(isStamina: Boolean): Boolean {
        val profile = profileState.value
        val curLvl = if (isStamina) profile.character.staminaLevel else profile.character.armorLevel
        if (curLvl >= 5) return false
        val cost = curLvl * 750
        if (profile.cash < cost) return false
        viewModelScope.launch {
            repository.addCashAndRespect(-cost, 30)
            val updated = if (isStamina) {
                profile.character.copy(staminaLevel = curLvl + 1)
            } else {
                profile.character.copy(armorLevel = curLvl + 1)
            }
            repository.updateCharacter(updated)
        }
        return true
    }

    fun selectOrBuyVehicle(model: VehicleModel): Boolean {
        val vehicles = vehiclesState.value
        val existing = vehicles.firstOrNull { it.model == model } ?: return false
        if (existing.unlocked) {
            viewModelScope.launch {
                repository.setActiveVehicle(model.id)
            }
            return true
        }
        val cash = profileState.value.cash
        if (cash < model.price) return false
        viewModelScope.launch {
            repository.addCashAndRespect(-model.price, 150)
            repository.updateVehicleTuning(existing.copy(unlocked = true))
            repository.setActiveVehicle(model.id)
        }
        return true
    }

    fun saveVehicleTuning(tuning: VehicleTuning) {
        viewModelScope.launch {
            repository.updateVehicleTuning(tuning)
        }
    }

    fun purchaseCosmeticAndSave(tuning: VehicleTuning, cost: Int): Boolean {
        if (cost > 0 && profileState.value.cash < cost) return false
        viewModelScope.launch {
            if (cost > 0) repository.addCashAndRespect(-cost, 15)
            repository.updateVehicleTuning(tuning)
        }
        return true
    }

    fun upgradeVehiclePart(tuning: VehicleTuning, part: VehicleUpgradePart): Boolean {
        val currentLevel = when (part) {
            VehicleUpgradePart.ENGINE -> tuning.engineLevel
            VehicleUpgradePart.TURBO -> tuning.turboLevel
            VehicleUpgradePart.HANDLING -> tuning.handlingLevel
            VehicleUpgradePart.ARMOR -> tuning.armorLevel
        }
        if (currentLevel >= 5) return false
        val cost = currentLevel * 900
        if (profileState.value.cash < cost) return false
        val updated = when (part) {
            VehicleUpgradePart.ENGINE -> tuning.copy(engineLevel = currentLevel + 1)
            VehicleUpgradePart.TURBO -> tuning.copy(turboLevel = currentLevel + 1)
            VehicleUpgradePart.HANDLING -> tuning.copy(handlingLevel = currentLevel + 1)
            VehicleUpgradePart.ARMOR -> tuning.copy(armorLevel = currentLevel + 1)
        }
        viewModelScope.launch {
            repository.addCashAndRespect(-cost, 40)
            repository.updateVehicleTuning(updated)
        }
        return true
    }
}
