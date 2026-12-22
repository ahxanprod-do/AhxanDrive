package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.GameMode
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionSpec
import com.example.data.model.ScreenRoute
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.WeatherMode
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.LocalSaveRepository
import com.example.engine.AhxanGlRenderer
import com.example.engine.SceneMode
import com.example.ui.screens.CarCollectionScreen
import com.example.ui.screens.CarDetailScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.IntroPresentsScreen
import com.example.ui.screens.IntroTitleScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionDetailScreen
import com.example.ui.screens.MissionsListScreen
import com.example.ui.screens.PlayMenuScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AhxanDriveTheme
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            AhxanDriveTheme {
                AhxanOfflineApp(onExitApp = { finish() })
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun AhxanOfflineApp(onExitApp: () -> Unit) {
    val context = LocalContext.current
    val renderer = remember { AhxanGlRenderer() }
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    val vm: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                GameViewModel(
                    saveRepository = LocalSaveRepository(app),
                    settingsRepository = SettingsRepository(app)
                )
            }
        }
    )

    val profile by vm.profile.collectAsStateWithLifecycle()
    val customizations by vm.customizations.collectAsStateWithLifecycle()
    val missionRecords by vm.missionRecords.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    var introStep by remember { mutableIntStateOf(0) } // 0=PRESENTS, 1=TITLE, 2=MAIN_MENU
    var route by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
    var previousRoute by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
    var weather by remember { mutableStateOf(WeatherMode.SUNNY) }
    var gameMode by remember { mutableStateOf(GameMode.FREE_DRIVE) }
    var inspectingCarId by remember(profile.selectedVehicleId) { mutableStateOf(profile.selectedVehicleId) }
    var selectedMission by remember { mutableStateOf<MissionSpec?>(null) }
    var garagePreviewCustom by remember { mutableStateOf<VehicleCustomization?>(null) }

    val activeCar = VehicleCatalog.byId(
        if (route == ScreenRoute.CAR_DETAIL || route == ScreenRoute.GARAGE) inspectingCarId
        else profile.selectedVehicleId
    )
    val savedCustom = customizations[activeCar.id]
        ?: VehicleCustomization(vehicleId = activeCar.id, paintHex = activeCar.defaultPaintHex)
    val ownedVehicles = remember(profile.ownedVehicleIds) {
        VehicleCatalog.all.filter { profile.ownedVehicleIds.contains(it.id) }
    }

    // Keep live 3D renderer synced to screen, car, paint, weather & graphics quality
    LaunchedEffect(introStep, route, activeCar, savedCustom, garagePreviewCustom, weather, settings) {
        renderer.sceneMode = when {
            introStep < 2 -> SceneMode.MENU_SHOWCASE
            route == ScreenRoute.GARAGE || route == ScreenRoute.CAR_DETAIL -> SceneMode.GARAGE_SHOWROOM
            route == ScreenRoute.GAMEPLAY -> SceneMode.GAMEPLAY
            else -> SceneMode.MENU_SHOWCASE
        }
        renderer.vehicleSpec = activeCar
        renderer.customization = if (route == ScreenRoute.GARAGE) garagePreviewCustom ?: savedCustom else savedCustom
        renderer.weather = weather
        renderer.graphicsQuality = settings.graphicsQuality
        renderer.cameraDistance = settings.cameraDistance
        renderer.invertCamera = settings.invertCamera
        renderer.activeMission = if (route == ScreenRoute.GAMEPLAY) selectedMission else null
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live 3D OpenGL ES 2.0 Canvas behind all screens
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

        // Strict two-step cinematic intro: PRESENTS -> AHXAN DRIVE (Loading) -> Main Menu
        when (introStep) {
            0 -> IntroPresentsScreen(
                reducedMotion = settings.reducedMotion,
                showSkip = settings.hasSeenIntro,
                onNext = { introStep = 1 },
                onSkip = {
                    vm.markIntroSeen()
                    introStep = 2
                }
            )
            1 -> IntroTitleScreen(
                reducedMotion = settings.reducedMotion,
                showSkip = settings.hasSeenIntro,
                onDone = {
                    vm.markIntroSeen()
                    introStep = 2
                }
            )
            else -> Scaffold(
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = AsphaltSurface,
                            contentColor = PlatinumText,
                            actionColor = GoldAmber
                        )
                    }
                },
                containerColor = Color.Transparent
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    when (route) {
                        ScreenRoute.MAIN_MENU -> MainMenuScreen(
                            profile = profile,
                            weather = weather,
                            onCycleWeather = ::cycleWeather,
                            onPlayClick = { route = ScreenRoute.PLAY_MENU },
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
                                val parkMission = MissionCatalog.byId("parking_bay_1")
                                selectedMission = parkMission
                                if (parkMission != null) weather = parkMission.weather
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
                            ownedVehicles = ownedVehicles,
                            selectedVehicleId = profile.selectedVehicleId,
                            saved = savedCustom,
                            coins = profile.coins,
                            onSwitchGarageCar = { v ->
                                inspectingCarId = v.id
                                garagePreviewCustom = null
                            },
                            onSelectActiveCar = { vm.selectVehicle(activeCar.id) },
                            onPreviewChanged = { garagePreviewCustom = it },
                            onOrbitDrag = { dx, dy ->
                                renderer.garageYawDeg -= dx
                                renderer.garagePitchDeg = (renderer.garagePitchDeg + dy).coerceIn(6f, 46f)
                            },
                            onApplyPurchase = { draft, cost ->
                                vm.saveCustomization(draft = draft, totalCost = cost) {
                                    garagePreviewCustom = null
                                }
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
                            val m = selectedMission ?: MissionCatalog.all.first()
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
                        ScreenRoute.PROFILE -> ProfileScreen(
                            profile = profile,
                            onSaveIdentity = { n, av -> vm.updateProfile(n, av) },
                            onResetProgress = { vm.resetProgress() },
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
                            onCycleWeather = ::cycleWeather,
                            onTelemetryFrame = { vs, traffic, cam, cp ->
                                renderer.vehicleState = vs
                                renderer.aiTraffic = traffic
                                renderer.cameraMode = cam
                                renderer.currentCheckpointIdx = cp
                            },
                            onMissionComplete = { m, stars, timeSec, cb ->
                                vm.completeMission(m.id, stars, timeSec, m.rewardCoins, m.rewardXp, cb)
                            },
                            onSaveDistance = { vm.addDistanceKm(it) },
                            onOpenSettings = {
                                previousRoute = ScreenRoute.GAMEPLAY
                                route = ScreenRoute.SETTINGS
                            },
                            onExitToMenu = { route = ScreenRoute.MAIN_MENU }
                        )
                        else -> {}
                    }
                }
            }
        }
    }
}
