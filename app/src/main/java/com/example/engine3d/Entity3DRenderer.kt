package com.example.engine3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.data.model.CharacterConfig
import com.example.data.model.EyewearStyle
import com.example.data.model.HairStyle
import com.example.data.model.HeadgearStyle
import com.example.data.model.JacketStyle
import com.example.data.model.NeonUnderglow
import com.example.data.model.RimStyle
import com.example.data.model.SpoilerType
import com.example.data.model.VehicleModel
import com.example.data.model.VehicleTuning
import kotlin.math.abs
import kotlin.math.sin

class Entity3DRenderer {
    private lateinit var unitBox: GpuMesh
    private lateinit var unitWheel: GpuMesh
    private lateinit var unitBeacon: GpuMesh
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    fun init() {
        val boxBuilder = MeshBuilder(1024)
        boxBuilder.addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
        unitBox = GpuMesh(boxBuilder.buildFloatArray())

        val wheelBuilder = MeshBuilder(2048)
        wheelBuilder.addCylinderX(0f, 0f, 0f, 0.5f, 1f, 14, 1f, 1f, 1f)
        unitWheel = GpuMesh(wheelBuilder.buildFloatArray())

        val beaconBuilder = MeshBuilder(1024)
        beaconBuilder.addVerticalCylinder(0f, 0f, 0f, 1f, 1f, 16, 1f, 1f, 1f)
        unitBeacon = GpuMesh(beaconBuilder.buildFloatArray())
    }

    private fun drawBox(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
        specular: Float = 0.15f,
        alpha: Float = 1f,
        localOffsetX: Float = 0f,
        localOffsetY: Float = 0f,
        localOffsetZ: Float = 0f,
        pitchDeg: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (localOffsetX != 0f || localOffsetY != 0f || localOffsetZ != 0f) {
            Matrix.translateM(modelMatrix, 0, localOffsetX, localOffsetY, localOffsetZ)
        }
        if (pitchDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, r, g, b, 1f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, emissive)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, specular)
        GLES20.glUniform1f(shader.uAlphaLoc, alpha)
        unitBox.draw(shader)
    }

    private fun drawWheel(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        carX: Float, carY: Float, carZ: Float,
        carYawDeg: Float,
        localX: Float, localY: Float, localZ: Float,
        steerDeg: Float,
        radius: Float,
        width: Float,
        rimR: Float, rimG: Float, rimB: Float,
        rimStyle: RimStyle
    ) {
        // Rubber Tire
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, carX, carY, carZ)
        Matrix.rotateM(modelMatrix, 0, carYawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(modelMatrix, 0, steerDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, width, radius * 2f, radius * 2f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, 0.06f, 0.06f, 0.08f, 1f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0.14f)
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)
        unitWheel.draw(shader)

        // Alloy Rim Dish
        val rimScale = when (rimStyle) {
            RimStyle.FIVE_SPOKE -> 0.58f
            RimStyle.DEEP_DISH -> 0.65f
            RimStyle.TURBO_FAN -> 0.70f
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, carX, carY, carZ)
        Matrix.rotateM(modelMatrix, 0, carYawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(modelMatrix, 0, steerDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, width * 1.04f, radius * 2f * rimScale, radius * 2f * rimScale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, rimR, rimG, rimB, 1f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0.08f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0.90f)
        unitWheel.draw(shader)

        // Center Hub Cap / Lug Contrast
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, carX, carY, carZ)
        Matrix.rotateM(modelMatrix, 0, carYawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(modelMatrix, 0, steerDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, width * 1.07f, radius * 0.42f, radius * 0.42f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, 0.14f, 0.16f, 0.22f, 1f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 0f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0.6f)
        unitWheel.draw(shader)
    }

    fun drawVehicle(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        steerDeg: Float,
        tuning: VehicleTuning,
        nightFactor: Float,
        isBraking: Boolean,
        isPolice: Boolean = false,
        sirenPhase: Float = 0f
    ) {
        val (pr, pg, pb) = argbToRgb(tuning.primaryColorArgb)
        val (sr, sg, sb) = argbToRgb(tuning.secondaryColorArgb)
        val (rr, rg, rb) = argbToRgb(tuning.rimColorArgb)
        val spec = tuning.finish.specularBoost

        val w = tuning.model.width
        val l = tuning.model.length
        val h = tuning.model.height
        val bodyH = h * 0.44f
        val wheelR = if (tuning.model == VehicleModel.TITAN_SUV) 0.44f else 0.37f
        val wheelW = 0.28f
        val wx = w * 0.47f
        val wz = l * 0.31f

        // Neon Underglow tucked cleanly inside wheelbase on the ground (no tire slicing)
        if (tuning.underglow != NeonUnderglow.NONE) {
            val (nr, ng, nb) = argbToRgb(tuning.underglow.colorArgb)
            val glowAlpha = 0.32f + 0.44f * nightFactor
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            drawBox(
                shader, vpMatrix, x, y + 0.025f, z, yawDeg,
                w * 0.74f, 0.015f, l * 0.78f,
                nr, ng, nb,
                emissive = 1.0f, specular = 0f, alpha = glowAlpha
            )
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // Inner dark wheel-well chassis core (narrower than wheels so tires stand clear!)
        val coreW = w * 0.64f
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            coreW, bodyH * 0.88f, l * 0.94f,
            0.09f, 0.10f, 0.13f,
            specular = 0.1f,
            localOffsetY = wheelR * 0.78f + bodyH * 0.42f
        )

        // Upper sculpted fender/hood/trunk body deck sitting cleanly ABOVE the wheel arches
        val upperBodyH = bodyH * 0.54f
        val upperBodyY = wheelR * 1.56f + upperBodyH * 0.5f
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w, upperBodyH, l,
            pr, pg, pb,
            specular = spec,
            localOffsetY = upperBodyY
        )

        // Center side rocker skirts & doors between front and rear wheel arches
        val doorLen = (wz * 2f) - (wheelR * 2.55f)
        val doorH = bodyH * 0.58f
        val doorY = wheelR * 0.70f + doorH * 0.5f
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w * 0.98f, doorH, doorLen.coerceAtLeast(1.1f),
            if (isPolice) 0.95f else pr,
            if (isPolice) 0.96f else pg,
            if (isPolice) 1.00f else pb,
            specular = spec,
            localOffsetY = doorY
        )

        // Front & Rear Bumpers (between/beyond wheels)
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w * 0.96f, doorH * 0.85f, l * 0.11f,
            0.12f, 0.13f, 0.17f,
            specular = 0.45f,
            localOffsetY = doorY,
            localOffsetZ = l * 0.455f
        )
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w * 0.96f, doorH * 0.85f, l * 0.11f,
            0.12f, 0.13f, 0.17f,
            specular = 0.45f,
            localOffsetY = doorY,
            localOffsetZ = -l * 0.455f
        )

        // Racing Stripe along hood & trunk
        if (!isPolice) {
            drawBox(
                shader, vpMatrix, x, y, z, yawDeg,
                w * 0.24f, upperBodyH + 0.03f, l * 0.98f,
                sr, sg, sb,
                specular = spec,
                localOffsetY = upperBodyY + 0.01f
            )
        }

        // Cabin & Windshield
        val cabinLen = if (tuning.model == VehicleModel.TITAN_SUV) l * 0.60f else l * 0.46f
        val cabinH = h * 0.42f
        val cabinZ = -l * 0.05f
        val bodyTopY = upperBodyY + upperBodyH * 0.5f
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w * 0.82f, cabinH, cabinLen,
            0.09f, 0.12f, 0.18f,
            specular = 0.95f,
            localOffsetY = bodyTopY + cabinH * 0.44f,
            localOffsetZ = cabinZ
        )
        // Roof cap matching primary/police color
        drawBox(
            shader, vpMatrix, x, y, z, yawDeg,
            w * 0.78f, 0.10f, cabinLen * 0.82f,
            if (isPolice) 0.96f else pr,
            if (isPolice) 0.97f else pg,
            if (isPolice) 1.0f else pb,
            specular = spec,
            localOffsetY = bodyTopY + cabinH * 0.92f,
            localOffsetZ = cabinZ
        )

        // Police Lightbar
        if (isPolice) {
            val leftRed = sin(sirenPhase) > 0f
            val barY = bodyTopY + cabinH * 1.04f
            drawBox(
                shader, vpMatrix, x, y, z, yawDeg,
                w * 0.32f, 0.16f, 0.34f,
                1.0f, 0.12f, 0.18f,
                emissive = if (leftRed) 1.25f else 0.15f,
                localOffsetX = -w * 0.20f, localOffsetY = barY, localOffsetZ = cabinZ
            )
            drawBox(
                shader, vpMatrix, x, y, z, yawDeg,
                w * 0.32f, 0.16f, 0.34f,
                0.15f, 0.45f, 1.0f,
                emissive = if (!leftRed) 1.25f else 0.15f,
                localOffsetX = w * 0.20f, localOffsetY = barY, localOffsetZ = cabinZ
            )
        }

        // Spoiler (Visual Tuning)
        if (!isPolice && tuning.spoiler != SpoilerType.NONE) {
            val spY = bodyTopY + (if (tuning.spoiler == SpoilerType.GT_WING) 0.24f else 0.06f)
            val spH = if (tuning.spoiler == SpoilerType.GT_WING) 0.08f else 0.10f
            val spD = if (tuning.spoiler == SpoilerType.GT_WING) 0.38f else 0.22f
            drawBox(
                shader, vpMatrix, x, y, z, yawDeg,
                w * 0.94f, spH, spD,
                sr, sg, sb,
                specular = 0.7f,
                localOffsetY = spY,
                localOffsetZ = -l * 0.45f
            )
            if (tuning.spoiler == SpoilerType.GT_WING) {
                drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.08f, 0.22f, 0.14f, 0.15f, 0.15f, 0.2f,
                    localOffsetX = -w * 0.28f, localOffsetY = spY - 0.12f, localOffsetZ = -l * 0.45f)
                drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.08f, 0.22f, 0.14f, 0.15f, 0.15f, 0.2f,
                    localOffsetX = w * 0.28f, localOffsetY = spY - 0.12f, localOffsetZ = -l * 0.45f)
            }
        }

        // Headlights (+Z front)
        val headEmissive = 0.35f + nightFactor * 0.95f
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.38f, 0.15f, 0.08f, 0.85f, 0.96f, 1.0f,
            emissive = headEmissive, localOffsetX = -w * 0.32f, localOffsetY = upperBodyY, localOffsetZ = l * 0.50f)
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.38f, 0.15f, 0.08f, 0.85f, 0.96f, 1.0f,
            emissive = headEmissive, localOffsetX = w * 0.32f, localOffsetY = upperBodyY, localOffsetZ = l * 0.50f)

        // Taillights (-Z rear)
        val tailEmissive = if (isBraking) 1.1f else (0.25f + nightFactor * 0.55f)
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.42f, 0.15f, 0.08f, 1.0f, 0.12f, 0.18f,
            emissive = tailEmissive, localOffsetX = -w * 0.32f, localOffsetY = upperBodyY, localOffsetZ = -l * 0.50f)
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.42f, 0.15f, 0.08f, 1.0f, 0.12f, 0.18f,
            emissive = tailEmissive, localOffsetX = w * 0.32f, localOffsetY = upperBodyY, localOffsetZ = -l * 0.50f)

        // 4 Wheels clearly protruding outside the narrow chassis core inside open wheel arches
        drawWheel(shader, vpMatrix, x, y, z, yawDeg, -wx, wheelR, wz, steerDeg, wheelR, wheelW, rr, rg, rb, tuning.rimStyle)
        drawWheel(shader, vpMatrix, x, y, z, yawDeg, wx, wheelR, wz, steerDeg, wheelR, wheelW, rr, rg, rb, tuning.rimStyle)
        drawWheel(shader, vpMatrix, x, y, z, yawDeg, -wx, wheelR, -wz, 0f, wheelR, wheelW, rr, rg, rb, tuning.rimStyle)
        drawWheel(shader, vpMatrix, x, y, z, yawDeg, wx, wheelR, -wz, 0f, wheelR, wheelW, rr, rg, rb, tuning.rimStyle)
    }

    fun drawCharacter(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        walkSpeedRatio: Float,
        config: CharacterConfig
    ) {
        val (skinR, skinG, skinB) = argbToRgb(config.skinToneArgb)
        val (hairR, hairG, hairB) = argbToRgb(config.hairColorArgb)
        val (jR, jG, jB) = argbToRgb(config.jacketPrimaryArgb)
        val (aR, aG, aB) = argbToRgb(config.jacketAccentArgb)
        val (pR, pG, pB) = argbToRgb(config.pantsColorArgb)
        val (sR, sG, sB) = argbToRgb(config.shoesColorArgb)

        val swing = sin(walkPhase) * 34f * walkSpeedRatio.coerceIn(0f, 1f)
        val bob = abs(sin(walkPhase)) * 0.05f * walkSpeedRatio.coerceIn(0f, 1f)

        // Legs + Shoes
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.21f, 0.72f, 0.22f, pR, pG, pB,
            localOffsetX = -0.14f, localOffsetY = 0.44f, pitchDeg = swing)
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.21f, 0.72f, 0.22f, pR, pG, pB,
            localOffsetX = 0.14f, localOffsetY = 0.44f, pitchDeg = -swing)

        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.22f, 0.14f, 0.30f, sR, sG, sB,
            localOffsetX = -0.14f, localOffsetY = 0.07f, localOffsetZ = 0.03f, pitchDeg = swing)
        drawBox(shader, vpMatrix, x, y, z, yawDeg, 0.22f, 0.14f, 0.30f, sR, sG, sB,
            localOffsetX = 0.14f, localOffsetY = 0.07f, localOffsetZ = 0.03f, pitchDeg = -swing)

        // Torso / Jacket
        val torsoW = when (config.jacketStyle) {
            JacketStyle.TACTICAL -> 0.56f
            JacketStyle.HOODIE -> 0.54f
            else -> 0.50f
        }
        drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, torsoW, 0.68f, 0.28f, jR, jG, jB,
            localOffsetY = 1.12f, specular = if (config.jacketStyle == JacketStyle.MOTO) 0.55f else 0.15f)
        // Jacket Accent (stripe / tie / tactical plate)
        drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.14f, 0.58f, 0.30f, aR, aG, aB,
            localOffsetY = 1.12f, emissive = if (config.jacketStyle == JacketStyle.MOTO) 0.12f else 0f)

        // Arms
        drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.17f, 0.64f, 0.18f, jR, jG, jB,
            localOffsetX = -(torsoW * 0.5f + 0.10f), localOffsetY = 1.10f, pitchDeg = -swing * 0.85f)
        drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.17f, 0.64f, 0.18f, jR, jG, jB,
            localOffsetX = (torsoW * 0.5f + 0.10f), localOffsetY = 1.10f, pitchDeg = swing * 0.85f)

        // Head
        drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.34f, 0.36f, 0.34f, skinR, skinG, skinB,
            localOffsetY = 1.66f)

        // Hair
        when (config.hairStyle) {
            HairStyle.FADE -> drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.36f, 0.13f, 0.36f, hairR, hairG, hairB, localOffsetY = 1.86f)
            HairStyle.POMPADOUR -> {
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.35f, 0.16f, 0.40f, hairR, hairG, hairB, localOffsetY = 1.88f, localOffsetZ = 0.04f)
            }
            HairStyle.MOHAWK -> drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.12f, 0.24f, 0.38f, hairR, hairG, hairB, localOffsetY = 1.92f)
            HairStyle.BUZZ -> drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.35f, 0.08f, 0.35f, hairR, hairG, hairB, localOffsetY = 1.84f)
            HairStyle.LONG -> {
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.38f, 0.14f, 0.38f, hairR, hairG, hairB, localOffsetY = 1.86f)
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.38f, 0.36f, 0.12f, hairR, hairG, hairB, localOffsetY = 1.64f, localOffsetZ = -0.14f)
            }
        }

        // Headgear
        when (config.headgear) {
            HeadgearStyle.CAP -> {
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.38f, 0.15f, 0.38f, aR, aG, aB, localOffsetY = 1.90f)
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.36f, 0.05f, 0.24f, aR, aG, aB, localOffsetY = 1.83f, localOffsetZ = 0.22f)
            }
            HeadgearStyle.BEANIE -> {
                drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.38f, 0.22f, 0.38f, aR, aG, aB, localOffsetY = 1.91f)
            }
            HeadgearStyle.NONE -> Unit
        }

        // Eyewear
        when (config.eyewear) {
            EyewearStyle.AVIATOR -> drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.30f, 0.09f, 0.06f, 0.06f, 0.08f, 0.12f,
                specular = 0.9f, localOffsetY = 1.68f, localOffsetZ = 0.17f)
            EyewearStyle.CYBER_VISOR -> drawBox(shader, vpMatrix, x, y + bob, z, yawDeg, 0.34f, 0.10f, 0.08f, 0.0f, 0.95f, 1.0f,
                emissive = 0.95f, localOffsetY = 1.68f, localOffsetZ = 0.17f)
            EyewearStyle.NONE -> Unit
        }
    }

    fun drawNpcPedestrian(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        x: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        shirtR: Float, shirtG: Float, shirtB: Float,
        isPoliceOfficer: Boolean = false
    ) {
        val swing = sin(walkPhase) * 26f
        val pantsR = if (isPoliceOfficer) 0.08f else 0.14f
        val pantsG = if (isPoliceOfficer) 0.15f else 0.16f
        val pantsB = if (isPoliceOfficer) 0.32f else 0.24f
        val skinR = 0.86f
        val skinG = 0.68f
        val skinB = 0.52f

        // Legs + Shoes
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.19f, 0.66f, 0.20f, pantsR, pantsG, pantsB, localOffsetX = -0.13f, localOffsetY = 0.41f, pitchDeg = swing)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.19f, 0.66f, 0.20f, pantsR, pantsG, pantsB, localOffsetX = 0.13f, localOffsetY = 0.41f, pitchDeg = -swing)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.20f, 0.12f, 0.26f, 0.10f, 0.10f, 0.12f, localOffsetX = -0.13f, localOffsetY = 0.06f, localOffsetZ = 0.02f, pitchDeg = swing)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.20f, 0.12f, 0.26f, 0.10f, 0.10f, 0.12f, localOffsetX = 0.13f, localOffsetY = 0.06f, localOffsetZ = 0.02f, pitchDeg = -swing)

        // Torso
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.46f, 0.66f, 0.25f, shirtR, shirtG, shirtB, localOffsetY = 1.07f)

        // Arms (sleeves + skin hands)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.15f, 0.46f, 0.16f, shirtR, shirtG, shirtB, localOffsetX = -0.32f, localOffsetY = 1.15f, pitchDeg = -swing * 0.85f)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.15f, 0.46f, 0.16f, shirtR, shirtG, shirtB, localOffsetX = 0.32f, localOffsetY = 1.15f, pitchDeg = swing * 0.85f)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.13f, 0.18f, 0.14f, skinR, skinG, skinB, localOffsetX = -0.32f, localOffsetY = 0.84f, pitchDeg = -swing * 0.85f)
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.13f, 0.18f, 0.14f, skinR, skinG, skinB, localOffsetX = 0.32f, localOffsetY = 0.84f, pitchDeg = swing * 0.85f)

        // Head
        drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.30f, 0.32f, 0.30f, skinR, skinG, skinB, localOffsetY = 1.58f)
        if (isPoliceOfficer) {
            drawBox(shader, vpMatrix, x, 0f, z, yawDeg, 0.34f, 0.13f, 0.35f, 0.08f, 0.20f, 0.52f, localOffsetY = 1.80f)
        }
    }

    fun drawMissionBeacon(
        shader: GlShaderProgram,
        vpMatrix: FloatArray,
        x: Float, z: Float,
        radius: Float,
        r: Float, g: Float, b: Float,
        pulse: Float
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 0.05f, z)
        val scaleR = radius * (0.90f + 0.12f * sin(pulse))
        Matrix.scaleM(modelMatrix, 0, scaleR, 16f, scaleR)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uOverrideColorLoc, r, g, b, 1f)
        GLES20.glUniform1f(shader.uEmissiveBoostLoc, 1.15f)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, 0f)
        GLES20.glUniform1f(shader.uAlphaLoc, 0.36f)
        unitBeacon.draw(shader)

        GLES20.glDisable(GLES20.GL_BLEND)
    }

    companion object {
        fun argbToRgb(argb: Long): Triple<Float, Float, Float> {
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            return Triple(r, g, b)
        }
    }
}
