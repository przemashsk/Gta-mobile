package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val cash: Int = 4500,
    val respect: Int = 0,
    val activeVehicleId: String = "phantom",
    val dayTimeHour: Float = 17.5f, // Golden sunset start
    val dayCycleAuto: Boolean = true,
    val cameraMode: String = "CHASE",
    // Character Customization
    val charName: String = "Alex Vance",
    val skinToneArgb: Long = 0xFFE0AC69L,
    val hairStyle: String = "POMPADOUR",
    val hairColorArgb: Long = 0xFF1F1B24L,
    val jacketStyle: String = "BOMBER",
    val jacketPrimaryArgb: Long = 0xFF00B4D8L,
    val jacketAccentArgb: Long = 0xFFFF2E93L,
    val pantsColorArgb: Long = 0xFF1E2436L,
    val shoesColorArgb: Long = 0xFFF4F6FCL,
    val eyewear: String = "AVIATOR",
    val headgear: String = "NONE",
    val staminaLevel: Int = 1,
    val armorLevel: Int = 1
)

@Entity(tableName = "vehicle_configs")
data class VehicleConfigEntity(
    @PrimaryKey val modelId: String,
    val unlocked: Boolean,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val rimColorArgb: Long,
    val finish: String,
    val spoiler: String,
    val rimStyle: String,
    val underglow: String,
    val engineLevel: Int,
    val turboLevel: Int,
    val handlingLevel: Int,
    val armorLevel: Int
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val completedCount: Int = 0,
    val bestTimeSec: Float = 0f
)
