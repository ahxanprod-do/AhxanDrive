package com.example.data.model

enum class MissionType(val label: String) {
    DISTANCE("City Distance"),
    PARKING("Precision Parking"),
    DELIVERY("Express Delivery"),
    TIME_TRIAL("Time Trial"),
    CHECKPOINT("Checkpoint Route"),
    SAFE_DRIVING("Safe Driving"),
    DAILY("Daily Challenge")
}

data class MissionCheckpoint(
    val x: Float,
    val z: Float,
    val radius: Float = 8.5f
)

data class MissionSpec(
    val id: String,
    val title: String,
    val description: String,
    val type: MissionType,
    val difficulty: String,
    val weather: WeatherMode,
    val rewardCoins: Int,
    val rewardXp: Int,
    val timeLimitSec: Int, // 0 = no limit
    val targetDistanceM: Float = 0f,
    val spawnX: Float = 0f,
    val spawnZ: Float = 40f,
    val spawnHeadingDeg: Float = 180f, // facing North (-Z toward Arch Gate)
    val checkpoints: List<MissionCheckpoint> = emptyList(),
    val parkingBayX: Float = 0f,
    val parkingBayZ: Float = 0f,
    val parkingBayHeadingDeg: Float = 0f,
    val maxHitsAllowed: Int = 3
)

object MissionCatalog {
    val all: List<MissionSpec> = listOf(
        MissionSpec(
            id = "city_drive_1",
            title = "Arch Gate Cruise",
            description = "Drive 0.8 km across the Grand Arch Boulevard and outer ring.",
            type = MissionType.DISTANCE,
            difficulty = "Easy",
            weather = WeatherMode.SUNNY,
            rewardCoins = 2000,
            rewardXp = 220,
            timeLimitSec = 0,
            targetDistanceM = 800f,
            spawnX = 4.5f, spawnZ = 78f, spawnHeadingDeg = 180f
        ),
        MissionSpec(
            id = "parking_bay_1",
            title = "Market Bay Parking",
            description = "Guide your vehicle smoothly into the glowing yellow parking bay without bumps.",
            type = MissionType.PARKING,
            difficulty = "Easy",
            weather = WeatherMode.SUNNY,
            rewardCoins = 2500,
            rewardXp = 260,
            timeLimitSec = 75,
            spawnX = 4.5f, spawnZ = 52f, spawnHeadingDeg = 180f,
            parkingBayX = 16.5f, parkingBayZ = 20f, parkingBayHeadingDeg = 90f,
            maxHitsAllowed = 2
        ),
        MissionSpec(
            id = "checkpoint_loop_1",
            title = "Capital Ring Checkpoints",
            description = "Pass through all 5 golden route beacons around the city avenues.",
            type = MissionType.CHECKPOINT,
            difficulty = "Medium",
            weather = WeatherMode.SUNNY,
            rewardCoins = 3200,
            rewardXp = 340,
            timeLimitSec = 110,
            spawnX = 4.5f, spawnZ = 70f, spawnHeadingDeg = 180f,
            checkpoints = listOf(
                MissionCheckpoint(4.5f, 15f),
                MissionCheckpoint(4.5f, -55f),
                MissionCheckpoint(65f, -60f),
                MissionCheckpoint(65f, 30f),
                MissionCheckpoint(4.5f, 60f)
            )
        ),
        MissionSpec(
            id = "delivery_rain_1",
            title = "Monsoon Express Drop",
            description = "Deliver urgent cargo from South Avenue to the East Fuel Station in rain.",
            type = MissionType.DELIVERY,
            difficulty = "Medium",
            weather = WeatherMode.RAINY,
            rewardCoins = 4000,
            rewardXp = 420,
            timeLimitSec = 95,
            spawnX = -65f, spawnZ = 65f, spawnHeadingDeg = 90f,
            checkpoints = listOf(
                MissionCheckpoint(0f, 65f),
                MissionCheckpoint(65f, 65f),
                MissionCheckpoint(72f, 2f, radius = 9.5f)
            )
        ),
        MissionSpec(
            id = "time_trial_night_1",
            title = "Midnight Flyover Sprint",
            description = "Beat the clock along the lit night avenues and past the triumphal arch.",
            type = MissionType.TIME_TRIAL,
            difficulty = "Hard",
            weather = WeatherMode.NIGHT,
            rewardCoins = 5000,
            rewardXp = 520,
            timeLimitSec = 70,
            spawnX = 4.5f, spawnZ = 90f, spawnHeadingDeg = 180f,
            checkpoints = listOf(
                MissionCheckpoint(4.5f, 0f),
                MissionCheckpoint(4.5f, -75f),
                MissionCheckpoint(-65f, -65f),
                MissionCheckpoint(-65f, 65f)
            )
        ),
        MissionSpec(
            id = "safe_drive_fog_1",
            title = "Safe Misty Commute",
            description = "Drive 0.65 km through morning fog with zero collisions.",
            type = MissionType.SAFE_DRIVING,
            difficulty = "Medium",
            weather = WeatherMode.FOGGY,
            rewardCoins = 3800,
            rewardXp = 380,
            timeLimitSec = 0,
            targetDistanceM = 650f,
            spawnX = -4.5f, spawnZ = -85f, spawnHeadingDeg = 0f,
            maxHitsAllowed = 1
        ),
        MissionSpec(
            id = "parking_night_2",
            title = "Night Plaza Reverse Bay",
            description = "Park cleanly inside the lit North Plaza bay under night lamps.",
            type = MissionType.PARKING,
            difficulty = "Hard",
            weather = WeatherMode.NIGHT,
            rewardCoins = 4200,
            rewardXp = 450,
            timeLimitSec = 85,
            spawnX = -4.5f, spawnZ = -48f, spawnHeadingDeg = 0f,
            parkingBayX = -16.5f, parkingBayZ = -20f, parkingBayHeadingDeg = 270f,
            maxHitsAllowed = 2
        ),
        MissionSpec(
            id = "daily_cruise_1",
            title = "Daily City Tour",
            description = "Hit 4 scenic landmarks around Ahxan City for your daily bonus.",
            type = MissionType.DAILY,
            difficulty = "Easy",
            weather = WeatherMode.SUNNY,
            rewardCoins = 2800,
            rewardXp = 300,
            timeLimitSec = 140,
            spawnX = 4.5f, spawnZ = 65f, spawnHeadingDeg = 180f,
            checkpoints = listOf(
                MissionCheckpoint(0f, 0f, radius = 10f),
                MissionCheckpoint(65f, 0f),
                MissionCheckpoint(0f, -65f),
                MissionCheckpoint(-65f, 0f)
            )
        )
    )

    fun byId(id: String): MissionSpec = all.firstOrNull { it.id == id } ?: all.first()
}
