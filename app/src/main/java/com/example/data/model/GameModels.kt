package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
    WHEEL("Wheel"),
    TILT("Tilt")
}

enum class TransmissionMode(val label: String) {
    AUTO("Auto"),
    MANUAL("Manual")
}

enum class GraphicsQuality(val label: String, val fogScale: Float, val drawDist: Float) {
    LOW("Low", 1.35f, 120f),
    MEDIUM("Medium", 1.0f, 175f),
    HIGH("High", 0.85f, 230f),
    ULTRA("Ultra", 0.72f, 290f)
}

enum class PaintFinish(val label: String, val specBoost: Float, val price: Int) {
    GLOSS("Gloss", 0.55f, 0),
    METALLIC("Metallic", 0.95f, 800),
    MATTE("Matte", 0.14f, 1200)
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINGLISH("hi-latn", "Hinglish"),
    HINDI("hi", "हिन्दी")
}

enum class GameMode {
    FREE_DRIVE,
    PARKING,
    MISSION,
    MULTIPLAYER
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsLimit: Int = 60,
    val resolutionScale: Float = 1.0f,
    val controlMode: ControlMode = ControlMode.BUTTONS,
    val steeringSensitivity: Float = 0.75f,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTO,
    val cameraDistance: Float = 7.2f,
    val invertCamera: Boolean = false,
    val musicVolume: Float = 0.65f,
    val engineVolume: Float = 0.80f,
    val sfxVolume: Float = 0.80f,
    val vibrationEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val hasSeenIntro: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Driver",
    val avatarIndex: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 15000,
    val distanceKm: Double = 0.0,
    val missionsCompleted: Int = 0,
    val selectedVehicleId: String = "scorpio_classic",
    val ownedVehicleIds: List<String> = listOf("scorpio_classic", "alto_800"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VehicleCustomization(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "scorpio_classic",
    val paintHex: String = "#1D2433",
    val finish: String = "METALLIC",
    val rimStyle: Int = 0,
    val interiorTrim: Int = 0,
    val plateText: String = "DL01AX007",
    val engineLv: Int = 1,
    val brakeLv: Int = 1,
    val handlingLv: Int = 1,
    val suspensionLv: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missionId: String = "",
    val stars: Int = 1,
    val bestTimeSec: Double = 0.0,
    val rewardClaimed: Boolean = false,
    val rewardAmount: Int = 0,
    val completionsCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val visibility: String = "PUBLIC",
    val status: String = "WAITING",
    val weather: String = "SUNNY",
    val maxPlayers: Int = 8,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayerState(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val roomCode: String = "",
    val memberUids: List<String> = emptyList(),
    val displayName: String = "Driver",
    val vehicleId: String = "scorpio_classic",
    val paintHex: String = "#1D2433",
    val plateText: String = "DL01AX007",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
    val heading: Double = 0.0,
    val speed: Double = 0.0,
    val steer: Double = 0.0,
    val lightsOn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ScreenRoute {
    INTRO_PRESENTS,
    INTRO_TITLE,
    AUTH,
    MAIN_MENU,
    PLAY_MENU,
    GAMEPLAY,
    GARAGE,
    CAR_COLLECTION,
    CAR_DETAIL,
    MISSIONS,
    MISSION_DETAIL,
    MULTIPLAYER_MENU,
    CREATE_ROOM,
    JOIN_ROOM,
    ROOM_LIST,
    ROOM_LOBBY,
    PROFILE,
    SETTINGS
}
