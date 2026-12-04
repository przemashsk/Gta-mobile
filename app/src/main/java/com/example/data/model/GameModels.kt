package com.example.data.model

enum class HairStyle(val displayName: String) {
    FADE("Fade"),
    POMPADOUR("Pompadour"),
    MOHAWK("Irokez"),
    BUZZ("Krótko"),
    LONG("Długie")
}

enum class JacketStyle(val displayName: String) {
    BOMBER("Bomberka"),
    MOTO("Skóra Moto"),
    HOODIE("Bluza"),
    TACTICAL("Kamizelka"),
    SUIT("Garnitur Vice")
}

enum class EyewearStyle(val displayName: String) {
    NONE("Brak"),
    AVIATOR("Aviatory"),
    CYBER_VISOR("Wizjer Cyber")
}

enum class HeadgearStyle(val displayName: String) {
    NONE("Brak"),
    CAP("Czapka z daszkiem"),
    BEANIE("Czapka Beanie")
}

enum class VehicleModel(
    val id: String,
    val displayName: String,
    val category: String,
    val price: Int,
    val baseSpeed: Float,
    val baseAccel: Float,
    val baseHandling: Float,
    val baseArmor: Float,
    val width: Float,
    val length: Float,
    val height: Float
) {
    PHANTOM_COUPE("phantom", "Phantom Coupe", "Street Tuner", 0, 34f, 18f, 1.05f, 100f, 2.0f, 4.3f, 1.32f),
    VORTEX_MUSCLE("vortex", "Vortex Muscle", "Classic Muscle", 3500, 38f, 21f, 0.96f, 125f, 2.15f, 4.7f, 1.38f),
    TITAN_SUV("titan", "Titan Enforcer", "Armored SUV", 6000, 32f, 16f, 0.90f, 185f, 2.35f, 4.9f, 1.85f),
    APEX_GT("apex", "Apex GT-X", "Supercar", 11000, 46f, 25f, 1.18f, 110f, 2.1f, 4.5f, 1.22f)
}

enum class PaintFinish(val displayName: String, val specularBoost: Float) {
    METALLIC("Metalik", 0.85f),
    MATTE("Matowy Stealth", 0.2f),
    PEARL("Perła Neon", 1.15f)
}

enum class SpoilerType(val displayName: String, val cost: Int) {
    NONE("Fabryczny", 0),
    LIP("Street Lip", 450),
    GT_WING("GT Wing Carbon", 1100)
}

enum class RimStyle(val displayName: String) {
    FIVE_SPOKE("5-Spoke Sport"),
    DEEP_DISH("Deep Dish"),
    TURBO_FAN("Turbo Aero")
}

enum class NeonUnderglow(val displayName: String, val colorArgb: Long, val cost: Int) {
    NONE("Wyłączony", 0x00000000L, 0),
    CYAN("Neon Cyan", 0xFF00F0FFL, 600),
    MAGENTA("Vice Magenta", 0xFFFF2E93L, 600),
    GOLD("Sunset Gold", 0xFFFFB800L, 750),
    LIME("Toxic Lime", 0xFF39FF14L, 750),
    CRIMSON("Crimson Red", 0xFFFF2442L, 800)
}

enum class CameraMode(val displayName: String) {
    CHASE("Kamera 3D"),
    CLOSE("Bliska"),
    TOP_DOWN("Klasyczna GTA")
}

data class CharacterConfig(
    val name: String = "Alex Vance",
    val skinToneArgb: Long = 0xFFE0AC69L,
    val hairStyle: HairStyle = HairStyle.POMPADOUR,
    val hairColorArgb: Long = 0xFF1F1B24L,
    val jacketStyle: JacketStyle = JacketStyle.BOMBER,
    val jacketPrimaryArgb: Long = 0xFF00B4D8L,
    val jacketAccentArgb: Long = 0xFFFF2E93L,
    val pantsColorArgb: Long = 0xFF1E2436L,
    val shoesColorArgb: Long = 0xFFF4F6FCL,
    val eyewear: EyewearStyle = EyewearStyle.AVIATOR,
    val headgear: HeadgearStyle = HeadgearStyle.NONE,
    val staminaLevel: Int = 1,
    val armorLevel: Int = 1
)

data class VehicleTuning(
    val model: VehicleModel = VehicleModel.PHANTOM_COUPE,
    val unlocked: Boolean = true,
    val primaryColorArgb: Long = 0xFF00D2FFL,
    val secondaryColorArgb: Long = 0xFF13182BL,
    val rimColorArgb: Long = 0xFFE2E8F0L,
    val finish: PaintFinish = PaintFinish.METALLIC,
    val spoiler: SpoilerType = SpoilerType.LIP,
    val rimStyle: RimStyle = RimStyle.FIVE_SPOKE,
    val underglow: NeonUnderglow = NeonUnderglow.CYAN,
    val engineLevel: Int = 1,
    val turboLevel: Int = 1,
    val handlingLevel: Int = 1,
    val armorLevel: Int = 1
) {
    fun effectiveTopSpeed(): Float = model.baseSpeed + (engineLevel - 1) * 3.5f
    fun effectiveAccel(): Float = model.baseAccel + (engineLevel - 1) * 2.2f
    fun effectiveHandling(): Float = model.baseHandling + (handlingLevel - 1) * 0.08f
    fun effectiveMaxArmor(): Float = model.baseArmor + (armorLevel - 1) * 25f
    fun effectiveNitroBoost(): Float = 1.28f + (turboLevel - 1) * 0.08f
}

enum class MissionType {
    COURIER_CHECKPOINTS,
    HOT_PACKAGE_CHASE,
    VEHICLE_HEIST,
    POLICE_SURVIVAL,
    STREET_RACE,
    CONVOY_INTERCEPT
}

data class MissionDefinition(
    val id: String,
    val title: String,
    val district: String,
    val description: String,
    val type: MissionType,
    val rewardCash: Int,
    val rewardRespect: Int,
    val startX: Float,
    val startZ: Float,
    val targetPoints: List<Pair<Float, Float>>,
    val timeLimitSec: Float,
    val initialWantedStars: Int
)
