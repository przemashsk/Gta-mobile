package com.example.engine3d

import kotlin.math.abs
import kotlin.random.Random

data class BuildingCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val height: Float
)

data class CityWorldData(
    val opaqueVertices: FloatArray,
    val nightGlowVertices: FloatArray,
    val colliders: List<BuildingCollider>,
    val worldHalfSize: Float
)

object CityWorldBuilder {
    const val BLOCK_PITCH = 72f
    const val ROAD_WIDTH = 18f
    const val WORLD_HALF = 230f

    val GARAGE_POS = -72f to -72f
    val PRECINCT_POS = 72f to -72f

    // Road centerlines run at -144, -72, 0, 72, 144, plus outer ring at -216, 216
    val ROAD_LINES = floatArrayOf(-216f, -144f, -72f, 0f, 72f, 144f, 216f)

    fun build(): CityWorldData {
        val opaque = MeshBuilder(65536)
        val glow = MeshBuilder(32768)
        val colliders = mutableListOf<BuildingCollider>()

        // 1. Coastal Ocean Water surrounding the island city
        opaque.addQuad(
            -550f, -0.35f, 550f,
            550f, -0.35f, 550f,
            550f, -0.35f, -550f,
            -550f, -0.35f, -550f,
            0f, 1f, 0f,
            0.05f, 0.22f, 0.36f
        )

        // 2. Concrete Seawall Island Base
        opaque.addBox(0f, -0.15f, 0f, 466f, 0.30f, 466f, 0.14f, 0.15f, 0.19f)

        // 3. Asphalt Road Surface across entire city deck
        opaque.addQuad(
            -226f, 0.01f, 226f,
            226f, 0.01f, 226f,
            226f, 0.01f, -226f,
            -226f, 0.01f, -226f,
            0f, 1f, 0f,
            0.13f, 0.14f, 0.17f
        )

        // 4. Road Center Dashed Lines & Crosswalk Stripes
        for (line in ROAD_LINES) {
            var pos = -210f
            while (pos <= 210f) {
                // Skip intersection centers
                val nearCross = ROAD_LINES.any { abs(pos - it) < 10f }
                if (!nearCross) {
                    // Horizontal road dashes (along X at Z = line)
                    opaque.addQuad(
                        pos - 2.2f, 0.025f, line + 0.2f,
                        pos + 2.2f, 0.025f, line + 0.2f,
                        pos + 2.2f, 0.025f, line - 0.2f,
                        pos - 2.2f, 0.025f, line - 0.2f,
                        0f, 1f, 0f,
                        0.92f, 0.78f, 0.24f
                    )
                    // Vertical road dashes (along Z at X = line)
                    opaque.addQuad(
                        line - 0.2f, 0.025f, pos + 2.2f,
                        line + 0.2f, 0.025f, pos + 2.2f,
                        line + 0.2f, 0.025f, pos - 2.2f,
                        line - 0.2f, 0.025f, pos - 2.2f,
                        0f, 1f, 0f,
                        0.92f, 0.78f, 0.24f
                    )
                }
                pos += 9f
            }
        }

        // 5. Build 6x6 City Blocks between road lines (-180, -108, -36, 36, 108, 180)
        val blockCenters = floatArrayOf(-180f, -108f, -36f, 36f, 108f, 180f)
        val rng = Random(2026)
        val blockSize = BLOCK_PITCH - ROAD_WIDTH // 54f

        for (bxIdx in blockCenters.indices) {
            for (bzIdx in blockCenters.indices) {
                val bx = blockCenters[bxIdx]
                val bz = blockCenters[bzIdx]

                // Raised Sidewalk Pad
                val isPark = (bxIdx == 3 && bzIdx == 2) || (bxIdx == 1 && bzIdx == 4)
                val sideR = if (isPark) 0.16f else 0.30f
                val sideG = if (isPark) 0.42f else 0.31f
                val sideB = if (isPark) 0.24f else 0.36f
                opaque.addBox(bx, 0.10f, bz, blockSize, 0.20f, blockSize, sideR, sideG, sideB)

                // Streetlights on corners of each block
                addStreetLight(opaque, glow, bx - 24f, bz - 24f)
                addStreetLight(opaque, glow, bx + 24f, bz + 24f)

                if (isPark) {
                    // Central Plaza / Palm Park (drive-through friendly!)
                    addPalmTree(opaque, bx - 16f, bz - 16f)
                    addPalmTree(opaque, bx + 16f, bz - 16f)
                    addPalmTree(opaque, bx - 16f, bz + 16f)
                    addPalmTree(opaque, bx + 16f, bz + 16f)
                    // Plaza fountain base
                    opaque.addBox(bx, 0.55f, bz, 9f, 0.7f, 9f, 0.75f, 0.78f, 0.84f)
                    glow.addBox(bx, 0.95f, bz, 6.5f, 0.15f, 6.5f, 0.0f, 0.92f, 1.0f)
                    colliders.add(BuildingCollider(bx - 4.5f, bx + 4.5f, bz - 4.5f, bz + 4.5f, 1f))
                } else if (bxIdx == 1 && bzIdx == 1) {
                    // Special Block: Pay & Spray / Warsztat Garage near (-72, -72)
                    addGarageBlock(opaque, glow, colliders, bx, bz)
                } else if (bxIdx == 4 && bzIdx == 1) {
                    // Special Block: Police Precinct near (72, -72)
                    addPrecinctBlock(opaque, glow, colliders, bx, bz)
                } else {
                    // Populate each block with 2-4 skyscrapers / neon buildings
                    populateDistrictBlock(opaque, glow, colliders, bx, bz, bxIdx, bzIdx, rng)
                }
            }
        }

        // Coastal Boulevard Palms along the West & South seawall
        var p = -200f
        while (p <= 200f) {
            if (ROAD_LINES.none { abs(p - it) < 12f }) {
                addPalmTree(opaque, -226f, p)
                addPalmTree(opaque, p, 226f)
            }
            p += 32f
        }

        return CityWorldData(
            opaqueVertices = opaque.buildFloatArray(),
            nightGlowVertices = glow.buildFloatArray(),
            colliders = colliders,
            worldHalfSize = WORLD_HALF
        )
    }

    private fun addStreetLight(opaque: MeshBuilder, glow: MeshBuilder, x: Float, z: Float) {
        opaque.addBox(x, 3.2f, z, 0.35f, 6.4f, 0.35f, 0.25f, 0.28f, 0.35f)
        glow.addBox(x, 6.3f, z, 0.9f, 0.3f, 0.9f, 1.0f, 0.85f, 0.55f)
    }

    private fun addPalmTree(opaque: MeshBuilder, x: Float, z: Float) {
        opaque.addBox(x, 3.4f, z, 0.6f, 6.8f, 0.6f, 0.45f, 0.32f, 0.22f)
        opaque.addBox(x, 6.9f, z, 3.8f, 0.6f, 1.1f, 0.14f, 0.62f, 0.32f)
        opaque.addBox(x, 6.9f, z, 1.1f, 0.6f, 3.8f, 0.14f, 0.62f, 0.32f)
        opaque.addBox(x, 7.35f, z, 2.4f, 0.5f, 2.4f, 0.20f, 0.72f, 0.38f)
    }

    private fun addGarageBlock(
        opaque: MeshBuilder,
        glow: MeshBuilder,
        colliders: MutableList<BuildingCollider>,
        bx: Float,
        bz: Float
    ) {
        // Main Garage Hall on North side of block
        addBuildingWithWindows(
            opaque, glow, colliders,
            cx = bx, cz = bz - 9f, w = 36f, d = 22f, h = 11f,
            r = 0.22f, g = 0.25f, b = 0.32f,
            neonR = 0.0f, neonG = 0.94f, neonB = 1.0f
        )
        // Drive-in Neon Archway
        glow.addBox(bx, 4.5f, bz + 14f, 14f, 0.6f, 1.2f, 0.0f, 0.95f, 1.0f)
        opaque.addBox(bx - 7f, 2.3f, bz + 14f, 1.2f, 4.6f, 1.2f, 0.2f, 0.22f, 0.28f)
        opaque.addBox(bx + 7f, 2.3f, bz + 14f, 1.2f, 4.6f, 1.2f, 0.2f, 0.22f, 0.28f)
    }

    private fun addPrecinctBlock(
        opaque: MeshBuilder,
        glow: MeshBuilder,
        colliders: MutableList<BuildingCollider>,
        bx: Float,
        bz: Float
    ) {
        addBuildingWithWindows(
            opaque, glow, colliders,
            cx = bx, cz = bz, w = 34f, d = 30f, h = 18f,
            r = 0.20f, g = 0.25f, b = 0.38f,
            neonR = 0.18f, neonG = 0.52f, neonB = 1.0f
        )
        // Helipad circle on roof
        glow.addBox(bx, 18.2f, bz, 12f, 0.2f, 12f, 0.16f, 0.55f, 1.0f)
    }

    private fun populateDistrictBlock(
        opaque: MeshBuilder,
        glow: MeshBuilder,
        colliders: MutableList<BuildingCollider>,
        bx: Float,
        bz: Float,
        bxIdx: Int,
        bzIdx: Int,
        rng: Random
    ) {
        val isDowntown = bxIdx in 2..3 && bzIdx in 2..3
        val isIndustrial = bxIdx == 0 || bzIdx == 0
        val offsets = listOf(
            -12f to -12f,
            12f to -12f,
            -12f to 12f,
            12f to 12f
        )
        for ((ox, oz) in offsets) {
            val w = 18f + rng.nextFloat() * 4f
            val d = 18f + rng.nextFloat() * 4f
            val h = when {
                isDowntown -> 24f + rng.nextFloat() * 32f
                isIndustrial -> 9f + rng.nextFloat() * 10f
                else -> 14f + rng.nextFloat() * 20f
            }
            val palette = rng.nextInt(4)
            val (r, g, b) = when (palette) {
                0 -> Triple(0.26f, 0.29f, 0.38f)
                1 -> Triple(0.32f, 0.26f, 0.36f)
                2 -> Triple(0.22f, 0.30f, 0.35f)
                else -> Triple(0.35f, 0.33f, 0.38f)
            }
            val (nr, ng, nb) = when (rng.nextInt(3)) {
                0 -> Triple(0.0f, 0.92f, 1.0f)
                1 -> Triple(1.0f, 0.20f, 0.58f)
                else -> Triple(1.0f, 0.78f, 0.20f)
            }
            addBuildingWithWindows(
                opaque, glow, colliders,
                cx = bx + ox, cz = bz + oz, w = w, d = d, h = h,
                r = r, g = g, b = b,
                neonR = nr, neonG = ng, neonB = nb
            )
        }
    }

    private fun addBuildingWithWindows(
        opaque: MeshBuilder,
        glow: MeshBuilder,
        colliders: MutableList<BuildingCollider>,
        cx: Float, cz: Float,
        w: Float, d: Float, h: Float,
        r: Float, g: Float, b: Float,
        neonR: Float, neonG: Float, neonB: Float
    ) {
        opaque.addBox(cx, h * 0.5f + 0.2f, cz, w, h, d, r, g, b)
        // Stepped roof cap
        opaque.addBox(cx, h + 1.2f, cz, w * 0.68f, 2.0f, d * 0.68f, r * 0.85f, g * 0.85f, b * 0.85f)
        // Neon roof rim band
        glow.addBox(cx, h - 0.4f, cz, w + 0.25f, 0.45f, d + 0.25f, neonR, neonG, neonB)

        // Glowing window bands every 5 meters
        var wy = 4.5f
        while (wy < h - 2.2f) {
            glow.addBox(cx, wy, cz, w + 0.12f, 1.1f, d * 0.75f, 0.95f, 0.88f, 0.65f)
            glow.addBox(cx, wy, cz, w * 0.75f, 1.1f, d + 0.12f, 0.95f, 0.88f, 0.65f)
            wy += 5.0f
        }

        colliders.add(
            BuildingCollider(
                minX = cx - w * 0.5f,
                maxX = cx + w * 0.5f,
                minZ = cz - d * 0.5f,
                maxZ = cz + d * 0.5f,
                height = h
            )
        )
    }
}
