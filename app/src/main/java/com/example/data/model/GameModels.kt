package com.example.data.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WeatherMode(val label: String) {
    SUNNY("Sunny"),
    RAINY("Rainy"),
    NIGHT("Night"),
    FOGGY("Foggy");

    companion object {
        fun fromRaw(raw: String?): WeatherMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUNNY
    }
}

enum class CameraMode(val label: String) {
    CHASE("Chase"),
    COCKPIT("Cockpit")
}

enum class ControlMode(val label: String) {
    BUTTONS("Buttons"),
    WHEEL("360° Wheel"),
    TILT("Tilt")
}

enum class TransmissionMode(val label: String) {
    AUTO("Auto"),
    MANUAL("Manual")
}

enum class GraphicsQuality(val label: String, val fogScale: Float, val drawDist: Float) {
    LOW("Low", 1.35f, 130f),
    MEDIUM("Medium", 1.0f, 185f),
    HIGH("High", 0.80f, 240f),
    ULTRA("Ultra", 0.65f, 310f)
}

enum class PaintFinish(val label: String, val specBoost: Float, val price: Int) {
    GLOSS("Gloss", 0.58f, 0),
    METALLIC("Metallic", 0.96f, 800),
    MATTE("Matte", 0.16f, 1200)
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINGLISH("hi-latn", "Hinglish"),
    HINDI("hi", "हिन्दी")
}

enum class GameMode {
    FREE_DRIVE,
    PARKING,
    MISSION
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsLimit: Int = 60,
    val resolutionScale: Float = 1.0f,
    val controlMode: ControlMode = ControlMode.BUTTONS,
    val steeringSensitivity: Float = 0.75f,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTO,
    val cameraDistance: Float = 6.8f,
    val invertCamera: Boolean = false,
    val musicVolume: Float = 0.65f,
    val engineVolume: Float = 0.85f,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val hasSeenIntro: Boolean = false
)

data class UserProfile(
    val driverId: String = "AX-84271",
    val displayName: String = "Ahxan Driver",
    val avatarIndex: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 25000,
    val distanceKm: Double = 0.0,
    val missionsCompleted: Int = 0,
    val selectedVehicleId: String = "scorpio_classic",
    val ownedVehicleIds: List<String> = listOf("scorpio_classic", "alto_800", "m5_gt_spec")
)

data class VehicleCustomization(
    val vehicleId: String = "scorpio_classic",
    val paintHex: String = "#1D2433",
    val finish: String = "METALLIC",
    val rimStyle: Int = 0,
    val interiorTrim: Int = 0,
    val plateText: String = "DL01AX007",
    val engineLv: Int = 1,
    val brakeLv: Int = 1,
    val handlingLv: Int = 1,
    val suspensionLv: Int = 1
)

data class MissionRecord(
    val missionId: String = "",
    val stars: Int = 1,
    val bestTimeSec: Double = 0.0,
    val rewardClaimed: Boolean = false,
    val rewardAmount: Int = 0,
    val completionsCount: Int = 1
)

enum class ScreenRoute {
    INTRO_PRESENTS,
    INTRO_TITLE,
    MAIN_MENU,
    PLAY_MENU,
    GAMEPLAY,
    GARAGE,
    CAR_COLLECTION,
    CAR_DETAIL,
    MISSIONS,
    MISSION_DETAIL,
    PROFILE,
    SETTINGS
}
