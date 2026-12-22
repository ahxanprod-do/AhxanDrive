package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MissionRecord
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.ahxanSaveStore by preferencesDataStore(name = "ahxan_offline_save")

class LocalSaveRepository(private val context: Context) {
    private object Keys {
        val PROFILE_JSON = stringPreferencesKey("profile_json")
        val CUSTOMS_JSON = stringPreferencesKey("customs_json")
        val MISSIONS_JSON = stringPreferencesKey("missions_json")
    }

    val profileFlow: Flow<UserProfile> = context.ahxanSaveStore.data.map { prefs ->
        decodeProfile(prefs[Keys.PROFILE_JSON])
    }

    val customizationsFlow: Flow<Map<String, VehicleCustomization>> = context.ahxanSaveStore.data.map { prefs ->
        decodeCustomizations(prefs[Keys.CUSTOMS_JSON])
    }

    val missionRecordsFlow: Flow<Map<String, MissionRecord>> = context.ahxanSaveStore.data.map { prefs ->
        decodeMissions(prefs[Keys.MISSIONS_JSON])
    }

    suspend fun updateProfileIdentity(displayName: String, avatarIndex: Int) {
        val trimmed = displayName.trim().ifEmpty { "Ahxan Driver" }.take(24)
        context.ahxanSaveStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            prefs[Keys.PROFILE_JSON] = encodeProfile(current.copy(displayName = trimmed, avatarIndex = avatarIndex.coerceIn(0, 5)))
        }
    }

    suspend fun selectVehicle(vehicleId: String): Boolean {
        var ok = false
        context.ahxanSaveStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            if (current.ownedVehicleIds.contains(vehicleId)) {
                prefs[Keys.PROFILE_JSON] = encodeProfile(current.copy(selectedVehicleId = vehicleId))
                ok = true
            }
        }
        return ok
    }

    suspend fun purchaseVehicle(vehicleId: String): Result<UserProfile> {
        val spec = VehicleCatalog.byId(vehicleId)
        var result: Result<UserProfile> = Result.failure(IllegalStateException("Could not unlock vehicle"))
        context.ahxanSaveStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            if (current.ownedVehicleIds.contains(vehicleId)) {
                result = Result.success(current)
                return@edit
            }
            if (current.coins < spec.price) {
                result = Result.failure(IllegalStateException("Not enough virtual coins"))
                return@edit
            }
            val updated = current.copy(
                coins = current.coins - spec.price,
                selectedVehicleId = vehicleId,
                ownedVehicleIds = current.ownedVehicleIds + vehicleId
            )
            prefs[Keys.PROFILE_JSON] = encodeProfile(updated)
            result = Result.success(updated)
        }
        return result
    }

    suspend fun saveCustomization(
        custom: VehicleCustomization,
        totalCost: Int
    ): Result<VehicleCustomization> {
        val cost = totalCost.coerceAtLeast(0)
        var result: Result<VehicleCustomization> = Result.failure(IllegalStateException("Could not save customization"))
        context.ahxanSaveStore.edit { prefs ->
            val profile = decodeProfile(prefs[Keys.PROFILE_JSON])
            if (profile.coins < cost) {
                result = Result.failure(IllegalStateException("Not enough virtual coins"))
                return@edit
            }
            val map = decodeCustomizations(prefs[Keys.CUSTOMS_JSON]).toMutableMap()
            val clean = custom.copy(
                plateText = custom.plateText.uppercase().filter { it.isLetterOrDigit() }.take(12).ifEmpty { "DL01AX007" },
                engineLv = custom.engineLv.coerceIn(1, 5),
                brakeLv = custom.brakeLv.coerceIn(1, 5),
                handlingLv = custom.handlingLv.coerceIn(1, 5),
                suspensionLv = custom.suspensionLv.coerceIn(1, 5)
            )
            map[clean.vehicleId] = clean
            prefs[Keys.CUSTOMS_JSON] = encodeCustomizations(map)
            if (cost > 0) {
                prefs[Keys.PROFILE_JSON] = encodeProfile(profile.copy(coins = profile.coins - cost))
            }
            result = Result.success(clean)
        }
        return result
    }

    suspend fun completeMissionAndClaimReward(
        missionId: String,
        stars: Int,
        timeSec: Double,
        rewardCoins: Int,
        rewardXp: Int
    ): Int {
        var granted = 0
        context.ahxanSaveStore.edit { prefs ->
            val profile = decodeProfile(prefs[Keys.PROFILE_JSON])
            val records = decodeMissions(prefs[Keys.MISSIONS_JSON]).toMutableMap()
            val existing = records[missionId]
            val clampedStars = stars.coerceIn(1, 3)

            if (existing == null || !existing.rewardClaimed) {
                granted = rewardCoins
                val newXp = profile.xp + rewardXp
                val newLevel = 1 + (newXp / 1000)
                prefs[Keys.PROFILE_JSON] = encodeProfile(
                    profile.copy(
                        coins = profile.coins + rewardCoins,
                        xp = newXp,
                        level = newLevel,
                        missionsCompleted = profile.missionsCompleted + 1
                    )
                )
                records[missionId] = MissionRecord(
                    missionId = missionId,
                    stars = maxOf(existing?.stars ?: 0, clampedStars),
                    bestTimeSec = if (existing == null || existing.bestTimeSec <= 0.0) timeSec else minOf(existing.bestTimeSec, timeSec),
                    rewardClaimed = true,
                    rewardAmount = rewardCoins,
                    completionsCount = (existing?.completionsCount ?: 0) + 1
                )
            } else {
                records[missionId] = existing.copy(
                    stars = maxOf(existing.stars, clampedStars),
                    bestTimeSec = if (existing.bestTimeSec <= 0.0) timeSec else minOf(existing.bestTimeSec, timeSec),
                    completionsCount = existing.completionsCount + 1
                )
            }
            prefs[Keys.MISSIONS_JSON] = encodeMissions(records)
        }
        return granted
    }

    suspend fun addDistanceKm(deltaKm: Double) {
        if (deltaKm <= 0.0) return
        context.ahxanSaveStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            prefs[Keys.PROFILE_JSON] = encodeProfile(current.copy(distanceKm = current.distanceKm + deltaKm))
        }
    }

    suspend fun resetAllProgress() {
        context.ahxanSaveStore.edit { prefs ->
            prefs.remove(Keys.PROFILE_JSON)
            prefs.remove(Keys.CUSTOMS_JSON)
            prefs.remove(Keys.MISSIONS_JSON)
        }
    }

    suspend fun snapshotProfile(): UserProfile = profileFlow.first()

    private fun decodeProfile(raw: String?): UserProfile {
        if (raw.isNullOrBlank()) return UserProfile()
        return try {
            val o = JSONObject(raw)
            val ownedArr = o.optJSONArray("owned")
            val owned = buildList {
                if (ownedArr != null) {
                    for (i in 0 until ownedArr.length()) {
                        val id = ownedArr.optString(i)
                        if (id.isNotBlank()) add(id)
                    }
                }
            }.ifEmpty { listOf("scorpio_classic", "alto_800", "m5_gt_spec") }
            UserProfile(
                driverId = o.optString("driverId", "AX-84271"),
                displayName = o.optString("displayName", "Ahxan Driver"),
                avatarIndex = o.optInt("avatarIndex", 0),
                level = o.optInt("level", 1),
                xp = o.optInt("xp", 0),
                coins = o.optInt("coins", 25000),
                distanceKm = o.optDouble("distanceKm", 0.0),
                missionsCompleted = o.optInt("missionsCompleted", 0),
                selectedVehicleId = o.optString("selectedVehicleId", owned.first()),
                ownedVehicleIds = owned
            )
        } catch (_: Exception) {
            UserProfile()
        }
    }

    private fun encodeProfile(p: UserProfile): String {
        val ownedArr = JSONArray()
        p.ownedVehicleIds.distinct().forEach { ownedArr.put(it) }
        return JSONObject()
            .put("driverId", p.driverId)
            .put("displayName", p.displayName)
            .put("avatarIndex", p.avatarIndex)
            .put("level", p.level)
            .put("xp", p.xp)
            .put("coins", p.coins)
            .put("distanceKm", p.distanceKm)
            .put("missionsCompleted", p.missionsCompleted)
            .put("selectedVehicleId", p.selectedVehicleId)
            .put("owned", ownedArr)
            .toString()
    }

    private fun decodeCustomizations(raw: String?): Map<String, VehicleCustomization> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val map = LinkedHashMap<String, VehicleCustomization>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                map[id] = VehicleCustomization(
                    vehicleId = id,
                    paintHex = o.optString("paintHex", "#1D2433"),
                    finish = o.optString("finish", "METALLIC"),
                    rimStyle = o.optInt("rimStyle", 0),
                    interiorTrim = o.optInt("interiorTrim", 0),
                    plateText = o.optString("plateText", "DL01AX007"),
                    engineLv = o.optInt("engineLv", 1),
                    brakeLv = o.optInt("brakeLv", 1),
                    handlingLv = o.optInt("handlingLv", 1),
                    suspensionLv = o.optInt("suspensionLv", 1)
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeCustomizations(map: Map<String, VehicleCustomization>): String {
        val root = JSONObject()
        for ((id, c) in map) {
            root.put(
                id,
                JSONObject()
                    .put("paintHex", c.paintHex)
                    .put("finish", c.finish)
                    .put("rimStyle", c.rimStyle)
                    .put("interiorTrim", c.interiorTrim)
                    .put("plateText", c.plateText)
                    .put("engineLv", c.engineLv)
                    .put("brakeLv", c.brakeLv)
                    .put("handlingLv", c.handlingLv)
                    .put("suspensionLv", c.suspensionLv)
            )
        }
        return root.toString()
    }

    private fun decodeMissions(raw: String?): Map<String, MissionRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val map = LinkedHashMap<String, MissionRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                map[id] = MissionRecord(
                    missionId = id,
                    stars = o.optInt("stars", 1),
                    bestTimeSec = o.optDouble("bestTimeSec", 0.0),
                    rewardClaimed = o.optBoolean("rewardClaimed", false),
                    rewardAmount = o.optInt("rewardAmount", 0),
                    completionsCount = o.optInt("completionsCount", 1)
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeMissions(map: Map<String, MissionRecord>): String {
        val root = JSONObject()
        for ((id, r) in map) {
            root.put(
                id,
                JSONObject()
                    .put("stars", r.stars)
                    .put("bestTimeSec", r.bestTimeSec)
                    .put("rewardClaimed", r.rewardClaimed)
                    .put("rewardAmount", r.rewardAmount)
                    .put("completionsCount", r.completionsCount)
            )
        }
        return root.toString()
    }
}
