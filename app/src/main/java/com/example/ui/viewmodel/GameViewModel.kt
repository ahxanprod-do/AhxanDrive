package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GameSettings
import com.example.data.model.MissionRecord
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.LocalSaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(
    private val saveRepository: LocalSaveRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profile: StateFlow<UserProfile> = saveRepository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserProfile())

    val customizations: StateFlow<Map<String, VehicleCustomization>> = saveRepository.customizationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val missionRecords: StateFlow<Map<String, MissionRecord>> = saveRepository.missionRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun saveSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            settingsRepository.saveSettings(newSettings)
            _toastMessage.value = "Settings saved locally"
        }
    }

    fun markIntroSeen() {
        viewModelScope.launch { settingsRepository.markIntroSeen() }
    }

    fun updateProfile(displayName: String, avatarIndex: Int) {
        viewModelScope.launch {
            saveRepository.updateProfileIdentity(displayName, avatarIndex)
            _toastMessage.value = "Profile saved"
        }
    }

    fun selectVehicle(vehicleId: String) {
        viewModelScope.launch {
            if (saveRepository.selectVehicle(vehicleId)) {
                _toastMessage.value = "${VehicleCatalog.byId(vehicleId).name} selected"
            }
        }
    }

    fun purchaseVehicle(vehicleId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            saveRepository.purchaseVehicle(vehicleId)
                .onSuccess {
                    _toastMessage.value = "${VehicleCatalog.byId(vehicleId).name} unlocked!"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough coins" }
        }
    }

    fun saveCustomization(
        draft: VehicleCustomization,
        totalCost: Int,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            saveRepository.saveCustomization(draft, totalCost)
                .onSuccess {
                    _toastMessage.value = if (totalCost > 0) "Applied (-%,d coins)".format(totalCost) else "Customization saved"
                    onSaved()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not apply customization" }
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
            val granted = saveRepository.completeMissionAndClaimReward(
                missionId = missionId,
                stars = stars,
                timeSec = timeSec,
                rewardCoins = rewardCoins,
                rewardXp = rewardXp
            )
            onResult(granted)
        }
    }

    fun addDistanceKm(deltaKm: Double) {
        if (deltaKm < 0.01) return
        viewModelScope.launch { saveRepository.addDistanceKm(deltaKm) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            saveRepository.resetAllProgress()
            _toastMessage.value = "Local save reset"
        }
    }
}
