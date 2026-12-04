package com.example.engine3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class GlShaderProgram {
    var programId: Int = 0
        private set

    var aPositionLoc: Int = -1
    var aNormalLoc: Int = -1
    var aColorLoc: Int = -1

    var uMvpMatrixLoc: Int = -1
    var uModelMatrixLoc: Int = -1
    var uLightDirLoc: Int = -1
    var uLightColorLoc: Int = -1
    var uAmbientColorLoc: Int = -1
    var uFogColorLoc: Int = -1
    var uFogDensityLoc: Int = -1
    var uCameraPosLoc: Int = -1
    var uOverrideColorLoc: Int = -1
    var uEmissiveBoostLoc: Int = -1
    var uSpecularStrengthLoc: Int = -1
    var uAlphaLoc: Int = -1

    fun init() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
        uLightColorLoc = GLES20.glGetUniformLocation(programId, "uLightColor")
        uAmbientColorLoc = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uOverrideColorLoc = GLES20.glGetUniformLocation(programId, "uOverrideColor")
        uEmissiveBoostLoc = GLES20.glGetUniformLocation(programId, "uEmissiveBoost")
        uSpecularStrengthLoc = GLES20.glGetUniformLocation(programId, "uSpecularStrength")
        uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec4 uOverrideColor;
            uniform float uEmissiveBoost;
            uniform float uSpecularStrength;
            uniform float uAlpha;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            void main() {
                vec3 baseColor = mix(vColor, uOverrideColor.rgb, uOverrideColor.a);
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                float diff = max(dot(n, l), 0.0);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfDir = normalize(l + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 28.0) * uSpecularStrength;
                vec3 lit = baseColor * (uAmbientColor + uLightColor * diff) + uLightColor * spec * 0.55;
                lit += baseColor * uEmissiveBoost;
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 2.0));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalColor = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """
    }
}

class GpuMesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / STRIDE_FLOATS
    private var vboId: Int = 0

    init {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        val bb: ByteBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
        val fb: FloatBuffer = bb.asFloatBuffer()
        fb.put(vertices)
        fb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertices.size * 4,
            fb,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(shader: GlShaderProgram) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)

        GLES20.glEnableVertexAttribArray(shader.aPositionLoc)
        GLES20.glVertexAttribPointer(
            shader.aPositionLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0
        )

        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
        GLES20.glVertexAttribPointer(
            shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 3 * 4
        )

        GLES20.glEnableVertexAttribArray(shader.aColorLoc)
        GLES20.glVertexAttribPointer(
            shader.aColorLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 6 * 4
        )

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    companion object {
        const val STRIDE_FLOATS = 9
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }
}
