package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GameSettings
import com.example.data.model.MissionRecord
import com.example.data.model.MultiplayerRoom
import com.example.data.model.RoomPlayerState
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.WeatherMode
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.GameRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    private val settingsRepository: SettingsRepository,
    val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", fe ?: error)
            emit(UiState.Error((fe ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customizations: StateFlow<Map<String, VehicleCustomization>> =
        repository.observeCustomizations(currentUserId)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing customizations", fe ?: error)
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val missionRecords: StateFlow<Map<String, MissionRecord>> =
        repository.observeMissionRecords(currentUserId)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing missions", fe ?: error)
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val publicRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> =
        repository.observePublicRooms()
            .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing public rooms", fe ?: error)
                emit(UiState.Error((fe ?: error).message ?: "Failed to load rooms"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val currentRoom: StateFlow<MultiplayerRoom?> = _activeRoomCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(code).catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing room", fe ?: error)
                emit(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomPlayers: StateFlow<List<RoomPlayerState>> = _activeRoomCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomPlayers(code, currentUserId).catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing room players", fe ?: error)
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
                .onFailure { _toastMessage.value = "Could not sync profile: ${it.localizedMessage}" }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun currentProfileOrDefault(): UserProfile =
        (profileState.value as? UiState.Success)?.data
            ?: UserProfile(id = currentUserId, userId = currentUserId)

    fun currentCustomizationFor(vehicleId: String): VehicleCustomization {
        val spec = VehicleCatalog.byId(vehicleId)
        return customizations.value[vehicleId]
            ?: VehicleCustomization(
                userId = currentUserId,
                vehicleId = vehicleId,
                paintHex = spec.defaultPaintHex
            )
    }

    fun saveSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            settingsRepository.saveSettings(newSettings)
            _toastMessage.value = "Settings saved"
        }
    }

    fun markIntroSeen() {
        viewModelScope.launch { settingsRepository.markIntroSeen() }
    }

    fun updateProfile(displayName: String, avatarIndex: Int) {
        viewModelScope.launch {
            repository.updateProfileIdentity(displayName, avatarIndex)
                .onSuccess { _toastMessage.value = "Profile updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun selectVehicle(vehicleId: String) {
        viewModelScope.launch {
            repository.selectVehicle(vehicleId)
                .onSuccess { _toastMessage.value = "${VehicleCatalog.byId(vehicleId).name} selected" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Selection failed" }
        }
    }

    fun purchaseVehicle(vehicleId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.purchaseVehicle(vehicleId)
                .onSuccess {
                    _toastMessage.value = "${VehicleCatalog.byId(vehicleId).name} unlocked!"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Purchase failed" }
        }
    }

    fun saveCustomization(
        vehicleId: String,
        paintHex: String,
        finish: String,
        rimStyle: Int,
        interiorTrim: Int,
        plateText: String,
        engineLv: Int,
        brakeLv: Int,
        handlingLv: Int,
        suspensionLv: Int,
        totalCost: Int,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveCustomization(
                vehicleId, paintHex, finish, rimStyle, interiorTrim, plateText,
                engineLv, brakeLv, handlingLv, suspensionLv, totalCost
            ).onSuccess {
                _toastMessage.value = if (totalCost > 0) "Customization applied (-$totalCost coins)" else "Customization saved"
                onSaved()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save customization"
            }
        }
    }

    fun completeMission(
        missionId: String,
        stars: Int,
        timeSec: Double,
        rewardCoins: Int,
        rewardXp: Int,
        onResult: (Int) -> Unit
    ) {
        viewModelScope.launch {
            repository.completeMissionAndClaimReward(missionId, stars, timeSec, rewardCoins, rewardXp)
                .onSuccess { granted -> onResult(granted) }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Reward validation failed"
                    onResult(0)
                }
        }
    }

    fun addDistanceKm(deltaKm: Double) {
        if (deltaKm < 0.01) return
        viewModelScope.launch { repository.addDistanceKm(deltaKm) }
    }

    fun createRoom(
        isPublic: Boolean,
        maxPlayers: Int,
        weather: WeatherMode,
        onCreated: (String) -> Unit
    ) {
        val prof = currentProfileOrDefault()
        val cust = currentCustomizationFor(prof.selectedVehicleId)
        viewModelScope.launch {
            repository.createRoom(
                hostName = prof.displayName,
                isPublic = isPublic,
                maxPlayers = maxPlayers,
                weather = weather,
                vehicleId = prof.selectedVehicleId,
                paintHex = cust.paintHex,
                plateText = cust.plateText
            ).onSuccess { code ->
                _activeRoomCode.value = code
                onCreated(code)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not create room"
            }
        }
    }

    fun joinRoom(rawCode: String, onJoined: (String) -> Unit) {
        val prof = currentProfileOrDefault()
        val cust = currentCustomizationFor(prof.selectedVehicleId)
        viewModelScope.launch {
            repository.joinRoom(
                rawCode = rawCode,
                displayName = prof.displayName,
                vehicleId = prof.selectedVehicleId,
                paintHex = cust.paintHex,
                plateText = cust.plateText
            ).onSuccess { code ->
                _activeRoomCode.value = code
                onJoined(code)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Unable to join room"
            }
        }
    }

    fun startRoomRace(roomCode: String) {
        viewModelScope.launch {
            repository.startRoomRace(roomCode)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not start race" }
        }
    }

    fun updateRoomWeather(roomCode: String, weather: WeatherMode) {
        viewModelScope.launch {
            repository.updateRoomWeather(roomCode, weather)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not change weather" }
        }
    }

    fun kickPlayer(roomCode: String, targetUid: String) {
        viewModelScope.launch {
            repository.kickPlayer(roomCode, targetUid)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not remove player" }
        }
    }

    fun leaveActiveRoom(onLeft: () -> Unit = {}) {
        val code = _activeRoomCode.value
        _activeRoomCode.value = null
        if (code.isNullOrBlank()) {
            onLeft()
            return
        }
        viewModelScope.launch {
            repository.leaveRoom(code)
            onLeft()
        }
    }

    fun syncTelemetry(
        roomCode: String,
        x: Float,
        y: Float,
        z: Float,
        headingDeg: Float,
        speedKmh: Float,
        steer: Float,
        lightsOn: Boolean
    ) {
        val prof = currentProfileOrDefault()
        val cust = currentCustomizationFor(prof.selectedVehicleId)
        viewModelScope.launch {
            repository.syncPlayerTelemetry(
                roomCode = roomCode,
                displayName = prof.displayName,
                vehicleId = prof.selectedVehicleId,
                paintHex = cust.paintHex,
                plateText = cust.plateText,
                x = x, y = y, z = z,
                headingDeg = headingDeg,
                speedKmh = speedKmh,
                steer = steer,
                lightsOn = lightsOn
            )
        }
    }

    companion object {
        private const val TAG = "GameViewModel"
    }
}
