package com.example.engine

data class BoxObstacle(
    val x: Float,
    val z: Float,
    val halfW: Float,
    val halfD: Float,
    val height: Float,
    val colorHex: Int,
    val hasWindows: Boolean = false
)

data class TreeProp(val x: Float, val z: Float, val scale: Float)
data class LampProp(val x: Float, val z: Float, val yawDeg: Float)
data class ParkingBay(val x: Float, val z: Float, val w: Float, val d: Float, val headingDeg: Float)
data class Pedestrian(
    var x: Float,
    var z: Float,
    val axisX: Boolean,
    var dir: Float,
    val minC: Float,
    val maxC: Float,
    val speed: Float,
    val shirtHex: Int,
    val phaseOffset: Float
)

data class AiTrafficCar(
    var x: Float,
    var z: Float,
    var headingDeg: Float,
    var speed: Float,
    val targetSpeed: Float,
    val colorHex: Int,
    val style: Int, // 0=sedan, 1=suv, 2=city_bus, 3=auto_rickshaw
    val laneAxisX: Boolean,
    val direction: Float,
    val minCoord: Float,
    val maxCoord: Float
)

object WorldData {
    const val WORLD_HALF = 135f
    const val ROAD_HALF_WIDTH = 9.0f

    // Indian City Road Grid centers at -65, 0, +65 on both X and Z axes
    val roadCenters = listOf(-65f, 0f, 65f)

    // Grand Arch Gate landmark at (0, -25) spanning the North-South boulevard
    const val ARCH_X = 0f
    const val ARCH_Z = -26f

    // Fuel Station East Boulevard
    const val FUEL_X = 82f
    const val FUEL_Z = 18f

    // Flyover bridge along X = -65 over Z = 0
    const val FLYOVER_X = -65f

    val buildings: List<BoxObstacle> = buildList {
        val blockCenters = listOf(-98f, -32.5f, 32.5f, 98f)
        val palette = listOf(
            0xFFD9B89C.toInt(), // warm sandstone
            0xFFE8D8C3.toInt(), // cream stucco
            0xFFC86D51.toInt(), // terracotta
            0xFF5D768E.toInt(), // slate office
            0xFFD8A866.toInt(), // mustard ochre
            0xFF7B8E9B.toInt(), // modern glass
            0xFFE2CFC2.toInt(), // rose sandstone
            0xFF3E4C5E.toInt()  // dark corporate tower
        )
        var idx = 0
        for (bx in blockCenters) {
            for (bz in blockCenters) {
                // Keep clear of central Arch plaza and Fuel Station pad
                if (kotlin.math.abs(bx) < 40f && bz in -42f..36f) {
                    // Smaller boutique plaza buildings offset outward
                    val signX = if (bx < 0f) -1f else 1f
                    add(
                        BoxObstacle(
                            x = bx + signX * 7f,
                            z = bz,
                            halfW = 9f,
                            halfD = 12f,
                            height = 16f + (idx % 3) * 8f,
                            colorHex = palette[idx % palette.size],
                            hasWindows = true
                        )
                    )
                } else if (bx > 70f && bz in 0f..40f) {
                    // Fuel station shop behind pumps
                    add(
                        BoxObstacle(
                            x = 96f,
                            z = 22f,
                            halfW = 6f,
                            halfD = 11f,
                            height = 7.5f,
                            colorHex = 0xFFE5EAF0.toInt(),
                            hasWindows = true
                        )
                    )
                } else {
                    val h1 = 14f + (idx * 7 % 26)
                    val h2 = 10f + ((idx + 3) * 5 % 18)
                    add(
                        BoxObstacle(
                            x = bx - 8f, z = bz - 7f,
                            halfW = 8.5f, halfD = 9f,
                            height = h1,
                            colorHex = palette[idx % palette.size],
                            hasWindows = true
                        )
                    )
                    add(
                        BoxObstacle(
                            x = bx + 9f, z = bz + 8f,
                            halfW = 8f, halfD = 8f,
                            height = h2,
                            colorHex = palette[(idx + 2) % palette.size],
                            hasWindows = true
                        )
                    )
                }
                idx++
            }
        }

        // Arch Gate left & right pillars as real solid colliders
        add(BoxObstacle(ARCH_X - 11.2f, ARCH_Z, 2.5f, 3.2f, 22f, 0xFFD9B27F.toInt(), hasWindows = false))
        add(BoxObstacle(ARCH_X + 11.2f, ARCH_Z, 2.5f, 3.2f, 22f, 0xFFD9B27F.toInt(), hasWindows = false))
    }

    val trees: List<TreeProp> = buildList {
        for (rc in roadCenters) {
            var pos = -112f
            while (pos <= 112f) {
                val nearIntersection = roadCenters.any { kotlin.math.abs(pos - it) < 16f }
                val nearArch = rc == 0f && pos in -36f..-16f
                if (!nearIntersection && !nearArch) {
                    add(TreeProp(rc - 12.6f, pos, 0.9f + ((pos.toInt() + 200) % 5) * 0.08f))
                    add(TreeProp(rc + 12.6f, pos, 0.85f + ((pos.toInt() + 100) % 6) * 0.07f))
                }
                pos += 26f
            }
        }
    }

    val lamps: List<LampProp> = buildList {
        for (rc in roadCenters) {
            var pos = -100f
            while (pos <= 100f) {
                val nearIntersection = roadCenters.any { kotlin.math.abs(pos - it) < 14f }
                if (!nearIntersection) {
                    add(LampProp(rc - 10.6f, pos, 90f))
                    add(LampProp(rc + 10.6f, pos, 270f))
                }
                pos += 34f
            }
        }
    }

    val parkingBays: List<ParkingBay> = listOf(
        ParkingBay(16.5f, 20f, 3.8f, 6.2f, 90f),
        ParkingBay(-16.5f, -20f, 3.8f, 6.2f, 270f),
        ParkingBay(16.5f, -50f, 3.8f, 6.2f, 90f),
        ParkingBay(72f, 2f, 4.2f, 6.6f, 0f)
    )

    fun createInitialTraffic(): MutableList<AiTrafficCar> = mutableListOf(
        // North-South main avenue
        AiTrafficCar(4.2f, -90f, 0f, 9.5f, 10.5f, 0xFFECEFF4.toInt(), 0, false, 1f, -118f, 118f),
        AiTrafficCar(-4.2f, 85f, 180f, 8.8f, 9.5f, 0xFFE6B422.toInt(), 3, false, -1f, -118f, 118f),
        AiTrafficCar(4.2f, 20f, 0f, 7.6f, 8.2f, 0xFFD93025.toInt(), 2, false, 1f, -118f, 118f),
        // East avenue
        AiTrafficCar(69.2f, -75f, 0f, 10.5f, 11.5f, 0xFF1E56A0.toInt(), 1, false, 1f, -118f, 118f),
        AiTrafficCar(60.8f, 55f, 180f, 9.0f, 10.0f, 0xFF3F51B5.toInt(), 0, false, -1f, -118f, 118f),
        // West avenue
        AiTrafficCar(-60.8f, -40f, 0f, 9.8f, 10.5f, 0xFF4A5568.toInt(), 1, false, 1f, -118f, 118f),
        AiTrafficCar(-69.2f, 70f, 180f, 8.0f, 8.5f, 0xFF22C55E.toInt(), 3, false, -1f, -118f, 118f),
        // East-West cross avenues
        AiTrafficCar(-90f, -4.2f, 90f, 10.2f, 11.0f, 0xFFB08968.toInt(), 0, true, 1f, -118f, 118f),
        AiTrafficCar(80f, 4.2f, 270f, 8.5f, 9.2f, 0xFFF59E0B.toInt(), 2, true, -1f, -118f, 118f),
        AiTrafficCar(-50f, 60.8f, 90f, 10.0f, 10.8f, 0xFFECEFF4.toInt(), 1, true, 1f, -118f, 118f),
        AiTrafficCar(40f, -69.2f, 270f, 9.4f, 10.2f, 0xFFD93025.toInt(), 0, true, -1f, -118f, 118f)
    )

    fun createInitialPedestrians(): List<Pedestrian> = listOf(
        Pedestrian(10.8f, 46f, false, -1f, -20f, 95f, 1.35f, 0xFF2563EB.toInt(), 0.2f),
        Pedestrian(11.1f, 12f, false, 1f, -20f, 95f, 1.25f, 0xFFEA580C.toInt(), 1.6f),
        Pedestrian(-10.8f, 32f, false, 1f, -20f, 95f, 1.40f, 0xFF16A34A.toInt(), 2.9f),
        Pedestrian(-11.0f, -45f, false, -1f, -100f, -32f, 1.30f, 0xFFDC2626.toInt(), 0.8f),
        Pedestrian(10.8f, -58f, false, 1f, -100f, -32f, 1.20f, 0xFF9333EA.toInt(), 3.7f),
        Pedestrian(24f, 10.9f, true, 1f, 14f, 52f, 1.32f, 0xFFF59E0B.toInt(), 1.1f),
        Pedestrian(-28f, -10.9f, true, -1f, -52f, -14f, 1.28f, 0xFF0891B2.toInt(), 4.2f),
        Pedestrian(54.2f, 28f, false, -1f, 14f, 56f, 1.22f, 0xFFE11D48.toInt(), 2.1f)
    )
}
