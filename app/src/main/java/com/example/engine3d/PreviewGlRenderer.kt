package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.CharacterConfig
import com.example.data.model.VehicleTuning
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class PreviewGlRenderer : GLSurfaceView.Renderer {
    enum class Mode { VEHICLE, CHARACTER }

    @Volatile var mode: Mode = Mode.VEHICLE
    @Volatile var vehicleTuning: VehicleTuning = VehicleTuning()
    @Volatile var characterConfig: CharacterConfig = CharacterConfig()
    @Volatile var userYawOffset: Float = 32f
    @Volatile var isNightPreview: Boolean = true

    private val shader = GlShaderProgram()
    private val entityRenderer = Entity3DRenderer()
    private lateinit var floorDiskMesh: GpuMesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)

    private var autoSpin = 0f
    private var walkPhase = 0f
    private var lastNs = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        shader.init()
        entityRenderer.init()

        val mb = MeshBuilder(2048)
        mb.addVerticalCylinder(0f, -0.22f, 0f, 3.6f, 0.22f, 28, 0.14f, 0.17f, 0.28f)
        mb.addVerticalCylinder(0f, -0.20f, 0f, 3.65f, 0.05f, 28, 0.0f, 0.90f, 1.0f)
        floorDiskMesh = GpuMesh(mb.buildFloatArray())

        Matrix.setIdentityM(identityMatrix, 0)
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / maxOf(height, 1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, ratio, 0.4f, 60f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNs = now

        autoSpin = (autoSpin + dt * 16f) % 360f
        walkPhase += dt * 3.8f

        val nightFactor = if (isNightPreview) 0.95f else 0.05f
        if (isNightPreview) {
            GLES20.glClearColor(0.05f, 0.07f, 0.14f, 1f)
        } else {
            GLES20.glClearColor(0.16f, 0.22f, 0.34f, 1f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camDist = if (mode == Mode.VEHICLE) 6.8f else 3.6f
        val camY = if (mode == Mode.VEHICLE) 2.25f else 1.55f
        val lookY = if (mode == Mode.VEHICLE) 0.72f else 1.05f
        val yawRad = Math.toRadians((autoSpin + userYawOffset).toDouble())
        val camX = sin(yawRad).toFloat() * camDist
        val camZ = cos(yawRad).toFloat() * camDist

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, lookY, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(shader.programId)
        GLES20.glUniform3f(shader.uLightDirLoc, 0.45f, 0.85f, 0.4f)
        GLES20.glUniform3f(shader.uLightColorLoc, 1.0f, 0.96f, 0.92f)
        GLES20.glUniform3f(shader.uAmbientColorLoc, 0.42f, 0.45f, 0.54f)
        GLES20.glUniform3f(shader.uFogColorLoc, 0.05f, 0.07f, 0.14f)
        GLES20.glUniform1f(shader.uFogDensityLoc, 0.005f)
        GLES20.glUniform3f(shader.uCameraPosLoc, camX, camY, camZ)

        // Turntable showroom pedestal
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, identityMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, 0f, 0f, 0f, 0f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0.15f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0.55f)
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)
        floorDiskMesh.draw(shader)

        if (mode == Mode.VEHICLE) {
            entityRenderer.drawVehicle(
                shader = shader,
                vpMatrix = vpMatrix,
                x = 0f, y = 0f, z = 0f,
                yawDeg = 0f,
                steerDeg = 12f,
                tuning = vehicleTuning,
                nightFactor = nightFactor,
                isBraking = false
            )
        } else {
            entityRenderer.drawCharacter(
                shader = shader,
                vpMatrix = vpMatrix,
                x = 0f, y = 0f, z = 0f,
                yawDeg = 0f,
                walkPhase = walkPhase,
                walkSpeedRatio = 0.25f,
                config = characterConfig
            )
        }
    }
}
