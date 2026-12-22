package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.GameMode
import com.example.data.model.MissionSpec
import com.example.data.model.ScreenRoute
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.WeatherMode
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.GameRepository
import com.example.engine.AhxanGlRenderer
import com.example.engine.ProjectedTag
import com.example.engine.SceneMode
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.CarCollectionScreen
import com.example.ui.screens.CarDetailScreen
import com.example.ui.screens.CreateRoomScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.IntroPresentsScreen
import com.example.ui.screens.IntroTitleScreen
import com.example.ui.screens.JoinRoomScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionDetailScreen
import com.example.ui.screens.MissionsListScreen
import com.example.ui.screens.MultiplayerMenuScreen
import com.example.ui.screens.PlayMenuScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicRoomListScreen
import com.example.ui.screens.RoomLobbyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AhxanDriveTheme
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AhxanDriveTheme {
                AhxanAppRoot(onExitApp = { finish() })
            }
        }
    }
}

@Composable
private fun AhxanAppRoot(onExitApp: () -> Unit) {
    val context = LocalContext.current
    val renderer = remember { AhxanGlRenderer() }
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    val isFirebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember { mutableStateOf(if (isFirebaseReady) Firebase.auth.currentUser else null) }
    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var introStep by remember { mutableStateOf(0) } // 0=PRESENTS, 1=TITLE, 2=DONE
    val settingsRepo = remember { SettingsRepository(context.applicationContext) }
    val localSettings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = com.example.data.model.GameSettings())

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live 3D OpenGL ES 2.0 Canvas behind all screens for seamless cinematic transitions
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
            update = { gl -> glViewRef = gl }
        )

        DisposableEffect(glViewRef) {
            glViewRef?.onResume()
            onDispose { glViewRef?.onPause() }
        }

        // Strict two-step cinematic intro on every launch: PRESENTS -> DRIVE
        when (introStep) {
            0 -> IntroPresentsScreen(
                reducedMotion = localSettings.reducedMotion,
                showSkip = localSettings.hasSeenIntro,
                onNext = { introStep = 1 },
                onSkip = { introStep = 2 }
            )
            1 -> {
                LaunchedEffect(Unit) { renderer.sceneMode = SceneMode.MENU_SHOWCASE }
                IntroTitleScreen(
                    reducedMotion = localSettings.reducedMotion,
                    showSkip = localSettings.hasSeenIntro,
                    onDone = { introStep = 2 }
                )
            }
            else -> {
                val user = currentUser
                if (user == null) {
                    LaunchedEffect(Unit) { renderer.sceneMode = SceneMode.MENU_SHOWCASE }
                    AuthScreen(onAuthSuccess = {
                        if (isFirebaseReady) currentUser = Firebase.auth.currentUser
                    })
                } else {
                    val uid = user.uid
                    key(uid) {
                        AuthenticatedGameApp(
                            uid = uid,
                            displayNameHint = user.displayName,
                            renderer = renderer,
                            onExitApp = onExitApp,
                            onSignedOut = { currentUser = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedGameApp(
    uid: String,
    displayNameHint: String?,
    renderer: AhxanGlRenderer,
    onExitApp: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: GameViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    repository = GameRepository(db),
                    settingsRepository = SettingsRepository(app),
                    currentUserId = uid,
                    initialDisplayName = displayNameHint
                )
            }
        }
    )

    LaunchedEffect(Unit) { vm.markIntroSeen() }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val customizations by vm.customizations.collectAsStateWithLifecycle()
    val missionRecords by vm.missionRecords.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val publicRoomsState by vm.publicRoomsState.collectAsStateWithLifecycle()
    val currentRoom by vm.currentRoom.collectAsStateWithLifecycle()
    val roomPlayers by vm.roomPlayers.collectAsStateWithLifecycle()
    val activeRoomCode by vm.activeRoomCode.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(id = uid, userId = uid, displayName = displayNameHint ?: "Driver")

    var route by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
    var previousRoute by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
    var weather by remember { mutableStateOf(WeatherMode.SUNNY) }
    var gameMode by remember { mutableStateOf(GameMode.FREE_DRIVE) }
    var inspectingCarId by remember { mutableStateOf(profile.selectedVehicleId) }
    var selectedMission by remember { mutableStateOf<MissionSpec?>(null) }
    var garagePreviewCustom by remember { mutableStateOf<VehicleCustomization?>(null) }
    var projectedTags by remember { mutableStateOf<List<ProjectedTag>>(emptyList()) }

    val activeCar = VehicleCatalog.byId(
        if (route == ScreenRoute.CAR_DETAIL || route == ScreenRoute.GARAGE) inspectingCarId
        else profile.selectedVehicleId
    )
    val savedCustom = customizations[activeCar.id]
        ?: VehicleCustomization(userId = uid, vehicleId = activeCar.id, paintHex = activeCar.defaultPaintHex)

    // Keep 3D renderer synced to screen mode, vehicle, weather & settings
    LaunchedEffect(route, activeCar, savedCustom, garagePreviewCustom, weather, settings) {
        renderer.sceneMode = when (route) {
            ScreenRoute.GARAGE, ScreenRoute.CAR_DETAIL -> SceneMode.GARAGE_SHOWROOM
            ScreenRoute.GAMEPLAY -> SceneMode.GAMEPLAY
            else -> SceneMode.MENU_SHOWCASE
        }
        renderer.vehicleSpec = activeCar
        renderer.customization = if (route == ScreenRoute.GARAGE) garagePreviewCustom ?: savedCustom else savedCustom
        renderer.weather = weather
        renderer.graphicsQuality = settings.graphicsQuality
        renderer.cameraDistance = settings.cameraDistance
        renderer.invertCamera = settings.invertCamera
        renderer.activeMission = if (route == ScreenRoute.GAMEPLAY) selectedMission else null
        renderer.remotePlayers = roomPlayers.filter { it.playerId != uid }
        renderer.onProjectedTags = if (route == ScreenRoute.GAMEPLAY && gameMode == GameMode.MULTIPLAYER) {
            { tags -> projectedTags = tags }
        } else null
    }

    // Automatically enter gameplay when host starts race in room lobby
    LaunchedEffect(currentRoom?.status, route) {
        if (route == ScreenRoute.ROOM_LOBBY && currentRoom?.status == "RACING") {
            weather = WeatherMode.fromRaw(currentRoom?.weather)
            gameMode = GameMode.MULTIPLAYER
            selectedMission = null
            route = ScreenRoute.GAMEPLAY
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toastMsg!!)
            vm.clearToast()
        }
    }

    fun cycleWeather() {
        val entries = WeatherMode.entries
        weather = entries[(weather.ordinal + 1) % entries.size]
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(snackbarData = data, containerColor = AsphaltSurface, contentColor = PlatinumText, actionColor = GoldAmber)
            }
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (route) {
                ScreenRoute.MAIN_MENU -> MainMenuScreen(
                    profile = profile,
                    weather = weather,
                    onCycleWeather = ::cycleWeather,
                    onPlayClick = { route = ScreenRoute.PLAY_MENU },
                    onMultiplayerClick = { route = ScreenRoute.MULTIPLAYER_MENU },
                    onGarageClick = {
                        inspectingCarId = profile.selectedVehicleId
                        garagePreviewCustom = null
                        route = ScreenRoute.GARAGE
                    },
                    onCollectionClick = { route = ScreenRoute.CAR_COLLECTION },
                    onMissionsClick = { route = ScreenRoute.MISSIONS },
                    onSettingsClick = {
                        previousRoute = ScreenRoute.MAIN_MENU
                        route = ScreenRoute.SETTINGS
                    },
                    onProfileClick = { route = ScreenRoute.PROFILE },
                    onExitConfirmed = onExitApp
                )
                ScreenRoute.PLAY_MENU -> PlayMenuScreen(
                    coins = profile.coins,
                    onFreeDrive = {
                        gameMode = GameMode.FREE_DRIVE
                        selectedMission = null
                        route = ScreenRoute.GAMEPLAY
                    },
                    onParkingMode = {
                        gameMode = GameMode.PARKING
                        selectedMission = com.example.data.model.MissionCatalog.byId("parking_bay_1")
                        weather = selectedMission!!.weather
                        route = ScreenRoute.GAMEPLAY
                    },
                    onMissions = { route = ScreenRoute.MISSIONS },
                    onBack = { route = ScreenRoute.MAIN_MENU }
                )
                ScreenRoute.CAR_COLLECTION -> CarCollectionScreen(
                    profile = profile,
                    onSelectInspect = { car ->
                        inspectingCarId = car.id
                        route = ScreenRoute.CAR_DETAIL
                    },
                    onBack = { route = ScreenRoute.MAIN_MENU }
                )
                ScreenRoute.CAR_DETAIL -> CarDetailScreen(
                    car = activeCar,
                    profile = profile,
                    onSelect = { vm.selectVehicle(activeCar.id) },
                    onBuyConfirmed = { vm.purchaseVehicle(activeCar.id) },
                    onOpenGarage = {
                        garagePreviewCustom = null
                        route = ScreenRoute.GARAGE
                    },
                    onBack = { route = ScreenRoute.CAR_COLLECTION }
                )
                ScreenRoute.GARAGE -> GarageScreen(
                    car = activeCar,
                    saved = savedCustom,
                    coins = profile.coins,
                    onPreviewChanged = { garagePreviewCustom = it },
                    onOrbitDrag = { dx, dy ->
                        renderer.garageYawDeg -= dx
                        renderer.garagePitchDeg = (renderer.garagePitchDeg + dy).coerceIn(6f, 46f)
                    },
                    onApplyPurchase = { draft, cost ->
                        vm.saveCustomization(
                            vehicleId = activeCar.id,
                            paintHex = draft.paintHex,
                            finish = draft.finish,
                            rimStyle = draft.rimStyle,
                            interiorTrim = draft.interiorTrim,
                            plateText = draft.plateText,
                            engineLv = draft.engineLv,
                            brakeLv = draft.brakeLv,
                            handlingLv = draft.handlingLv,
                            suspensionLv = draft.suspensionLv,
                            totalCost = cost
                        ) { garagePreviewCustom = null }
                    },
                    onBack = {
                        garagePreviewCustom = null
                        route = ScreenRoute.MAIN_MENU
                    }
                )
                ScreenRoute.MISSIONS -> MissionsListScreen(
                    coins = profile.coins,
                    records = missionRecords,
                    onSelectMission = { m ->
                        selectedMission = m
                        route = ScreenRoute.MISSION_DETAIL
                    },
                    onBack = { route = ScreenRoute.MAIN_MENU }
                )
                ScreenRoute.MISSION_DETAIL -> {
                    val m = selectedMission ?: com.example.data.model.MissionCatalog.all.first()
                    MissionDetailScreen(
                        mission = m,
                        record = missionRecords[m.id],
                        onStartMission = {
                            gameMode = GameMode.MISSION
                            weather = m.weather
                            route = ScreenRoute.GAMEPLAY
                        },
                        onBack = { route = ScreenRoute.MISSIONS }
                    )
                }
                ScreenRoute.MULTIPLAYER_MENU -> MultiplayerMenuScreen(
                    onCreateRoom = { route = ScreenRoute.CREATE_ROOM },
                    onJoinRoom = { route = ScreenRoute.JOIN_ROOM },
                    onRoomList = { route = ScreenRoute.ROOM_LIST },
                    onBack = { route = ScreenRoute.MAIN_MENU }
                )
                ScreenRoute.CREATE_ROOM -> CreateRoomScreen(
                    onCreateConfirmed = { isPub, maxP, w ->
                        vm.createRoom(isPub, maxP, w) {
                            weather = w
                            route = ScreenRoute.ROOM_LOBBY
                        }
                    },
                    onBack = { route = ScreenRoute.MULTIPLAYER_MENU }
                )
                ScreenRoute.JOIN_ROOM -> JoinRoomScreen(
                    onJoin = { code ->
                        vm.joinRoom(code) { route = ScreenRoute.ROOM_LOBBY }
                    },
                    onBack = { route = ScreenRoute.MULTIPLAYER_MENU }
                )
                ScreenRoute.ROOM_LIST -> PublicRoomListScreen(
                    roomsState = publicRoomsState,
                    onJoinRoom = { code ->
                        vm.joinRoom(code) { route = ScreenRoute.ROOM_LOBBY }
                    },
                    onBack = { route = ScreenRoute.MULTIPLAYER_MENU }
                )
                ScreenRoute.ROOM_LOBBY -> RoomLobbyScreen(
                    room = currentRoom,
                    players = roomPlayers,
                    currentUserId = uid,
                    onCopyToast = { vm.showToast(it) },
                    onChangeWeather = { w -> currentRoom?.roomCode?.let { vm.updateRoomWeather(it, w) } },
                    onKickPlayer = { target -> currentRoom?.roomCode?.let { vm.kickPlayer(it, target) } },
                    onStartGame = {
                        val room = currentRoom
                        if (room != null) {
                            if (room.hostUid == uid && room.status == "WAITING") {
                                vm.startRoomRace(room.roomCode)
                            }
                            weather = WeatherMode.fromRaw(room.weather)
                            gameMode = GameMode.MULTIPLAYER
                            selectedMission = null
                            route = ScreenRoute.GAMEPLAY
                        }
                    },
                    onLeaveRoom = { vm.leaveActiveRoom { route = ScreenRoute.MULTIPLAYER_MENU } }
                )
                ScreenRoute.PROFILE -> ProfileScreen(
                    profile = profile,
                    onSaveIdentity = { n, av -> vm.updateProfile(n, av) },
                    onSignOut = {
                        vm.leaveActiveRoom {
                            signOutUser(credentialManager, scope) {
                                route = ScreenRoute.MAIN_MENU
                                onSignedOut()
                            }
                        }
                    },
                    onBack = { route = ScreenRoute.MAIN_MENU }
                )
                ScreenRoute.SETTINGS -> SettingsScreen(
                    current = settings,
                    onSave = {
                        vm.saveSettings(it)
                        route = previousRoute
                    },
                    onBack = { route = previousRoute }
                )
                ScreenRoute.GAMEPLAY -> GameplayScreen(
                    gameMode = gameMode,
                    car = activeCar,
                    custom = savedCustom,
                    coins = profile.coins,
                    settings = settings,
                    weather = weather,
                    activeMission = selectedMission,
                    roomCode = activeRoomCode,
                    remotePlayers = roomPlayers.filter { it.playerId != uid },
                    projectedTags = projectedTags,
                    onCycleWeather = ::cycleWeather,
                    onTelemetryFrame = { vs, traffic, cam, cp ->
                        renderer.vehicleState = vs
                        renderer.aiTraffic = traffic
                        renderer.cameraMode = cam
                        renderer.currentCheckpointIdx = cp
                    },
                    onSyncMultiplayer = { vs ->
                        activeRoomCode?.let { code ->
                            vm.syncTelemetry(
                                roomCode = code,
                                x = vs.x, y = vs.y, z = vs.z,
                                headingDeg = vs.headingDeg,
                                speedKmh = vs.speedKmh,
                                steer = vs.steerAngle,
                                lightsOn = vs.headlightsOn || weather == WeatherMode.NIGHT
                            )
                        }
                    },
                    onMissionComplete = { m, stars, timeSec, cb ->
                        vm.completeMission(m.id, stars, timeSec, m.rewardCoins, m.rewardXp, cb)
                    },
                    onSaveDistance = { vm.addDistanceKm(it) },
                    onOpenSettings = {
                        previousRoute = ScreenRoute.GAMEPLAY
                        route = ScreenRoute.SETTINGS
                    },
                    onExitToMenu = {
                        if (gameMode == GameMode.MULTIPLAYER) {
                            vm.leaveActiveRoom { route = ScreenRoute.MAIN_MENU }
                        } else {
                            route = ScreenRoute.MAIN_MENU
                        }
                    }
                )
                else -> {}
            }
        }
    }
}
