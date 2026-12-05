package com.example.engine3d

import com.example.data.model.CameraMode
import com.example.data.model.CharacterConfig
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionDefinition
import com.example.data.model.MissionType
import com.example.data.model.NeonUnderglow
import com.example.data.model.PaintFinish
import com.example.data.model.RimStyle
import com.example.data.model.SpoilerType
import com.example.data.model.VehicleModel
import com.example.data.model.VehicleTuning
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class InputControls(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val steer: Float = 0f,
    val handbrake: Boolean = false,
    val nitro: Boolean = false,
    val sprint: Boolean = false
)

data class WorldCar(
    val id: Int,
    var x: Float,
    var z: Float,
    var yawDeg: Float,
    var speed: Float = 0f,
    var steerDeg: Float = 0f,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var tuning: VehicleTuning,
    var health: Float = 100f,
    val isPolice: Boolean = false,
    val isPlayerPersonal: Boolean = false,
    var aiTargetX: Float = 0f,
    var aiTargetZ: Float = 0f,
    var sirenPhase: Float = 0f,
    var isBraking: Boolean = false
)

data class WorldPed(
    var x: Float,
    var z: Float,
    var yawDeg: Float,
    var walkPhase: Float,
    val speed: Float,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val isPoliceOfficer: Boolean = false
)

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val type: BlipType
)

enum class BlipType {
    PLAYER_CAR,
    POLICE,
    MISSION_TARGET,
    MISSION_START,
    GARAGE_PAY_SPRAY
}

data class HudSnapshot(
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYawDeg: Float = 0f,
    val camYawDeg: Float = 0f,
    val inVehicle: Boolean = false,
    val vehicleName: String = "",
    val speedKmh: Int = 0,
    val health: Float = 100f,
    val armor: Float = 50f,
    val nitro: Float = 100f,
    val wantedStars: Int = 0,
    val isEvading: Boolean = false,
    val bustProgress: Float = 0f,
    val canEnterVehicle: Boolean = false,
    val nearGarageBay: Boolean = false,
    val nearbyMission: MissionDefinition? = null,
    val activeMission: MissionDefinition? = null,
    val missionStepIndex: Int = 0,
    val missionTimeLeft: Float = 0f,
    val missionObjectiveText: String = "",
    val dayTimeHour: Float = 17.5f,
    val statusBanner: String? = null,
    val statusBannerPositive: Boolean = true,
    val blips: List<MinimapBlip> = emptyList()
)

class GameWorldSimulation(
    private val colliders: List<BuildingCollider>,
    private val onEvent: (SimEvent) -> Unit
) {
    sealed interface SimEvent {
        data class MissionCompleted(val mission: MissionDefinition, val clearTimeSec: Float) : SimEvent
        data class MissionFailed(val mission: MissionDefinition, val reason: String) : SimEvent
        data class CashEarned(val amount: Int, val reason: String) : SimEvent
        data class PlayerBustedOrWasted(val fine: Int, val wasBusted: Boolean) : SimEvent
        data class DayHourSynced(val hour: Float) : SimEvent
    }

    @Volatile
    var controls: InputControls = InputControls()

    @Volatile
    var isPaused: Boolean = false

    @Volatile
    var cameraMode: CameraMode = CameraMode.CHASE

    @Volatile
    var characterConfig: CharacterConfig = CharacterConfig()

    @Volatile
    var playerTuning: VehicleTuning = VehicleTuning()

    var dayTimeHour: Float = 17.5f
    var dayCycleAuto: Boolean = true

    // Player state
    var playerX: Float = 0f
    var playerZ: Float = 10f
    var playerYawDeg: Float = 0f
    var cameraYawDeg: Float = 0f
    private var manualOrbitCooldown: Float = 0f
    var walkPhase: Float = 0f
    var walkSpeedRatio: Float = 0f
    var playerHealth: Float = 100f
    var playerArmor: Float = 50f
    var nitroAmount: Float = 100f
    var activeCarIndex: Int = -1

    // Wanted state
    var wantedStars: Int = 0
    private var evadeTimer: Float = 0f
    private var bustTimer: Float = 0f
    private var isEvading: Boolean = false

    // Mission state
    var activeMission: MissionDefinition? = null
    var missionStepIndex: Int = 0
    var missionTimeLeft: Float = 0f
    private var missionElapsed: Float = 0f

    // Banner notification
    private var bannerText: String? = null
    private var bannerPositive: Boolean = true
    private var bannerTimer: Float = 0f

    // World entities
    val cars = mutableListOf<WorldCar>()
    val peds = mutableListOf<WorldPed>()

    private var simClock: Float = 0f
    private var daySyncTimer: Float = 0f
    private val rng = Random(77)

    init {
        resetWorldEntities()
    }

    fun updatePlayerEquipment(charCfg: CharacterConfig, tuning: VehicleTuning) {
        characterConfig = charCfg
        playerTuning = tuning
        val personal = cars.firstOrNull { it.isPlayerPersonal }
        if (personal != null) {
            personal.tuning = tuning
        }
    }

    fun resetWorldEntities() {
        cars.clear()
        peds.clear()

        // 0: Player's Personal Customized Vehicle parked nearby
        cars.add(
            WorldCar(
                id = 0,
                x = 4f,
                z = 16f,
                yawDeg = 0f,
                tuning = playerTuning,
                health = playerTuning.effectiveMaxArmor(),
                isPlayerPersonal = true
            )
        )

        // Civilian traffic cars along avenues
        val roadCoords = CityWorldBuilder.ROAD_LINES
        val civColors = listOf(0xFFE63946L, 0xFFF4A261L, 0xFF2A9D8FL, 0xFF457B9DL, 0xFFE9C46AL, 0xFFA8DADC)
        val civModels = listOf(VehicleModel.PHANTOM_COUPE, VehicleModel.VORTEX_MUSCLE, VehicleModel.TITAN_SUV)
        for (i in 1..14) {
            val horiz = i % 2 == 0
            val laneLine = roadCoords[i % roadCoords.size]
            val pos = -160f + (i * 27f) % 320f
            val x = if (horiz) pos else laneLine + 3.8f
            val z = if (horiz) laneLine - 3.8f else pos
            val yaw = if (horiz) 90f else 0f
            val c = civColors[i % civColors.size]
            cars.add(
                WorldCar(
                    id = i,
                    x = x,
                    z = z,
                    yawDeg = yaw,
                    speed = 11f,
                    tuning = VehicleTuning(
                        model = civModels[i % civModels.size],
                        primaryColorArgb = c,
                        secondaryColorArgb = 0xFF1A1E2CL,
                        finish = PaintFinish.METALLIC,
                        spoiler = SpoilerType.NONE,
                        rimStyle = RimStyle.FIVE_SPOKE,
                        underglow = NeonUnderglow.NONE
                    ),
                    aiTargetX = x + (if (horiz) 72f else 0f),
                    aiTargetZ = z + (if (horiz) 0f else 72f)
                )
            )
        }

        // Police Interceptor Cruisers
        val copSpawns = listOf(
            72f to -45f,
            -72f to 72f,
            0f to -144f,
            144f to 0f,
            -144f to -72f
        )
        copSpawns.forEachIndexed { idx, (cx, cz) ->
            cars.add(
                WorldCar(
                    id = 100 + idx,
                    x = cx + 4f,
                    z = cz,
                    yawDeg = (idx * 90f) % 360f,
                    speed = 12f,
                    tuning = VehicleTuning(
                        model = VehicleModel.VORTEX_MUSCLE,
                        primaryColorArgb = 0xFF0E172AL,
                        secondaryColorArgb = 0xFFFFFFFFL,
                        finish = PaintFinish.METALLIC,
                        spoiler = SpoilerType.NONE,
                        rimStyle = RimStyle.TURBO_FAN,
                        underglow = NeonUnderglow.NONE
                    ),
                    isPolice = true,
                    aiTargetX = cx,
                    aiTargetZ = cz + 72f,
                    sirenPhase = idx * 1.1f
                )
            )
        }

        // Pedestrians & Precinct Police Officers
        for (i in 0 until 24) {
            val isCop = i < 4
            val bx = if (isCop) 72f + (i - 2) * 8f else ((-2..2).random(rng) * 72f + 12f)
            val bz = if (isCop) -72f + (i % 2) * 10f else ((-2..2).random(rng) * 72f + 12f)
            peds.add(
                WorldPed(
                    x = bx,
                    z = bz,
                    yawDeg = rng.nextFloat() * 360f,
                    walkPhase = rng.nextFloat() * 6f,
                    speed = if (isCop) 2.2f else 1.8f + rng.nextFloat() * 1.1f,
                    shirtR = if (isCop) 0.12f else 0.25f + rng.nextFloat() * 0.7f,
                    shirtG = if (isCop) 0.30f else 0.25f + rng.nextFloat() * 0.7f,
                    shirtB = if (isCop) 0.78f else 0.25f + rng.nextFloat() * 0.7f,
                    isPoliceOfficer = isCop
                )
            )
        }
    }

    fun toggleEnterExitVehicle() {
        if (activeCarIndex >= 0) {
            // Exit vehicle
            val car = cars.getOrNull(activeCarIndex)
            if (car != null) {
                val rad = Math.toRadians(car.yawDeg.toDouble())
                val sideX = -cos(rad).toFloat() * (car.tuning.model.width * 0.85f + 0.8f)
                val sideZ = sin(rad).toFloat() * (car.tuning.model.width * 0.85f + 0.8f)
                playerX = car.x + sideX
                playerZ = car.z + sideZ
                playerYawDeg = car.yawDeg
            }
            activeCarIndex = -1
        } else {
            // Find closest car within 6.5m
            var bestIdx = -1
            var bestDist = 6.5f
            cars.forEachIndexed { idx, car ->
                val d = hypot(car.x - playerX, car.z - playerZ)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = idx
                }
            }
            if (bestIdx >= 0) {
                activeCarIndex = bestIdx
                val car = cars[bestIdx]
                if (car.isPolice) {
                    raiseWanted(2, "Kradzież radiowozu!")
                }
            }
        }
    }

    fun summonPersonalCar() {
        val idx = cars.indexOfFirst { it.isPlayerPersonal }
        if (idx >= 0) {
            val car = cars[idx]
            val rad = Math.toRadians(playerYawDeg.toDouble())
            car.x = (playerX + sin(rad).toFloat() * 5.5f).coerceIn(-215f, 215f)
            car.z = (playerZ + cos(rad).toFloat() * 5.5f).coerceIn(-215f, 215f)
            car.yawDeg = playerYawDeg
            car.speed = 0f
            car.vx = 0f
            car.vz = 0f
            car.health = car.tuning.effectiveMaxArmor()
            showBanner("Twój pojazd został dostarczony!", true)
        }
    }

    fun triggerHornOrSiren() {
        if (activeCarIndex >= 0) {
            val car = cars[activeCarIndex]
            if (car.isPolice) {
                showBanner("Syrena policyjna aktywna", true)
            } else {
                // Nearby traffic yields slightly
                showBanner("BEEP BEEP!", true)
            }
        }
    }

    fun startMission(mission: MissionDefinition) {
        activeMission = mission
        missionStepIndex = 0
        missionTimeLeft = mission.timeLimitSec
        missionElapsed = 0f
        if (mission.initialWantedStars > wantedStars) {
            wantedStars = mission.initialWantedStars
            evadeTimer = 14f
        }
        // Place player near mission start if far away
        val dist = hypot(playerX - mission.startX, playerZ - mission.startZ)
        if (dist > 35f && activeCarIndex < 0) {
            playerX = mission.startX
            playerZ = mission.startZ + 6f
        }
        showBanner("MISJA: ${mission.title}", true)
    }

    fun cancelMission() {
        activeMission = null
        showBanner("Misja anulowana", false)
    }

    fun clearWantedCheatOrPaySpray() {
        wantedStars = 0
        isEvading = false
        bustTimer = 0f
        playerHealth = 100f
        playerArmor = 40f + characterConfig.armorLevel * 15f
        cars.getOrNull(activeCarIndex)?.let {
            it.health = it.tuning.effectiveMaxArmor()
        }
    }

    private fun raiseWanted(targetMinStars: Int, reason: String? = null) {
        val next = maxOf(wantedStars, targetMinStars).coerceAtMost(5)
        if (next > wantedStars) {
            wantedStars = next
            reason?.let { showBanner("POŚCIG ★$wantedStars: $it", false) }
        }
        evadeTimer = 14f
        isEvading = false
    }

    private fun showBanner(text: String, positive: Boolean) {
        bannerText = text
        bannerPositive = positive
        bannerTimer = 3.2f
    }

    fun orbitCamera(deltaDeg: Float) {
        cameraYawDeg = (cameraYawDeg + deltaDeg) % 360f
        manualOrbitCooldown = 2.2f
    }

    fun step(dtRaw: Float) {
        if (isPaused) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simClock += dt

        if (manualOrbitCooldown > 0f) {
            manualOrbitCooldown = (manualOrbitCooldown - dt).coerceAtLeast(0f)
        }

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        // Day/night cycle progression
        if (dayCycleAuto) {
            dayTimeHour = (dayTimeHour + dt * 0.12f) % 24f
            daySyncTimer += dt
            if (daySyncTimer > 3f) {
                daySyncTimer = 0f
                onEvent(SimEvent.DayHourSynced(dayTimeHour))
            }
        }

        // Update player either on foot or inside vehicle
        if (activeCarIndex >= 0) {
            stepPlayerDriving(dt)
            if (manualOrbitCooldown <= 0f && cameraMode != CameraMode.TOP_DOWN) {
                val diff = shortestAngleDiff(cameraYawDeg, playerYawDeg)
                cameraYawDeg = (cameraYawDeg + diff * (5.0f * dt).coerceAtMost(1f)) % 360f
            }
        } else {
            stepPlayerOnFoot(dt)
        }

        // Update AI Traffic & Police Cars
        stepAiVehicles(dt)

        // Resolve full Oriented Bounding Box collisions between all vehicles
        resolveAllCarCollisions()

        // Keep player coordinates synced with driven car or push on-foot player out of car bodies
        if (activeCarIndex >= 0) {
            cars.getOrNull(activeCarIndex)?.let {
                playerX = it.x
                playerZ = it.z
                playerYawDeg = it.yawDeg
            }
        } else {
            resolvePointAgainstCars(0.45f)
        }

        // Update Pedestrians
        stepPedestrians(dt)

        // Check Garage Pay & Spray bay at (-72, -54)
        val garageDist = hypot(playerX - (-72f), playerZ - (-56f))
        if (garageDist < 7.5f && (wantedStars > 0 || playerHealth < 98f)) {
            clearWantedCheatOrPaySpray()
            showBanner("LAKIEROWNIA: Naprawa i czysta kartoteka!", true)
        }

        // Wanted Pursuit & Evasion logic
        stepWantedSystem(dt)

        // Active Mission Progression
        stepMissionSystem(dt)
    }

    private fun stepPlayerOnFoot(dt: Float) {
        val c = controls
        val mag = hypot(c.moveX, c.moveY)
        if (mag > 0.08f) {
            val baseSpeed = 6.5f + (characterConfig.staminaLevel - 1) * 0.8f
            val speed = if (c.sprint) baseSpeed * 1.48f else baseSpeed

            val refCamYaw = if (cameraMode == CameraMode.TOP_DOWN) 0f else cameraYawDeg
            val camRad = Math.toRadians(refCamYaw.toDouble())
            val camFwdX = sin(camRad).toFloat()
            val camFwdZ = cos(camRad).toFloat()
            // Right-handed OpenGL: F x Up = (-Fz, 0, Fx)
            val camRightX = -cos(camRad).toFloat()
            val camRightZ = sin(camRad).toFloat()

            val fwdInput = -c.moveY
            val rightInput = c.moveX
            val worldMoveX = camFwdX * fwdInput + camRightX * rightInput
            val worldMoveZ = camFwdZ * fwdInput + camRightZ * rightInput

            val targetYaw = Math.toDegrees(atan2(worldMoveX.toDouble(), worldMoveZ.toDouble())).toFloat()
            val yawDiff = shortestAngleDiff(playerYawDeg, targetYaw)
            playerYawDeg = (playerYawDeg + yawDiff * (16f * dt).coerceAtMost(1f)) % 360f

            val moveLen = hypot(worldMoveX, worldMoveZ).coerceAtLeast(0.001f)
            val stepScale = speed * dt * mag.coerceAtMost(1f)
            val nx = playerX + (worldMoveX / moveLen) * stepScale
            val nz = playerZ + (worldMoveZ / moveLen) * stepScale
            val resolved = resolvePointCollision(nx, nz, 0.45f)
            playerX = resolved.first
            playerZ = resolved.second
            walkSpeedRatio = if (c.sprint) 1f else 0.65f
            walkPhase += dt * (if (c.sprint) 14f else 9f)

            if (fwdInput > 0.15f && manualOrbitCooldown <= 0f && cameraMode != CameraMode.TOP_DOWN) {
                val camDiff = shortestAngleDiff(cameraYawDeg, playerYawDeg)
                cameraYawDeg = (cameraYawDeg + camDiff * (1.8f * dt).coerceAtMost(1f)) % 360f
            }
        } else {
            walkSpeedRatio = 0f
        }
    }

    private fun stepPlayerDriving(dt: Float) {
        val car = cars.getOrNull(activeCarIndex) ?: run {
            activeCarIndex = -1
            return
        }
        val c = controls
        val maxSpeed = car.tuning.effectiveTopSpeed()
        val accel = car.tuning.effectiveAccel()
        val handling = car.tuning.effectiveHandling()

        val usingNitro = c.nitro && nitroAmount > 2f && c.throttle > 0.1f
        val boostMult = if (usingNitro) car.tuning.effectiveNitroBoost() else 1f
        if (usingNitro) {
            nitroAmount = (nitroAmount - dt * 26f).coerceAtLeast(0f)
        } else {
            nitroAmount = (nitroAmount + dt * 9f).coerceAtMost(100f)
        }

        car.isBraking = c.brake > 0.1f || c.handbrake

        // Acceleration & reverse
        if (c.throttle > 0.05f) {
            car.speed += accel * boostMult * c.throttle * dt
        } else if (c.brake > 0.05f) {
            if (car.speed > 1.5f) {
                car.speed -= accel * 1.9f * c.brake * dt
            } else {
                car.speed -= accel * 0.85f * c.brake * dt
            }
        } else {
            // Natural rolling drag
            car.speed *= (1f - 1.4f * dt).coerceAtLeast(0f)
            if (abs(car.speed) < 0.25f) car.speed = 0f
        }

        if (c.handbrake) {
            car.speed *= (1f - 2.6f * dt).coerceAtLeast(0f)
        }

        car.speed = car.speed.coerceIn(-12f, maxSpeed * boostMult)

        // Steering
        val targetSteer = -c.steer * 28f
        car.steerDeg += (targetSteer - car.steerDeg) * (10f * dt).coerceAtMost(1f)

        val speedFactor = (abs(car.speed) / 14f).coerceIn(0f, 1f)
        val dirSign = if (car.speed >= -0.1f) 1f else -1f
        val turnRate = if (c.handbrake) 118f else 88f
        car.yawDeg = (car.yawDeg + -c.steer * turnRate * handling * speedFactor * dirSign * dt) % 360f

        val rad = Math.toRadians(car.yawDeg.toDouble())
        val forwardX = sin(rad).toFloat()
        val forwardZ = cos(rad).toFloat()

        // Slight drift inertia
        val grip = if (c.handbrake) 2.5f else 6.5f * handling
        val targetVx = forwardX * car.speed
        val targetVz = forwardZ * car.speed
        car.vx += (targetVx - car.vx) * (grip * dt).coerceAtMost(1f)
        car.vz += (targetVz - car.vz) * (grip * dt).coerceAtMost(1f)

        val nextX = car.x + car.vx * dt
        val nextZ = car.z + car.vz * dt
        val carRadius = car.tuning.model.width * 0.58f
        val resolved = resolvePointCollision(nextX, nextZ, carRadius)

        if (abs(resolved.first - nextX) > 0.05f || abs(resolved.second - nextZ) > 0.05f) {
            car.speed *= 0.45f
            car.vx *= 0.35f
            car.vz *= 0.35f
        }
        car.x = resolved.first
        car.z = resolved.second
        playerX = car.x
        playerZ = car.z
        playerYawDeg = car.yawDeg
    }

    private fun stepAiVehicles(dt: Float) {
        val roadLines = CityWorldBuilder.ROAD_LINES

        // Determine which police cars are closest so only a fair number pursue based on wantedStars
        val maxActiveChasers = when (wantedStars) {
            0 -> 0
            1 -> 2
            2 -> 3
            else -> 4
        }
        val chasingPoliceIds: Set<Int> = if (maxActiveChasers > 0) {
            cars.filter { it.isPolice }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(maxActiveChasers)
                .map { it.id }
                .toSet()
        } else emptySet()

        for (i in cars.indices) {
            if (i == activeCarIndex) continue
            val car = cars[i]

            if (car.isPolice) {
                car.sirenPhase += dt * 14f
                if (wantedStars > 0 && car.id in chasingPoliceIds) {
                    val dx = playerX - car.x
                    val dz = playerZ - car.z
                    val dist = hypot(dx, dz)

                    // Only reposition far cruisers at 3+ stars when not already evading
                    if (dist > 200f && wantedStars >= 3 && !isEvading) {
                        val angle = rng.nextFloat() * 6.28f
                        val spawnX = (playerX + cos(angle) * 135f).coerceIn(-216f, 216f)
                        val spawnZ = (playerZ + sin(angle) * 135f).coerceIn(-216f, 216f)
                        car.x = roadLines.minByOrNull { abs(it - spawnX) } ?: spawnX
                        car.z = spawnZ
                        car.speed = 12f
                    } else {
                        val desiredYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                        val diff = shortestAngleDiff(car.yawDeg, desiredYaw)
                        val maxTurn = (68f + wantedStars * 8f) * dt
                        car.yawDeg = (car.yawDeg + diff.coerceIn(-maxTurn, maxTurn)) % 360f
                        car.steerDeg = diff.coerceIn(-24f, 24f)

                        // Fair speed scaling so player cars can outrun 1-2 star chases cleanly
                        val chaseSpeed = when (wantedStars) {
                            1 -> 19f
                            2 -> 23f
                            3 -> 26.5f
                            4 -> 30f
                            else -> 33.5f
                        }
                        // Slow down slightly when very close instead of relentlessly pinning
                        val targetSpd = if (dist < 6.5f) 8f else chaseSpeed
                        car.isBraking = targetSpd < car.speed - 2f
                        car.speed += (targetSpd - car.speed) * 2.0f * dt

                        val rad = Math.toRadians(car.yawDeg.toDouble())
                        val nx = car.x + sin(rad).toFloat() * car.speed * dt
                        val nz = car.z + cos(rad).toFloat() * car.speed * dt
                        val resolved = resolvePointCollision(nx, nz, car.tuning.model.width * 0.56f)
                        if (abs(resolved.first - nx) > 0.08f || abs(resolved.second - nz) > 0.08f) {
                            car.yawDeg = (car.yawDeg + 95f * dt) % 360f
                            car.speed *= 0.6f
                        }
                        car.x = resolved.first
                        car.z = resolved.second

                        // Gentle collision damage only at 2+ stars
                        if (wantedStars >= 2 && dist < 3.4f && activeCarIndex >= 0 && car.speed > 12f) {
                            val dmg = dt * (1.2f * wantedStars)
                            playerArmor = (playerArmor - dmg).coerceAtLeast(0f)
                            if (playerArmor <= 0f) {
                                playerHealth = (playerHealth - dmg * 0.8f).coerceAtLeast(0f)
                            }
                        }
                    }
                    continue
                }
            }

            if (car.isPlayerPersonal) {
                car.speed *= (1f - 3f * dt).coerceAtLeast(0f)
                car.isBraking = false
                continue
            }

            val dx = car.aiTargetX - car.x
            val dz = car.aiTargetZ - car.z
            val distToNode = hypot(dx, dz)
            if (distToNode < 5f) {
                val snapX = roadLines.minByOrNull { abs(it - car.x) } ?: 0f
                val snapZ = roadLines.minByOrNull { abs(it - car.z) } ?: 0f
                when (rng.nextInt(4)) {
                    0 -> { car.aiTargetX = (snapX + 72f).coerceIn(-216f, 216f); car.aiTargetZ = snapZ }
                    1 -> { car.aiTargetX = (snapX - 72f).coerceIn(-216f, 216f); car.aiTargetZ = snapZ }
                    2 -> { car.aiTargetX = snapX; car.aiTargetZ = (snapZ + 72f).coerceIn(-216f, 216f) }
                    else -> { car.aiTargetX = snapX; car.aiTargetZ = (snapZ - 72f).coerceIn(-216f, 216f) }
                }
            }

            val desiredYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val diff = shortestAngleDiff(car.yawDeg, desiredYaw)
            car.yawDeg = (car.yawDeg + diff.coerceIn(-95f * dt, 95f * dt)) % 360f

            // Look-ahead obstacle check for other cars and the player
            val rad = Math.toRadians(car.yawDeg.toDouble())
            val fwdX = sin(rad).toFloat()
            val fwdZ = cos(rad).toFloat()
            var obstacleAhead = hypot(playerX - (car.x + fwdX * 5.5f), playerZ - (car.z + fwdZ * 5.5f)) < 4.5f
            if (!obstacleAhead) {
                for (j in cars.indices) {
                    if (j == i) continue
                    val other = cars[j]
                    val relX = other.x - car.x
                    val relZ = other.z - car.z
                    val forwardProj = relX * fwdX + relZ * fwdZ
                    if (forwardProj in 1.5f..11.5f) {
                        val sideDist = abs(relX * (-fwdZ) + relZ * fwdX)
                        if (sideDist < 2.6f) {
                            obstacleAhead = true
                            break
                        }
                    }
                }
            }

            val targetSpeed = if (obstacleAhead) 0f else 11.5f
            car.isBraking = obstacleAhead
            car.speed += (targetSpeed - car.speed) * (if (obstacleAhead) 5.5f else 2.8f) * dt

            val nx = car.x + fwdX * car.speed * dt
            val nz = car.z + fwdZ * car.speed * dt
            val resolved = resolvePointCollision(nx, nz, car.tuning.model.width * 0.54f)
            car.x = resolved.first
            car.z = resolved.second
        }
    }

    private fun resolveAllCarCollisions() {
        for (i in 0 until cars.size) {
            val a = cars[i]
            for (j in i + 1 until cars.size) {
                val b = cars[j]
                // Quick broadphase reject
                if (abs(a.x - b.x) > 6.5f || abs(a.z - b.z) > 6.5f) continue

                val mtv = computeObbMtv(a, b) ?: continue
                val nx = mtv.first
                val nz = mtv.second
                val depth = mtv.third

                val aIsPlayer = (i == activeCarIndex)
                val bIsPlayer = (j == activeCarIndex)

                // Separate vehicles cleanly with zero overlap
                val aWeight = when {
                    aIsPlayer -> 0.45f
                    bIsPlayer -> 0.55f
                    a.isPlayerPersonal -> 0.3f
                    else -> 0.5f
                }
                val bWeight = 1f - aWeight
                a.x += nx * depth * aWeight
                a.z += nz * depth * aWeight
                b.x -= nx * depth * bWeight
                b.z -= nz * depth * bWeight

                // Resolve building bounds after push
                val resA = resolvePointCollision(a.x, a.z, a.tuning.model.width * 0.52f)
                a.x = resA.first; a.z = resA.second
                val resB = resolvePointCollision(b.x, b.z, b.tuning.model.width * 0.52f)
                b.x = resB.first; b.z = resB.second

                // Velocity damping & wanted trigger on hard player impact
                val aRad = Math.toRadians(a.yawDeg.toDouble())
                val bRad = Math.toRadians(b.yawDeg.toDouble())
                val aVx = sin(aRad).toFloat() * a.speed
                val aVz = cos(aRad).toFloat() * a.speed
                val bVx = sin(bRad).toFloat() * b.speed
                val bVz = cos(bRad).toFloat() * b.speed
                val relSpeed = hypot(aVx - bVx, aVz - bVz)

                if (aIsPlayer || bIsPlayer) {
                    val playerCar = if (aIsPlayer) a else b
                    val otherCar = if (aIsPlayer) b else a
                    if (relSpeed > 5f) {
                        playerCar.speed *= 0.68f
                        playerCar.vx *= 0.60f
                        playerCar.vz *= 0.60f
                        otherCar.speed *= 0.40f
                    }
                    if (otherCar.isPolice && relSpeed > 17f) {
                        raiseWanted(2, "Taranowanie radiowozu!")
                    } else if (!otherCar.isPolice && relSpeed > 26f) {
                        raiseWanted(1, "Niebezpieczna kolizja")
                    }
                } else if (relSpeed > 3f) {
                    a.speed *= 0.45f
                    b.speed *= 0.45f
                }
            }
        }
    }

    // 2D SAT Minimum Translation Vector separating car A from car B (returns unit normal nx, nz + overlap depth)
    private fun computeObbMtv(a: WorldCar, b: WorldCar): Triple<Float, Float, Float>? {
        val aRad = Math.toRadians(a.yawDeg.toDouble())
        val aFx = sin(aRad).toFloat(); val aFz = cos(aRad).toFloat()
        val aRx = -aFz; val aRz = aFx
        val aHalfW = a.tuning.model.width * 0.5f
        val aHalfL = a.tuning.model.length * 0.5f

        val bRad = Math.toRadians(b.yawDeg.toDouble())
        val bFx = sin(bRad).toFloat(); val bFz = cos(bRad).toFloat()
        val bRx = -bFz; val bRz = bFx
        val bHalfW = b.tuning.model.width * 0.5f
        val bHalfL = b.tuning.model.length * 0.5f

        val dx = a.x - b.x
        val dz = a.z - b.z

        var minOverlap = Float.MAX_VALUE
        var bestAxisX = 0f
        var bestAxisZ = 0f

        val axesX = floatArrayOf(aRx, aFx, bRx, bFx)
        val axesZ = floatArrayOf(aRz, aFz, bRz, bFz)

        for (k in 0 until 4) {
            val ax = axesX[k]
            val az = axesZ[k]
            val projA = abs(ax * aRx + az * aRz) * aHalfW + abs(ax * aFx + az * aFz) * aHalfL
            val projB = abs(ax * bRx + az * bRz) * bHalfW + abs(ax * bFx + az * bFz) * bHalfL
            val dist = abs(dx * ax + dz * az)
            val overlap = projA + projB - dist
            if (overlap <= 0f) return null
            if (overlap < minOverlap) {
                minOverlap = overlap
                val sign = if (dx * ax + dz * az >= 0f) 1f else -1f
                bestAxisX = ax * sign
                bestAxisZ = az * sign
            }
        }
        return Triple(bestAxisX, bestAxisZ, minOverlap)
    }

    private fun resolvePointAgainstCars(radius: Float) {
        val adj = pushPointOutOfCars(playerX, playerZ, radius)
        playerX = adj.first
        playerZ = adj.second
    }

    private fun pushPointOutOfCars(px: Float, pz: Float, radius: Float): Pair<Float, Float> {
        var rxPos = px
        var rzPos = pz
        for (car in cars) {
            if (abs(rxPos - car.x) > 4f || abs(rzPos - car.z) > 4f) continue
            val rad = Math.toRadians(car.yawDeg.toDouble())
            val fx = sin(rad).toFloat(); val fz = cos(rad).toFloat()
            val rx = -fz; val rz = fx
            val dx = rxPos - car.x
            val dz = rzPos - car.z
            val localRight = dx * rx + dz * rz
            val localFwd = dx * fx + dz * fz
            val hw = car.tuning.model.width * 0.5f + radius
            val hl = car.tuning.model.length * 0.5f + radius
            if (abs(localRight) < hw && abs(localFwd) < hl) {
                val penR = hw - abs(localRight)
                val penF = hl - abs(localFwd)
                if (penR < penF) {
                    val s = if (localRight >= 0f) 1f else -1f
                    rxPos += rx * penR * s
                    rzPos += rz * penR * s
                } else {
                    val s = if (localFwd >= 0f) 1f else -1f
                    rxPos += fx * penF * s
                    rzPos += fz * penF * s
                }
            }
        }
        return rxPos to rzPos
    }

    private fun stepPedestrians(dt: Float) {
        for (ped in peds) {
            if (ped.isPoliceOfficer && wantedStars > 0) {
                val dx = playerX - ped.x
                val dz = playerZ - ped.z
                val d = hypot(dx, dz)
                if (d < 40f && d > 1.3f) {
                    ped.yawDeg = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    val rad = Math.toRadians(ped.yawDeg.toDouble())
                    val nx = ped.x + sin(rad).toFloat() * 4.2f * dt
                    val nz = ped.z + cos(rad).toFloat() * 4.2f * dt
                    val res = resolvePointCollision(nx, nz, 0.4f)
                    val carFree = pushPointOutOfCars(res.first, res.second, 0.4f)
                    ped.x = carFree.first
                    ped.z = carFree.second
                    ped.walkPhase += dt * 11f
                    if (d < 2.1f && activeCarIndex < 0) {
                        playerHealth = (playerHealth - dt * 6f).coerceAtLeast(0f)
                    }
                    continue
                }
            }

            val rad = Math.toRadians(ped.yawDeg.toDouble())
            val nx = ped.x + sin(rad).toFloat() * ped.speed * dt
            val nz = ped.z + cos(rad).toFloat() * ped.speed * dt
            val res = resolvePointCollision(nx, nz, 0.4f)
            if (abs(res.first - nx) > 0.05f || abs(res.second - nz) > 0.05f || rng.nextFloat() < 0.008f) {
                ped.yawDeg = (ped.yawDeg + 90f + rng.nextFloat() * 90f) % 360f
            } else {
                val carFree = pushPointOutOfCars(res.first, res.second, 0.4f)
                ped.x = carFree.first
                ped.z = carFree.second
            }
            ped.walkPhase += dt * 7f
        }
    }

    private fun stepWantedSystem(dt: Float) {
        // Speeding right past a police cruiser raises 1 star
        if (activeCarIndex >= 0 && wantedStars == 0) {
            val playerSpeed = abs(cars[activeCarIndex].speed)
            if (playerSpeed > 34f) {
                val nearCop = cars.any { it.isPolice && hypot(it.x - playerX, it.z - playerZ) < 16f }
                if (nearCop) {
                    raiseWanted(1, "Przekroczenie prędkości!")
                }
            }
        }

        if (wantedStars > 0) {
            val closestCopDist = cars.filter { it.isPolice }.minOfOrNull {
                hypot(it.x - playerX, it.z - playerZ)
            } ?: 999f

            val closestOfficerDist = peds.filter { it.isPoliceOfficer }.minOfOrNull {
                hypot(it.x - playerX, it.z - playerZ)
            } ?: 999f

            val minPoliceDist = minOf(closestCopDist, closestOfficerDist)

            // Busted check only if stopped right next to police
            val playerSpeed = if (activeCarIndex >= 0) abs(cars[activeCarIndex].speed) else 0f
            if (minPoliceDist < 5.5f && playerSpeed < 1.5f) {
                bustTimer += dt
                if (bustTimer >= 4.5f) {
                    handleBustedOrWasted(wasBusted = true)
                    return
                }
            } else {
                bustTimer = (bustTimer - dt * 1.8f).coerceAtLeast(0f)
            }

            // Fair evasion check
            if (minPoliceDist > 36f) {
                isEvading = true
                evadeTimer -= dt
                if (evadeTimer <= 0f) {
                    val bonus = wantedStars * 150
                    wantedStars = 0
                    isEvading = false
                    showBanner("POŚCIG ZGUBIONY! +$$bonus", true)
                    onEvent(SimEvent.CashEarned(bonus, "Zgubiono pościg"))
                }
            } else {
                isEvading = false
                evadeTimer = 5.5f + wantedStars * 1.2f
            }
        }

        if (playerHealth <= 0f) {
            handleBustedOrWasted(wasBusted = false)
        }
    }

    private fun handleBustedOrWasted(wasBusted: Boolean) {
        val fine = 250
        wantedStars = 0
        isEvading = false
        bustTimer = 0f
        playerHealth = 100f
        playerArmor = 40f + characterConfig.armorLevel * 15f
        activeCarIndex = -1
        playerX = 72f
        playerZ = -48f
        playerYawDeg = 0f
        if (activeMission != null) {
            val failed = activeMission!!
            activeMission = null
            onEvent(SimEvent.MissionFailed(failed, if (wasBusted) "Złapany przez policję" else "Nokaut"))
        }
        showBanner(if (wasBusted) "ZŁAPANY! Kaucja -$${fine}" else "NOKAUT! Szpital -$${fine}", false)
        onEvent(SimEvent.PlayerBustedOrWasted(fine, wasBusted))
    }

    private fun stepMissionSystem(dt: Float) {
        val mission = activeMission ?: return
        missionElapsed += dt
        missionTimeLeft -= dt

        if (missionTimeLeft <= 0f) {
            activeMission = null
            showBanner("CZAS MINĄŁ! Misja nieudana", false)
            onEvent(SimEvent.MissionFailed(mission, "Koniec czasu"))
            return
        }

        if (mission.type == MissionType.POLICE_SURVIVAL && missionStepIndex == 0) {
            if (missionElapsed >= 25f && wantedStars == 0) {
                // Survived and evaded early!
                completeActiveMission()
                return
            }
        }

        val target = mission.targetPoints.getOrNull(missionStepIndex)
        if (target != null) {
            val d = hypot(playerX - target.first, playerZ - target.second)
            if (d < 8.5f) {
                if (missionStepIndex + 1 >= mission.targetPoints.size) {
                    completeActiveMission()
                } else {
                    missionStepIndex++
                    showBanner("Punkt ${missionStepIndex}/${mission.targetPoints.size} zaliczony!", true)
                }
            }
        }
    }

    private fun completeActiveMission() {
        val mission = activeMission ?: return
        activeMission = null
        wantedStars = 0
        isEvading = false
        showBanner("UKOŃCZONO: ${mission.title}! +$${mission.rewardCash}", true)
        onEvent(SimEvent.MissionCompleted(mission, missionElapsed))
    }

    fun getCurrentMissionTarget(): Pair<Float, Float>? {
        return activeMission?.targetPoints?.getOrNull(missionStepIndex)
    }

    fun buildHudSnapshot(): HudSnapshot {
        val currentCar = cars.getOrNull(activeCarIndex)
        val canEnter = activeCarIndex < 0 && cars.any { hypot(it.x - playerX, it.z - playerZ) < 6.5f }
        val nearGarage = hypot(playerX - (-72f), playerZ - (-56f)) < 12f

        val nearbyMission = if (activeMission == null) {
            MissionCatalog.missions.firstOrNull { hypot(it.startX - playerX, it.startZ - playerZ) < 10f }
        } else null

        val blips = mutableListOf<MinimapBlip>()
        blips.add(MinimapBlip(-72f, -56f, BlipType.GARAGE_PAY_SPRAY))
        cars.firstOrNull { it.isPlayerPersonal }?.let {
            if (activeCarIndex != 0) blips.add(MinimapBlip(it.x, it.z, BlipType.PLAYER_CAR))
        }
        cars.filter { it.isPolice }.forEach {
            blips.add(MinimapBlip(it.x, it.z, BlipType.POLICE))
        }
        val mTarget = getCurrentMissionTarget()
        if (mTarget != null) {
            blips.add(MinimapBlip(mTarget.first, mTarget.second, BlipType.MISSION_TARGET))
        } else {
            MissionCatalog.missions.forEach { m ->
                blips.add(MinimapBlip(m.startX, m.startZ, BlipType.MISSION_START))
            }
        }

        val speedKmh = if (currentCar != null) (abs(currentCar.speed) * 3.8f).toInt() else 0
        val objText = activeMission?.let { m ->
            val step = missionStepIndex + 1
            val total = m.targetPoints.size
            when (m.type) {
                MissionType.POLICE_SURVIVAL -> "Ucieknij przed obławą do kryjówki ($step/$total)"
                else -> "Dotrzyj do znacznika na radarze ($step/$total)"
            }
        } ?: ""

        return HudSnapshot(
            playerX = playerX,
            playerZ = playerZ,
            playerYawDeg = playerYawDeg,
            camYawDeg = if (cameraMode == CameraMode.TOP_DOWN) 0f else cameraYawDeg,
            inVehicle = activeCarIndex >= 0,
            vehicleName = currentCar?.tuning?.model?.displayName ?: "",
            speedKmh = speedKmh,
            health = playerHealth,
            armor = playerArmor,
            nitro = nitroAmount,
            wantedStars = wantedStars,
            isEvading = isEvading,
            bustProgress = (bustTimer / 4.5f).coerceIn(0f, 1f),
            canEnterVehicle = canEnter,
            nearGarageBay = nearGarage,
            nearbyMission = nearbyMission,
            activeMission = activeMission,
            missionStepIndex = missionStepIndex,
            missionTimeLeft = missionTimeLeft,
            missionObjectiveText = objText,
            dayTimeHour = dayTimeHour,
            statusBanner = bannerText,
            statusBannerPositive = bannerPositive,
            blips = blips
        )
    }

    private fun resolvePointCollision(x: Float, z: Float, radius: Float): Pair<Float, Float> {
        var rx = x.coerceIn(-CityWorldBuilder.WORLD_HALF + 4f, CityWorldBuilder.WORLD_HALF - 4f)
        var rz = z.coerceIn(-CityWorldBuilder.WORLD_HALF + 4f, CityWorldBuilder.WORLD_HALF - 4f)
        for (b in colliders) {
            val minX = b.minX - radius
            val maxX = b.maxX + radius
            val minZ = b.minZ - radius
            val maxZ = b.maxZ + radius
            if (rx > minX && rx < maxX && rz > minZ && rz < maxZ) {
                val dLeft = abs(rx - minX)
                val dRight = abs(maxX - rx)
                val dTop = abs(rz - minZ)
                val dBottom = abs(maxZ - rz)
                val m = minOf(dLeft, dRight, dTop, dBottom)
                when (m) {
                    dLeft -> rx = minX
                    dRight -> rx = maxX
                    dTop -> rz = minZ
                    else -> rz = maxZ
                }
            }
        }
        return rx to rz
    }

    private fun shortestAngleDiff(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun currentTimeSeconds(): Float = simClock
}
