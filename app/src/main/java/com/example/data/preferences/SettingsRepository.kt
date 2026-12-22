package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.ControlMode
import com.example.data.model.GameSettings
import com.example.data.model.GraphicsQuality
import com.example.data.model.TransmissionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ahxanDataStore by preferencesDataStore(name = "ahxan_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val GRAPHICS = stringPreferencesKey("graphics")
        val FPS_LIMIT = intPreferencesKey("fps_limit")
        val RES_SCALE = floatPreferencesKey("res_scale")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val STEER_SENS = floatPreferencesKey("steer_sens")
        val TRANSMISSION = stringPreferencesKey("transmission")
        val CAM_DIST = floatPreferencesKey("cam_dist")
        val INVERT_CAM = booleanPreferencesKey("invert_cam")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val ENGINE_VOL = floatPreferencesKey("engine_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val VIBRATION = booleanPreferencesKey("vibration")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LANGUAGE = stringPreferencesKey("language")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
    }

    val settingsFlow: Flow<GameSettings> = context.ahxanDataStore.data.map { prefs ->
        GameSettings(
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == prefs[Keys.GRAPHICS] }
                ?: GraphicsQuality.HIGH,
            fpsLimit = prefs[Keys.FPS_LIMIT] ?: 60,
            resolutionScale = prefs[Keys.RES_SCALE] ?: 1.0f,
            controlMode = ControlMode.entries.firstOrNull { it.name == prefs[Keys.CONTROL_MODE] }
                ?: ControlMode.BUTTONS,
            steeringSensitivity = prefs[Keys.STEER_SENS] ?: 0.75f,
            transmissionMode = TransmissionMode.entries.firstOrNull { it.name == prefs[Keys.TRANSMISSION] }
                ?: TransmissionMode.AUTO,
            cameraDistance = prefs[Keys.CAM_DIST] ?: 7.2f,
            invertCamera = prefs[Keys.INVERT_CAM] ?: false,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.65f,
            engineVolume = prefs[Keys.ENGINE_VOL] ?: 0.80f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.80f,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            language = AppLanguage.entries.firstOrNull { it.name == prefs[Keys.LANGUAGE] }
                ?: AppLanguage.ENGLISH,
            hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: false
        )
    }

    suspend fun saveSettings(s: GameSettings) {
        context.ahxanDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS] = s.graphicsQuality.name
            prefs[Keys.FPS_LIMIT] = s.fpsLimit
            prefs[Keys.RES_SCALE] = s.resolutionScale
            prefs[Keys.CONTROL_MODE] = s.controlMode.name
            prefs[Keys.STEER_SENS] = s.steeringSensitivity
            prefs[Keys.TRANSMISSION] = s.transmissionMode.name
            prefs[Keys.CAM_DIST] = s.cameraDistance
            prefs[Keys.INVERT_CAM] = s.invertCamera
            prefs[Keys.MUSIC_VOL] = s.musicVolume
            prefs[Keys.ENGINE_VOL] = s.engineVolume
            prefs[Keys.SFX_VOL] = s.sfxVolume
            prefs[Keys.VIBRATION] = s.vibrationEnabled
            prefs[Keys.REDUCED_MOTION] = s.reducedMotion
            prefs[Keys.LANGUAGE] = s.language.name
            prefs[Keys.HAS_SEEN_INTRO] = s.hasSeenIntro
        }
    }

    suspend fun markIntroSeen() {
        context.ahxanDataStore.edit { it[Keys.HAS_SEEN_INTRO] = true }
    }
}
