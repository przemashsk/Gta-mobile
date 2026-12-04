package com.example.data.repository

import com.example.data.local.MissionProgressDao
import com.example.data.local.MissionProgressEntity
import com.example.data.local.PlayerProfileDao
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.VehicleConfigDao
import com.example.data.local.VehicleConfigEntity
import com.example.data.model.CameraMode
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class OfflineGameData(
    val cash: Int = 4500,
    val respect: Int = 0,
    val activeVehicleId: String = VehicleModel.PHANTOM_COUPE.id,
    val dayTimeHour: Float = 17.5f,
    val dayCycleAuto: Boolean = true,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val character: CharacterConfig = CharacterConfig()
)

class GameRepository(
    private val profileDao: PlayerProfileDao,
    private val vehicleDao: VehicleConfigDao,
    private val missionDao: MissionProgressDao
) {
    val profileFlow: Flow<OfflineGameData> = profileDao.observeProfile().map { entity ->
        (entity ?: PlayerProfileEntity()).toDomain()
    }

    val vehiclesFlow: Flow<List<VehicleTuning>> = vehicleDao.observeAllVehicles().map { list ->
        if (list.isEmpty()) defaultVehicles() else list.map { it.toDomain() }
    }

    val missionProgressFlow: Flow<Map<String, MissionProgressEntity>> =
        missionDao.observeMissionProgress().map { list -> list.associateBy { it.missionId } }

    suspend fun ensureInitialized() {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsertProfile(PlayerProfileEntity())
        }
        if (vehicleDao.getAllVehiclesOnce().isEmpty()) {
            vehicleDao.insertDefaults(defaultVehicleEntities())
        }
    }

    suspend fun updateCharacter(config: CharacterConfig) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                charName = config.name,
                skinToneArgb = config.skinToneArgb,
                hairStyle = config.hairStyle.name,
                hairColorArgb = config.hairColorArgb,
                jacketStyle = config.jacketStyle.name,
                jacketPrimaryArgb = config.jacketPrimaryArgb,
                jacketAccentArgb = config.jacketAccentArgb,
                pantsColorArgb = config.pantsColorArgb,
                shoesColorArgb = config.shoesColorArgb,
                eyewear = config.eyewear.name,
                headgear = config.headgear.name,
                staminaLevel = config.staminaLevel,
                armorLevel = config.armorLevel
            )
        )
    }

    suspend fun updateVehicleTuning(tuning: VehicleTuning) {
        vehicleDao.upsertVehicle(tuning.toEntity())
    }

    suspend fun setActiveVehicle(modelId: String) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        profileDao.upsertProfile(current.copy(activeVehicleId = modelId))
    }

    suspend fun addCashAndRespect(cashDelta: Int, respectDelta: Int = 0) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        val newCash = (current.cash + cashDelta).coerceAtLeast(0)
        val newRespect = (current.respect + respectDelta).coerceAtLeast(0)
        profileDao.upsertProfile(current.copy(cash = newCash, respect = newRespect))
    }

    suspend fun saveDayTime(hour: Float, autoCycle: Boolean) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        profileDao.upsertProfile(current.copy(dayTimeHour = hour, dayCycleAuto = autoCycle))
    }

    suspend fun saveCameraMode(mode: CameraMode) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        profileDao.upsertProfile(current.copy(cameraMode = mode.name))
    }

    suspend fun recordMissionCompletion(missionId: String, clearTimeSec: Float) {
        val prev = missionDao.getProgressOnce(missionId)
        val best = if (prev == null || prev.bestTimeSec <= 0f) {
            clearTimeSec
        } else {
            minOf(prev.bestTimeSec, clearTimeSec)
        }
        missionDao.upsertProgress(
            MissionProgressEntity(
                missionId = missionId,
                completedCount = (prev?.completedCount ?: 0) + 1,
                bestTimeSec = best
            )
        )
    }

    private fun PlayerProfileEntity.toDomain(): OfflineGameData {
        return OfflineGameData(
            cash = cash,
            respect = respect,
            activeVehicleId = activeVehicleId,
            dayTimeHour = dayTimeHour,
            dayCycleAuto = dayCycleAuto,
            cameraMode = runCatching { CameraMode.valueOf(cameraMode) }.getOrDefault(CameraMode.CHASE),
            character = CharacterConfig(
                name = charName,
                skinToneArgb = skinToneArgb,
                hairStyle = runCatching { HairStyle.valueOf(hairStyle) }.getOrDefault(HairStyle.POMPADOUR),
                hairColorArgb = hairColorArgb,
                jacketStyle = runCatching { JacketStyle.valueOf(jacketStyle) }.getOrDefault(JacketStyle.BOMBER),
                jacketPrimaryArgb = jacketPrimaryArgb,
                jacketAccentArgb = jacketAccentArgb,
                pantsColorArgb = pantsColorArgb,
                shoesColorArgb = shoesColorArgb,
                eyewear = runCatching { EyewearStyle.valueOf(eyewear) }.getOrDefault(EyewearStyle.AVIATOR),
                headgear = runCatching { HeadgearStyle.valueOf(headgear) }.getOrDefault(HeadgearStyle.NONE),
                staminaLevel = staminaLevel,
                armorLevel = armorLevel
            )
        )
    }

    private fun VehicleConfigEntity.toDomain(): VehicleTuning {
        val model = VehicleModel.entries.firstOrNull { it.id == modelId } ?: VehicleModel.PHANTOM_COUPE
        return VehicleTuning(
            model = model,
            unlocked = unlocked,
            primaryColorArgb = primaryColorArgb,
            secondaryColorArgb = secondaryColorArgb,
            rimColorArgb = rimColorArgb,
            finish = runCatching { PaintFinish.valueOf(finish) }.getOrDefault(PaintFinish.METALLIC),
            spoiler = runCatching { SpoilerType.valueOf(spoiler) }.getOrDefault(SpoilerType.LIP),
            rimStyle = runCatching { RimStyle.valueOf(rimStyle) }.getOrDefault(RimStyle.FIVE_SPOKE),
            underglow = runCatching { NeonUnderglow.valueOf(underglow) }.getOrDefault(NeonUnderglow.CYAN),
            engineLevel = engineLevel,
            turboLevel = turboLevel,
            handlingLevel = handlingLevel,
            armorLevel = armorLevel
        )
    }

    private fun VehicleTuning.toEntity(): VehicleConfigEntity {
        return VehicleConfigEntity(
            modelId = model.id,
            unlocked = unlocked,
            primaryColorArgb = primaryColorArgb,
            secondaryColorArgb = secondaryColorArgb,
            rimColorArgb = rimColorArgb,
            finish = finish.name,
            spoiler = spoiler.name,
            rimStyle = rimStyle.name,
            underglow = underglow.name,
            engineLevel = engineLevel,
            turboLevel = turboLevel,
            handlingLevel = handlingLevel,
            armorLevel = armorLevel
        )
    }

    private fun defaultVehicles(): List<VehicleTuning> = listOf(
        VehicleTuning(
            model = VehicleModel.PHANTOM_COUPE,
            unlocked = true,
            primaryColorArgb = 0xFF00D2FFL,
            secondaryColorArgb = 0xFF13182BL,
            underglow = NeonUnderglow.CYAN
        ),
        VehicleTuning(
            model = VehicleModel.VORTEX_MUSCLE,
            unlocked = false,
            primaryColorArgb = 0xFFFF2E93L,
            secondaryColorArgb = 0xFFF8FAFCL,
            spoiler = SpoilerType.NONE,
            underglow = NeonUnderglow.MAGENTA
        ),
        VehicleTuning(
            model = VehicleModel.TITAN_SUV,
            unlocked = false,
            primaryColorArgb = 0xFF2B3142L,
            secondaryColorArgb = 0xFFFFB800L,
            spoiler = SpoilerType.NONE,
            underglow = NeonUnderglow.GOLD
        ),
        VehicleTuning(
            model = VehicleModel.APEX_GT,
            unlocked = false,
            primaryColorArgb = 0xFFFFB800L,
            secondaryColorArgb = 0xFF0F172AL,
            spoiler = SpoilerType.GT_WING,
            underglow = NeonUnderglow.CYAN
        )
    )

    private fun defaultVehicleEntities(): List<VehicleConfigEntity> =
        defaultVehicles().map { it.toEntity() }
}
