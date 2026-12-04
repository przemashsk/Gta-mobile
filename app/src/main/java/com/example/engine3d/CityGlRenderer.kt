package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.CameraMode
import com.example.data.model.MissionCatalog
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class CityGlRenderer(
    private val worldData: CityWorldData,
    private val simulation: GameWorldSimulation,
    private val onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private val shader = GlShaderProgram()
    private val entityRenderer = Entity3DRenderer()
    private lateinit var cityOpaqueMesh: GpuMesh
    private lateinit var cityGlowMesh: GpuMesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)

    private var lastFrameNs: Long = 0L
    private var hudAccum: Float = 0f

    private var camX = 0f
    private var camY = 12f
    private var camZ = 25f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        shader.init()
        entityRenderer.init()
        cityOpaqueMesh = GpuMesh(worldData.opaqueVertices)
        cityGlowMesh = GpuMesh(worldData.nightGlowVertices)
        Matrix.setIdentityM(identityMatrix, 0)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / maxOf(height, 1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, ratio, 0.5f, 450f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        simulation.step(dt)
        hudAccum += dt
        if (hudAccum >= 0.05f) { // 20 Hz UI HUD updates
            hudAccum = 0f
            onHudTick(simulation.buildHudSnapshot())
        }

        val atmosphere = computeAtmosphere(simulation.dayTimeHour)
        GLES20.glClearColor(atmosphere.skyR, atmosphere.skyG, atmosphere.skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        updateCamera(dt)

        GLES20.glUseProgram(shader.programId)
        GLES20.glUniform3f(shader.uLightDirLoc, atmosphere.sunX, atmosphere.sunY, atmosphere.sunZ)
        GLES20.glUniform3f(shader.uLightColorLoc, atmosphere.sunR, atmosphere.sunG, atmosphere.sunB)
        GLES20.glUniform3f(shader.uAmbientColorLoc, atmosphere.ambR, atmosphere.ambG, atmosphere.ambB)
        GLES20.glUniform3f(shader.uFogColorLoc, atmosphere.skyR, atmosphere.skyG, atmosphere.skyB)
        GLES20.glUniform1f(shader.uFogDensityLoc, atmosphere.fogDensity)
        GLES20.glUniform3f(shader.uCameraPosLoc, camX, camY, camZ)

        // Draw static city geometry
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, identityMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, 0f, 0f, 0f, 0f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0.08f)
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)
        cityOpaqueMesh.draw(shader)

        // Draw city windows, streetlights & neon trims (emissive increases at dusk/night!)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0.08f + atmosphere.nightFactor * 0.92f)
        cityGlowMesh.draw(shader)

        // Draw Vehicles (cull distant vehicles > 230m for max mobile performance)
        for (car in simulation.cars) {
            if (hypot(car.x - simulation.playerX, car.z - simulation.playerZ) > 230f) continue
            entityRenderer.drawVehicle(
                shader = shader,
                vpMatrix = vpMatrix,
                x = car.x,
                y = 0f,
                z = car.z,
                yawDeg = car.yawDeg,
                steerDeg = car.steerDeg,
                tuning = car.tuning,
                nightFactor = atmosphere.nightFactor,
                isBraking = car.isBraking,
                isPolice = car.isPolice,
                sirenPhase = car.sirenPhase
            )
        }

        // Draw Pedestrians & Officers
        for (ped in simulation.peds) {
            if (hypot(ped.x - simulation.playerX, ped.z - simulation.playerZ) > 120f) continue
            entityRenderer.drawNpcPedestrian(
                shader = shader,
                vpMatrix = vpMatrix,
                x = ped.x,
                z = ped.z,
                yawDeg = ped.yawDeg,
                walkPhase = ped.walkPhase,
                shirtR = ped.shirtR,
                shirtG = ped.shirtG,
                shirtB = ped.shirtB,
                isPoliceOfficer = ped.isPoliceOfficer
            )
        }

        // Draw Player Character if on foot
        if (simulation.activeCarIndex < 0) {
            entityRenderer.drawCharacter(
                shader = shader,
                vpMatrix = vpMatrix,
                x = simulation.playerX,
                y = 0f,
                z = simulation.playerZ,
                yawDeg = simulation.playerYawDeg,
                walkPhase = simulation.walkPhase,
                walkSpeedRatio = simulation.walkSpeedRatio,
                config = simulation.characterConfig
            )
        }

        // Draw Beacons (Pay & Spray Garage + Active Mission or Mission Starts)
        val t = simulation.currentTimeSeconds() * 3.5f
        entityRenderer.drawMissionBeacon(shader, vpMatrix, -72f, -56f, 2.4f, 0.0f, 0.95f, 1.0f, t)

        val missionTarget = simulation.getCurrentMissionTarget()
        if (missionTarget != null) {
            entityRenderer.drawMissionBeacon(
                shader, vpMatrix,
                missionTarget.first, missionTarget.second,
                3.2f, 1.0f, 0.72f, 0.0f, t
            )
        } else {
            for (m in MissionCatalog.missions) {
                if (hypot(m.startX - simulation.playerX, m.startZ - simulation.playerZ) < 160f) {
                    entityRenderer.drawMissionBeacon(
                        shader, vpMatrix,
                        m.startX, m.startZ,
                        2.1f, 1.0f, 0.18f, 0.58f, t
                    )
                }
            }
        }
    }

    private fun updateCamera(dt: Float) {
        val px = simulation.playerX
        val pz = simulation.playerZ
        val activeCamYaw = if (simulation.cameraMode == CameraMode.TOP_DOWN) 0f else simulation.cameraYawDeg
        val yawRad = Math.toRadians(activeCamYaw.toDouble())
        val inCar = simulation.activeCarIndex >= 0

        val (targetCamX, targetCamY, targetCamZ) = when (simulation.cameraMode) {
            CameraMode.CHASE -> {
                val dist = if (inCar) 12.5f else 6.8f
                val height = if (inCar) 5.2f else 3.4f
                Triple(
                    px - sin(yawRad).toFloat() * dist,
                    height,
                    pz - cos(yawRad).toFloat() * dist
                )
            }
            CameraMode.CLOSE -> {
                val dist = if (inCar) 8.2f else 4.6f
                val height = if (inCar) 3.4f else 2.5f
                Triple(
                    px - sin(yawRad).toFloat() * dist,
                    height,
                    pz - cos(yawRad).toFloat() * dist
                )
            }
            CameraMode.TOP_DOWN -> {
                val height = if (inCar) 34f else 22f
                Triple(px, height, pz - 7f)
            }
        }

        val lerp = (9.5f * dt).coerceIn(0f, 1f)
        camX += (targetCamX - camX) * lerp
        camY += (targetCamY - camY) * lerp
        camZ += (targetCamZ - camZ) * lerp

        val lookAhead = if (simulation.cameraMode == CameraMode.TOP_DOWN) 0f else (if (inCar) 4.0f else 1.8f)
        val lookX = px + sin(yawRad).toFloat() * lookAhead
        val lookY = if (inCar) 1.3f else 1.5f
        val lookZ = pz + cos(yawRad).toFloat() * lookAhead

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    data class Atmosphere(
        val skyR: Float, val skyG: Float, val skyB: Float,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val ambR: Float, val ambG: Float, val ambB: Float,
        val sunX: Float, val sunY: Float, val sunZ: Float,
        val nightFactor: Float,
        val fogDensity: Float
    )

    companion object {
        fun computeAtmosphere(hour: Float): Atmosphere {
            val h = ((hour % 24f) + 24f) % 24f
            // Keyframes: Midnight(0), Dawn(6), Noon(12.5), Sunset(18), Night(21)
            return when {
                h < 5f -> lerpAtmo(NIGHT, NIGHT, 0f)
                h < 7.5f -> lerpAtmo(NIGHT, DAWN, (h - 5f) / 2.5f)
                h < 10.5f -> lerpAtmo(DAWN, NOON, (h - 7.5f) / 3f)
                h < 16.5f -> lerpAtmo(NOON, NOON, 0f)
                h < 19.0f -> lerpAtmo(NOON, SUNSET, (h - 16.5f) / 2.5f)
                h < 21.0f -> lerpAtmo(SUNSET, NIGHT, (h - 19.0f) / 2.0f)
                else -> lerpAtmo(NIGHT, NIGHT, 0f)
            }
        }

        private val NIGHT = Atmosphere(
            0.04f, 0.05f, 0.13f,
            0.35f, 0.45f, 0.78f,
            0.22f, 0.24f, 0.38f,
            -0.3f, 0.7f, -0.5f,
            1.0f, 0.0044f
        )
        private val DAWN = Atmosphere(
            0.88f, 0.48f, 0.56f,
            1.0f, 0.68f, 0.54f,
            0.46f, 0.38f, 0.48f,
            0.85f, 0.35f, 0.3f,
            0.35f, 0.0036f
        )
        private val NOON = Atmosphere(
            0.42f, 0.72f, 0.96f,
            1.0f, 0.97f, 0.92f,
            0.52f, 0.55f, 0.60f,
            0.35f, 0.92f, 0.25f,
            0.0f, 0.0026f
        )
        private val SUNSET = Atmosphere(
            0.78f, 0.32f, 0.44f,
            1.0f, 0.52f, 0.28f,
            0.44f, 0.30f, 0.42f,
            -0.85f, 0.28f, -0.35f,
            0.55f, 0.0038f
        )

        private fun lerpAtmo(a: Atmosphere, b: Atmosphere, tRaw: Float): Atmosphere {
            val t = tRaw.coerceIn(0f, 1f)
            fun l(x: Float, y: Float) = x + (y - x) * t
            return Atmosphere(
                l(a.skyR, b.skyR), l(a.skyG, b.skyG), l(a.skyB, b.skyB),
                l(a.sunR, b.sunR), l(a.sunG, b.sunG), l(a.sunB, b.sunB),
                l(a.ambR, b.ambR), l(a.ambG, b.ambG), l(a.ambB, b.ambB),
                l(a.sunX, b.sunX), l(a.sunY, b.sunY), l(a.sunZ, b.sunZ),
                l(a.nightFactor, b.nightFactor),
                l(a.fogDensity, b.fogDensity)
            )
        }
    }
}
