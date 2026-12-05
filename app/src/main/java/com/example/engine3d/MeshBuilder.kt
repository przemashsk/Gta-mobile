package com.example.engine3d

import kotlin.math.cos
import kotlin.math.sin

class MeshBuilder(initialCapacityFloats: Int = 8192) {
    private var data = FloatArray(initialCapacityFloats)
    private var size = 0

    private fun ensure(needed: Int) {
        if (size + needed > data.size) {
            data = data.copyOf(maxOf(data.size * 2, size + needed))
        }
    }

    private fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        ensure(9)
        data[size++] = x
        data[size++] = y
        data[size++] = z
        data[size++] = nx
        data[size++] = ny
        data[size++] = nz
        data[size++] = r
        data[size++] = g
        data[size++] = b
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        pushVertex(x0, y0, z0, nx, ny, nz, r, g, b)
        pushVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b)

        pushVertex(x0, y0, z0, nx, ny, nz, r, g, b)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        pushVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, r, g, b)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r * 0.6f, g * 0.6f, b * 0.6f)
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r * 0.94f, g * 0.94f, b * 0.94f)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r * 0.90f, g * 0.90f, b * 0.90f)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r * 0.84f, g * 0.84f, b * 0.84f)
    }

    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int = 12,
        r: Float, g: Float, b: Float
    ) {
        val hx = width * 0.5f
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val ny0 = cos(a0); val nz0 = sin(a0)
            val ny1 = cos(a1); val nz1 = sin(a1)
            val y0 = cy + ny0 * radius; val z0 = cz + nz0 * radius
            val y1 = cy + ny1 * radius; val z1 = cz + nz1 * radius

            // Side tread (outward CCW normal)
            addQuad(
                cx - hx, y0, z0,
                cx - hx, y1, z1,
                cx + hx, y1, z1,
                cx + hx, y0, z0,
                0f, (ny0 + ny1) * 0.5f, (nz0 + nz1) * 0.5f,
                r * 0.72f, g * 0.72f, b * 0.72f
            )
            // Right cap (+X outward)
            pushVertex(cx + hx, cy, cz, 1f, 0f, 0f, r, g, b)
            pushVertex(cx + hx, y0, z0, 1f, 0f, 0f, r, g, b)
            pushVertex(cx + hx, y1, z1, 1f, 0f, 0f, r, g, b)
            // Left cap (-X outward)
            pushVertex(cx - hx, cy, cz, -1f, 0f, 0f, r, g, b)
            pushVertex(cx - hx, y1, z1, -1f, 0f, 0f, r, g, b)
            pushVertex(cx - hx, y0, z0, -1f, 0f, 0f, r, g, b)
        }
    }

    fun addVerticalCylinder(
        cx: Float, yBottom: Float, cz: Float,
        radius: Float, height: Float, segments: Int = 12,
        r: Float, g: Float, b: Float
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        val yTop = yBottom + height
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)
            val x0 = cx + nx0 * radius; val z0 = cz + nz0 * radius
            val x1 = cx + nx1 * radius; val z1 = cz + nz1 * radius
            addQuad(
                x0, yBottom, z0,
                x1, yBottom, z1,
                x1, yTop, z1,
                x0, yTop, z0,
                (nx0 + nx1) * 0.5f, 0f, (nz0 + nz1) * 0.5f,
                r, g, b
            )
        }
    }

    fun buildFloatArray(): FloatArray = data.copyOf(size)
}
