package com.example

import com.example.data.model.MissionCatalog
import com.example.engine3d.CityGlRenderer
import com.example.engine3d.CityWorldBuilder
import com.example.engine3d.GameWorldSimulation
import com.example.engine3d.InputControls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {
    @Test
    fun cityWorldBuildsValidGeometryAndColliders() {
        val world = CityWorldBuilder.build()
        assertTrue(world.opaqueVertices.isNotEmpty())
        assertTrue(world.nightGlowVertices.isNotEmpty())
        assertTrue(world.colliders.size > 20)
    }

    @Test
    fun dayNightAtmosphereTransitionsProperly() {
        val noon = CityGlRenderer.computeAtmosphere(12.5f)
        val midnight = CityGlRenderer.computeAtmosphere(23.5f)
        assertTrue(noon.nightFactor < 0.1f)
        assertTrue(midnight.nightFactor > 0.9f)
        assertTrue(noon.skyB > midnight.skyB)
    }

    @Test
    fun playerCanEnterCarDriveAndAdvanceDayCycle() {
        val world = CityWorldBuilder.build()
        val sim = GameWorldSimulation(world.colliders) {}
        val startHour = sim.dayTimeHour

        // Move close to personal vehicle at (4, 16)
        sim.playerX = 4f
        sim.playerZ = 14f
        sim.toggleEnterExitVehicle()
        assertTrue(sim.activeCarIndex == 0)

        sim.controls = InputControls(throttle = 1f)
        repeat(20) { sim.step(0.03f) }

        val hud = sim.buildHudSnapshot()
        assertTrue(hud.inVehicle)
        assertTrue(hud.speedKmh > 10)
        assertTrue(sim.dayTimeHour != startHour)
    }

    @Test
    fun stealingPoliceCruiserRaisesWantedStars() {
        val world = CityWorldBuilder.build()
        val sim = GameWorldSimulation(world.colliders) {}
        val copCar = sim.cars.first { it.isPolice }
        sim.playerX = copCar.x
        sim.playerZ = copCar.z + 1f
        sim.toggleEnterExitVehicle()
        assertTrue(sim.wantedStars >= 2)
    }

    @Test
    fun completingMissionFiresRewardEvent() {
        val world = CityWorldBuilder.build()
        var completedId: String? = null
        val sim = GameWorldSimulation(world.colliders) { event ->
            if (event is GameWorldSimulation.SimEvent.MissionCompleted) {
                completedId = event.mission.id
            }
        }
        val mission = MissionCatalog.missions.first()
        sim.startMission(mission)
        assertEquals(mission.id, sim.activeMission?.id)

        // Visit each checkpoint
        for ((tx, tz) in mission.targetPoints) {
            sim.playerX = tx
            sim.playerZ = tz
            sim.step(0.02f)
        }
        assertEquals(mission.id, completedId)
    }

    @Test
    fun joystickRightAndUpMoveInCorrectScreenSpaceDirections() {
        val world = CityWorldBuilder.build()
        val sim = GameWorldSimulation(world.colliders) {}
        sim.playerX = 0f
        sim.playerZ = 0f
        sim.cameraYawDeg = 0f

        // Joystick UP (moveY = -1) -> moves forward (+Z)
        sim.controls = InputControls(moveX = 0f, moveY = -1f)
        repeat(10) { sim.step(0.03f) }
        assertTrue("Expected forward +Z movement, got ${sim.playerZ}", sim.playerZ > 1.0f)

        // Reset and push Joystick RIGHT (moveX = +1) -> moves screen right (-X in OpenGL)
        sim.playerX = 0f
        sim.playerZ = 0f
        sim.cameraYawDeg = 0f
        sim.controls = InputControls(moveX = 1f, moveY = 0f)
        repeat(10) { sim.step(0.03f) }
        assertTrue("Expected screen-right -X movement, got ${sim.playerX}", sim.playerX < -1.0f)
    }

    @Test
    fun drivingSteerRightCurvesTowardScreenRight() {
        val world = CityWorldBuilder.build()
        val sim = GameWorldSimulation(world.colliders) {}
        sim.playerX = 4f
        sim.playerZ = 14f
        sim.toggleEnterExitVehicle()
        val startX = sim.cars[0].x

        sim.controls = InputControls(throttle = 1f, steer = 1f)
        repeat(30) { sim.step(0.03f) }
        assertTrue("Expected car to curve screen-right (-X), startX=$startX, now=${sim.cars[0].x}", sim.cars[0].x < startX - 0.5f)
    }

    @Test
    fun carsCollideBumperToBumperWithoutClippingInside() {
        val world = CityWorldBuilder.build()
        val sim = GameWorldSimulation(world.colliders) {}
        val playerCar = sim.cars[0]
        val otherCar = sim.cars[1]
        playerCar.x = 0f; playerCar.z = 0f; playerCar.yawDeg = 0f
        otherCar.x = 0f; otherCar.z = 7f; otherCar.yawDeg = 0f; otherCar.speed = 0f

        sim.playerX = 0f; sim.playerZ = 0f
        sim.toggleEnterExitVehicle()
        sim.controls = InputControls(throttle = 1f)
        repeat(45) { sim.step(0.03f) }

        val minLengthGap = (playerCar.tuning.model.length + otherCar.tuning.model.length) * 0.5f - 0.15f
        val dist = kotlin.math.hypot(playerCar.x - otherCar.x, playerCar.z - otherCar.z)
        assertTrue("Cars clipped inside each other! dist=$dist, expected >= $minLengthGap", dist >= minLengthGap)
    }
}
