package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.MissionRecord
import com.example.data.model.MultiplayerRoom
import com.example.data.model.RoomPlayerState
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.WeatherMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun sanitizeDisplayName(raw: String): String {
        val cleaned = raw.trim().take(24)
        return if (cleaned.length >= 2) cleaned else "Driver"
    }

    private fun sanitizePlate(raw: String): String {
        val cleaned = raw.uppercase().filter { it.isLetterOrDigit() || it == ' ' }.trim().take(12)
        return if (cleaned.length >= 2) cleaned else "DL01AX007"
    }

    // ---- PROFILE ----
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayNameHint: String?): Result<UserProfile> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val safeName = sanitizeDisplayName(displayNameHint ?: "AhxanDriver")
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "avatarIndex" to 0,
                "level" to 1,
                "xp" to 0,
                "coins" to 15000,
                "distanceKm" to 0.0,
                "missionsCompleted" to 0,
                "selectedVehicleId" to "scorpio_classic",
                "ownedVehicleIds" to listOf("scorpio_classic", "alto_800"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            // Also seed starter vehicle customization docs if missing
            seedVehicleCustomizationIfMissing(uid, "scorpio_classic")
            seedVehicleCustomizationIfMissing(uid, "alto_800")
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    coins = 15000,
                    selectedVehicleId = "scorpio_classic",
                    ownedVehicleIds = listOf("scorpio_classic", "alto_800")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedVehicleCustomizationIfMissing(uid: String, vehicleId: String) {
        val spec = VehicleCatalog.byId(vehicleId)
        val ref = db.collection("users").document(uid).collection("vehicles").document(vehicleId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "vehicleId" to vehicleId,
                    "paintHex" to spec.defaultPaintHex,
                    "finish" to "METALLIC",
                    "rimStyle" to 0,
                    "interiorTrim" to 0,
                    "plateText" to "DL01AX007",
                    "engineLv" to 1,
                    "brakeLv" to 1,
                    "handlingLv" to 1,
                    "suspensionLv" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateProfileIdentity(displayName: String, avatarIndex: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to sanitizeDisplayName(displayName),
                    "avatarIndex" to avatarIndex.coerceIn(0, 7),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectVehicle(vehicleId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "selectedVehicleId" to vehicleId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDistanceKm(deltaKm: Double): Result<Unit> {
        if (deltaKm <= 0.005) return Result.success(Unit)
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "distanceKm" to FieldValue.increment(deltaKm.coerceAtMost(50.0)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- VEHICLES & CUSTOMIZATION ----
    fun observeCustomizations(userId: String): Flow<Map<String, VehicleCustomization>> = flow {
        val path = "users/$userId/vehicles"
        emitAll(
            db.collection("users").document(userId).collection("vehicles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VehicleCustomization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.vehicleId.ifBlank { it.id } }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun purchaseVehicle(vehicleId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val spec = VehicleCatalog.byId(vehicleId)
            val userRef = db.collection("users").document(uid)
            val vehRef = userRef.collection("vehicles").document(vehicleId)
            path = userRef.path
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val coins = (userSnap.getLong("coins") ?: 0L).toInt()
                val rawOwned = userSnap.get("ownedVehicleIds") as? List<*> ?: emptyList<Any>()
                val owned = rawOwned.filterIsInstance<String>()
                if (owned.contains(vehicleId)) {
                    tx.update(userRef, mapOf("selectedVehicleId" to vehicleId, "updatedAt" to FieldValue.serverTimestamp()))
                    return@runTransaction
                }
                check(coins >= spec.price) { "Insufficient virtual coins. Need ${spec.price}." }
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to coins - spec.price,
                        "ownedVehicleIds" to (owned + vehicleId).distinct().take(30),
                        "selectedVehicleId" to vehicleId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    vehRef,
                    mapOf(
                        "userId" to uid,
                        "vehicleId" to vehicleId,
                        "paintHex" to spec.defaultPaintHex,
                        "finish" to "METALLIC",
                        "rimStyle" to 0,
                        "interiorTrim" to 0,
                        "plateText" to "DL01AX007",
                        "engineLv" to 1,
                        "brakeLv" to 1,
                        "handlingLv" to 1,
                        "suspensionLv" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomization(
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
        totalCost: Int
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val vehRef = userRef.collection("vehicles").document(vehicleId)
            path = vehRef.path
            val safeHex = if (paintHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) paintHex else "#1A202E"
            val safeFinish = if (finish in listOf("GLOSS", "METALLIC", "MATTE")) finish else "METALLIC"
            val safePlate = sanitizePlate(plateText)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val vehSnap = tx.get(vehRef)
                val coins = (userSnap.getLong("coins") ?: 0L).toInt()
                check(coins >= totalCost) { "Not enough virtual coins ($totalCost required)." }
                if (totalCost > 0) {
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to coins - totalCost,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (vehSnap.exists()) {
                    tx.update(
                        vehRef,
                        mapOf(
                            "paintHex" to safeHex,
                            "finish" to safeFinish,
                            "rimStyle" to rimStyle.coerceIn(0, 3),
                            "interiorTrim" to interiorTrim.coerceIn(0, 2),
                            "plateText" to safePlate,
                            "engineLv" to engineLv.coerceIn(1, 5),
                            "brakeLv" to brakeLv.coerceIn(1, 5),
                            "handlingLv" to handlingLv.coerceIn(1, 5),
                            "suspensionLv" to suspensionLv.coerceIn(1, 5),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        vehRef,
                        mapOf(
                            "userId" to uid,
                            "vehicleId" to vehicleId,
                            "paintHex" to safeHex,
                            "finish" to safeFinish,
                            "rimStyle" to rimStyle.coerceIn(0, 3),
                            "interiorTrim" to interiorTrim.coerceIn(0, 2),
                            "plateText" to safePlate,
                            "engineLv" to engineLv.coerceIn(1, 5),
                            "brakeLv" to brakeLv.coerceIn(1, 5),
                            "handlingLv" to handlingLv.coerceIn(1, 5),
                            "suspensionLv" to suspensionLv.coerceIn(1, 5),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- MISSIONS (duplicate reward claim prevention) ----
    fun observeMissionRecords(userId: String): Flow<Map<String, MissionRecord>> = flow {
        val path = "users/$userId/missionRecords"
        emitAll(
            db.collection("users").document(userId).collection("missionRecords")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MissionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.missionId.ifBlank { it.id } }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Records mission completion atomically. Returns the actual coins granted (0 if already claimed).
     */
    suspend fun completeMissionAndClaimReward(
        missionId: String,
        stars: Int,
        timeSec: Double,
        rewardCoins: Int,
        rewardXp: Int
    ): Result<Int> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val recRef = userRef.collection("missionRecords").document(missionId)
            path = recRef.path
            var granted = 0
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val recSnap = tx.get(recRef)
                val currentCoins = (userSnap.getLong("coins") ?: 0L).toInt()
                val currentXp = (userSnap.getLong("xp") ?: 0L).toInt()
                val currentDone = (userSnap.getLong("missionsCompleted") ?: 0L).toInt()
                val safeStars = stars.coerceIn(1, 3)

                if (!recSnap.exists()) {
                    granted = rewardCoins.coerceIn(0, 50000)
                    val newXp = currentXp + rewardXp
                    val newLevel = (newXp / 1000) + 1
                    tx.set(
                        recRef,
                        mapOf(
                            "userId" to uid,
                            "missionId" to missionId,
                            "stars" to safeStars,
                            "bestTimeSec" to timeSec.coerceIn(0.0, 36000.0),
                            "rewardClaimed" to true,
                            "rewardAmount" to granted,
                            "completionsCount" to 1,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to currentCoins + granted,
                            "xp" to newXp,
                            "level" to newLevel.coerceIn(1, 500),
                            "missionsCompleted" to currentDone + 1,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val alreadyClaimed = recSnap.getBoolean("rewardClaimed") ?: true
                    val prevStars = (recSnap.getLong("stars") ?: 1L).toInt()
                    val prevBest = recSnap.getDouble("bestTimeSec") ?: timeSec
                    val prevCount = (recSnap.getLong("completionsCount") ?: 1L).toInt()
                    granted = if (!alreadyClaimed) rewardCoins.coerceIn(0, 50000) else 0
                    tx.update(
                        recRef,
                        mapOf(
                            "stars" to maxOf(prevStars, safeStars),
                            "bestTimeSec" to minOf(prevBest, timeSec).coerceIn(0.0, 36000.0),
                            "rewardClaimed" to true,
                            "completionsCount" to (prevCount + 1).coerceAtMost(10000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (granted > 0) {
                        val newXp = currentXp + rewardXp
                        tx.update(
                            userRef,
                            mapOf(
                                "coins" to currentCoins + granted,
                                "xp" to newXp,
                                "level" to ((newXp / 1000) + 1).coerceIn(1, 500),
                                "missionsCompleted" to currentDone + 1,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(granted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- ONLINE MULTIPLAYER ROOMS (6-char room code) ----
    fun observePublicRooms(): Flow<List<MultiplayerRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "WAITING" || it.status == "RACING" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<MultiplayerRoom?> = flow {
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoomPlayers(roomCode: String, userId: String): Flow<List<RoomPlayerState>> = flow {
        val path = "rooms/$roomCode/players"
        emitAll(
            db.collection("rooms").document(roomCode).collection("players")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomPlayerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        isPublic: Boolean,
        maxPlayers: Int,
        weather: WeatherMode,
        vehicleId: String,
        paintHex: String,
        plateText: String
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val safeName = sanitizeDisplayName(hostName)
            var chosenCode = generateRoomCode()
            // Retry briefly to guarantee unique room code
            repeat(4) {
                val existing = db.collection("rooms").document(chosenCode).get().await()
                if (!existing.exists()) return@repeat
                chosenCode = generateRoomCode()
            }
            val roomRef = db.collection("rooms").document(chosenCode)
            val playerRef = roomRef.collection("players").document(uid)
            path = roomRef.path
            val batch = db.batch()
            batch.set(
                roomRef,
                mapOf(
                    "roomCode" to chosenCode,
                    "hostUid" to uid,
                    "hostName" to safeName,
                    "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                    "status" to "WAITING",
                    "weather" to weather.name,
                    "maxPlayers" to maxPlayers.coerceIn(2, 8),
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                playerRef,
                mapOf(
                    "playerId" to uid,
                    "roomCode" to chosenCode,
                    "memberUids" to listOf(uid),
                    "displayName" to safeName,
                    "vehicleId" to vehicleId,
                    "paintHex" to paintHex,
                    "plateText" to sanitizePlate(plateText),
                    "x" to 4.5,
                    "y" to 0.0,
                    "z" to 58.0,
                    "heading" to 180.0,
                    "speed" to 0.0,
                    "steer" to 0.0,
                    "lightsOn" to (weather == WeatherMode.NIGHT),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(chosenCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        rawCode: String,
        displayName: String,
        vehicleId: String,
        paintHex: String,
        plateText: String
    ): Result<String> {
        val code = rawCode.uppercase().trim()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        var path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room $code not found."))
            }
            val status = snap.getString("status") ?: "CLOSED"
            if (status == "CLOSED") {
                return Result.failure(IllegalStateException("Room $code has already closed."))
            }
            val maxPlayers = (snap.getLong("maxPlayers") ?: 8L).toInt()
            val currentMembers = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val updatedMembers = (currentMembers + uid).distinct()
            if (!currentMembers.contains(uid)) {
                if (status != "WAITING") {
                    return Result.failure(IllegalStateException("Race already started in $code."))
                }
                if (updatedMembers.size > maxPlayers) {
                    return Result.failure(IllegalStateException("Room $code is full ($maxPlayers/$maxPlayers)."))
                }
            }
            val batch = db.batch()
            if (!currentMembers.contains(uid)) {
                batch.update(
                    roomRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val spawnOffset = (updatedMembers.indexOf(uid) % 4) * 5.0 - 7.5
            batch.set(
                roomRef.collection("players").document(uid),
                mapOf(
                    "playerId" to uid,
                    "roomCode" to code,
                    "memberUids" to updatedMembers,
                    "displayName" to sanitizeDisplayName(displayName),
                    "vehicleId" to vehicleId,
                    "paintHex" to paintHex,
                    "plateText" to sanitizePlate(plateText),
                    "x" to spawnOffset,
                    "y" to 0.0,
                    "z" to 58.0 + (updatedMembers.indexOf(uid) / 4) * 8.0,
                    "heading" to 180.0,
                    "speed" to 0.0,
                    "steer" to 0.0,
                    "lightsOn" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Keep existing members' denormalized memberUids in sync for zero-trust list queries
            currentMembers.filter { it != uid }.forEach { otherUid ->
                batch.update(
                    roomRef.collection("players").document(otherUid),
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomRace(roomCode: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to "RACING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomWeather(roomCode: String, weather: WeatherMode): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "weather" to weather.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun kickPlayer(roomCode: String, targetUid: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            if (targetUid == uid) return Result.success(Unit)
            val roomRef = db.collection("rooms").document(roomCode)
            val snap = roomRef.get().await()
            val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val remaining = members.filter { it != targetUid }
            val batch = db.batch()
            batch.update(
                roomRef,
                mapOf(
                    "memberUids" to remaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(roomRef.collection("players").document(targetUid))
            remaining.forEach { memberUid ->
                batch.update(
                    roomRef.collection("players").document(memberUid),
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomCode)
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val hostUid = snap.getString("hostUid") ?: ""
            val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val remaining = members.filter { it != uid }
            val batch = db.batch()
            batch.delete(roomRef.collection("players").document(uid))
            if (remaining.isEmpty()) {
                if (hostUid == uid) {
                    batch.update(
                        roomRef,
                        mapOf(
                            "status" to "CLOSED",
                            "memberUids" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        roomRef,
                        mapOf(
                            "memberUids" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else if (hostUid == uid) {
                val newHostUid = remaining.first()
                batch.update(
                    roomRef,
                    mapOf(
                        "hostUid" to newHostUid,
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    roomRef,
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            remaining.forEach { otherUid ->
                batch.update(
                    roomRef.collection("players").document(otherUid),
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPlayerTelemetry(
        roomCode: String,
        displayName: String,
        vehicleId: String,
        paintHex: String,
        plateText: String,
        x: Float,
        y: Float,
        z: Float,
        headingDeg: Float,
        speedKmh: Float,
        steer: Float,
        lightsOn: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "rooms/$roomCode/players/$uid"
        return try {
            db.collection("rooms").document(roomCode).collection("players").document(uid)
                .update(
                    mapOf(
                        "displayName" to sanitizeDisplayName(displayName),
                        "vehicleId" to vehicleId,
                        "paintHex" to paintHex,
                        "plateText" to sanitizePlate(plateText),
                        "x" to x.toDouble().coerceIn(-4900.0, 4900.0),
                        "y" to y.toDouble().coerceIn(-90.0, 490.0),
                        "z" to z.toDouble().coerceIn(-4900.0, 4900.0),
                        "heading" to headingDeg.toDouble().coerceIn(-990.0, 990.0),
                        "speed" to speedKmh.toDouble().coerceIn(-90.0, 390.0),
                        "steer" to steer.toDouble().coerceIn(-1.5, 1.5),
                        "lightsOn" to lightsOn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
