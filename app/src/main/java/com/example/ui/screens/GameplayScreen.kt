package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CameraMode
import com.example.data.model.ControlMode
import com.example.data.model.GameMode
import com.example.data.model.GameSettings
import com.example.data.model.MissionSpec
import com.example.data.model.TransmissionMode
import com.example.data.model.VehicleCustomization
import com.example.data.model.VehicleSpec
import com.example.data.model.WeatherMode
import com.example.engine.AiTrafficCar
import com.example.engine.DrivingInput
import com.example.engine.VehicleAudioEngine
import com.example.engine.VehiclePhysicsEngine
import com.example.engine.VehicleState
import com.example.ui.components.CityMinimap
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.HoldPedalButton
import com.example.ui.components.RainOverlay
import com.example.ui.components.SpeedometerDial
import com.example.ui.components.StarRatingRow
import com.example.ui.components.TouchSteeringWheel
import com.example.ui.theme.AsphaltBorder
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.WarningOrange
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
fun GameplayScreen(
    gameMode: GameMode,
    car: VehicleSpec,
    custom: VehicleCustomization,
    coins: Int,
    settings: GameSettings,
    weather: WeatherMode,
    activeMission: MissionSpec?,
    onCycleWeather: () -> Unit,
    onTelemetryFrame: (VehicleState, List<AiTrafficCar>, CameraMode, Int) -> Unit,
    onMissionComplete: (MissionSpec, Int, Double, (Int) -> Unit) -> Unit,
    onSaveDistance: (Double) -> Unit,
    onOpenSettings: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val physics = remember { VehiclePhysicsEngine() }
    val audio = remember { VehicleAudioEngine(context) }

    var paused by remember { mutableStateOf(false) }
    var cameraMode by remember { mutableStateOf(CameraMode.CHASE) }
    var vehicleState by remember(activeMission, gameMode) {
        val sx = activeMission?.spawnX ?: 4.5f
        val sz = activeMission?.spawnZ ?: 72f
        val sh = activeMission?.spawnHeadingDeg ?: 180f
        mutableStateOf(
            VehicleState(
                x = sx,
                z = sz,
                headingDeg = sh,
                headlightsOn = (weather == WeatherMode.NIGHT)
            )
        )
    }

    // Driving inputs
    var throttleHeld by remember { mutableStateOf(false) }
    var brakeHeld by remember { mutableStateOf(false) }
    var steerLeftHeld by remember { mutableStateOf(false) }
    var steerRightHeld by remember { mutableStateOf(false) }
    var wheelSteer by remember { mutableFloatStateOf(0f) }
    var tiltSteer by remember { mutableFloatStateOf(0f) }
    var handbrakeHeld by remember { mutableStateOf(false) }
    var hornHeld by remember { mutableStateOf(false) }
    var pendingGearUp by remember { mutableStateOf(false) }
    var pendingGearDown by remember { mutableStateOf(false) }

    // Mission runtime state
    var cpIdx by remember(activeMission) { mutableIntStateOf(0) }
    var elapsedSec by remember(activeMission) { mutableFloatStateOf(0f) }
    var missionOutcome by remember(activeMission) { mutableStateOf<MissionOutcome?>(null) }
    var grantedCoins by remember(activeMission) { mutableIntStateOf(0) }
    var lastReportedDist by remember { mutableFloatStateOf(0f) }
    var parkHoldSec by remember { mutableFloatStateOf(0f) }

    BackHandler { paused = !paused }

    // Native procedural audio engine
    DisposableEffect(Unit) {
        audio.start()
        onDispose {
            val deltaKm = ((vehicleState.distanceTraveledM - lastReportedDist) / 1000f).toDouble()
            if (deltaKm > 0.01) onSaveDistance(deltaKm)
            audio.stop()
        }
    }

    // Accelerometer Tilt Steering
    DisposableEffect(settings.controlMode) {
        if (settings.controlMode != ControlMode.TILT) {
            tiltSteer = 0f
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                tiltSteer = (-event.values[1] / 5.5f).coerceIn(-1f, 1f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (accel != null) sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(listener) }
    }

    // Sync audio volumes with settings
    LaunchedEffect(settings) {
        audio.engineVolume = settings.engineVolume
        audio.sfxVolume = settings.sfxVolume
        audio.musicVolume = settings.musicVolume
        audio.vibrationEnabled = settings.vibrationEnabled
    }

    // Fixed-rate simulation loop (60 Hz target or 30 Hz from Settings)
    LaunchedEffect(paused, missionOutcome, settings.fpsLimit, car.id, custom) {
        var prevNs = System.nanoTime()
        var tickAccum = 0f
        val delayMs = if (settings.fpsLimit <= 30) 32L else 16L

        while (true) {
            val nowNs = System.nanoTime()
            val dt = ((nowNs - prevNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
            prevNs = nowNs

            if (!paused && missionOutcome == null) {
                val steerInput = when (settings.controlMode) {
                    ControlMode.WHEEL -> wheelSteer
                    ControlMode.TILT -> tiltSteer
                    ControlMode.BUTTONS -> when {
                        steerLeftHeld && !steerRightHeld -> -1f
                        steerRightHeld && !steerLeftHeld -> 1f
                        else -> 0f
                    }
                }

                val effectiveThrottle = if (throttleHeld && vehicleState.fuelPercent > 0.1f) 1f else 0f
                val inp = DrivingInput(
                    throttle = effectiveThrottle,
                    brake = if (brakeHeld) 1f else 0f,
                    steerTarget = steerInput,
                    handbrake = handbrakeHeld,
                    gearUpRequested = pendingGearUp,
                    gearDownRequested = pendingGearDown
                )
                val prevGear = vehicleState.gear
                val next = physics.step(
                    state = vehicleState,
                    input = inp,
                    spec = car,
                    custom = custom,
                    transmission = settings.transmissionMode,
                    steerSensitivity = settings.steeringSensitivity,
                    dtRaw = dt
                ).copy(hornActive = hornHeld)

                pendingGearUp = false
                pendingGearDown = false

                if (next.gear != prevGear) audio.triggerShift()
                if (next.collisionImpulse > 2.6f) audio.triggerCrash(next.collisionImpulse)

                if (next.leftIndicator || next.rightIndicator || next.hazardsOn) {
                    tickAccum += dt
                    if (tickAccum > 0.55f) {
                        tickAccum = 0f
                        audio.triggerIndicatorTick()
                    }
                } else {
                    tickAccum = 0f
                }

                vehicleState = next
                onTelemetryFrame(next, physics.trafficCars.toList(), cameraMode, cpIdx)
                audio.updateTelemetry(next.rpm, car.enginePitchBase, hornHeld, next.driftFactor, true)

                if (next.distanceTraveledM - lastReportedDist >= 250f) {
                    val deltaKm = ((next.distanceTraveledM - lastReportedDist) / 1000f).toDouble()
                    lastReportedDist = next.distanceTraveledM
                    onSaveDistance(deltaKm)
                }

                // Mission evaluation
                val m = activeMission
                if (m != null) {
                    elapsedSec += dt
                    if (m.timeLimitSec > 0 && elapsedSec > m.timeLimitSec) {
                        missionOutcome = MissionOutcome(false, 0, "Time ran out!")
                    } else if (m.maxHitsAllowed in 1..4 && next.collisionCount > m.maxHitsAllowed && m.type.name == "SAFE_DRIVING") {
                        missionOutcome = MissionOutcome(false, 0, "Too many collisions during Safe Driving!")
                    } else if (m.checkpoints.isNotEmpty()) {
                        val cp = m.checkpoints[cpIdx]
                        val dist = sqrt((next.x - cp.x) * (next.x - cp.x) + (next.z - cp.z) * (next.z - cp.z))
                        if (dist <= cp.radius) {
                            audio.triggerCoinChime()
                            if (cpIdx + 1 >= m.checkpoints.size) {
                                val stars = computeStars(m, elapsedSec, next.collisionCount)
                                onMissionComplete(m, stars, elapsedSec.toDouble()) { g -> grantedCoins = g }
                                missionOutcome = MissionOutcome(true, stars, "All checkpoints cleared!")
                            } else {
                                cpIdx += 1
                            }
                        }
                    } else if (m.parkingBayX != 0f || m.parkingBayZ != 0f) {
                        val dist = sqrt((next.x - m.parkingBayX) * (next.x - m.parkingBayX) + (next.z - m.parkingBayZ) * (next.z - m.parkingBayZ))
                        if (dist <= 4.2f && abs(next.speedKmh) < 3.5f) {
                            parkHoldSec += dt
                            if (parkHoldSec >= 1.2f) {
                                audio.triggerCoinChime()
                                val stars = computeStars(m, elapsedSec, next.collisionCount)
                                onMissionComplete(m, stars, elapsedSec.toDouble()) { g -> grantedCoins = g }
                                missionOutcome = MissionOutcome(true, stars, "Precision park completed!")
                            }
                        } else {
                            parkHoldSec = 0f
                        }
                    } else if (m.targetDistanceM > 0f && next.distanceTraveledM >= m.targetDistanceM) {
                        audio.triggerCoinChime()
                        val stars = computeStars(m, elapsedSec, next.collisionCount)
                        onMissionComplete(m, stars, elapsedSec.toDouble()) { g -> grantedCoins = g }
                        missionOutcome = MissionOutcome(true, stars, "Target distance reached!")
                    }
                }
            } else {
                audio.updateTelemetry(850f, car.enginePitchBase, false, 0f, false)
            }
            delay(delayMs)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (weather == WeatherMode.RAINY) {
            RainOverlay()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(10.dp)
        ) {
            // Top-Left: Circular Compass Minimap + Mission badge
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                CityMinimap(
                    vehicleState = vehicleState,
                    aiTraffic = physics.trafficCars,
                    activeMission = activeMission,
                    currentCpIdx = cpIdx
                )
                if (activeMission != null && gameMode != GameMode.PARKING) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1426).copy(alpha = 0.86f),
                        border = BorderStroke(1.2.dp, GoldAmber.copy(alpha = 0.78f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(activeMission.title, style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                            val objText = when {
                                activeMission.checkpoints.isNotEmpty() -> "Checkpoint ${cpIdx + 1}/${activeMission.checkpoints.size}"
                                activeMission.parkingBayX != 0f -> "Park in yellow bay"
                                else -> "${vehicleState.distanceTraveledM.toInt()}/${activeMission.targetDistanceM.toInt()} m"
                            }
                            Text(objText, style = MaterialTheme.typography.labelMedium, color = PlatinumText)
                            if (activeMission.timeLimitSec > 0) {
                                Text(
                                    "Time: ${(activeMission.timeLimitSec - elapsedSec).coerceAtLeast(0f).toInt()}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryCyan
                                )
                            }
                        }
                    }
                }
            }

            // Centered Top Banner for Parking Mode (matching reference Panel #18) or Refuel / Out of Fuel alert
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (gameMode == GameMode.PARKING && activeMission != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1426).copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, Color(0xFFFACC15))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.LocalParking, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(20.dp))
                            Text("PARKING MODE", style = MaterialTheme.typography.titleMedium, color = PlatinumText, fontWeight = FontWeight.Black)
                            val remain = (activeMission.timeLimitSec - elapsedSec).coerceAtLeast(0f).toInt()
                            val mm = remain / 60
                            val ss = remain % 60
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFACC15)) {
                                Text(
                                    "%02d:%02d".format(mm, ss),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF0A0F1C),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (vehicleState.refuelActive) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldGo.copy(alpha = 0.90f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = Color(0xFF052E16), modifier = Modifier.size(18.dp))
                            Text(
                                "REFUELING... ${vehicleState.fuelPercent.toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF052E16),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (vehicleState.fuelPercent <= 0.5f) {
                    Button(
                        onClick = { vehicleState = vehicleState.copy(fuelPercent = 100f) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("emergency_refuel_button")
                    ) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OUT OF FUEL — FREE REFILL", fontWeight = FontWeight.Bold)
                    }
                } else if (vehicleState.fuelPercent < 20f) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RacingCrimson.copy(alpha = 0.85f)
                    ) {
                        Text(
                            "LOW FUEL (${vehicleState.fuelPercent.toInt()}%) — Visit green petrol pump",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PlatinumText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Top-Right: Coins, Weather, Camera switch, Pause + Curved Tachometer Dial
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CoinBalancePill(coins = coins)
                    Surface(
                        onClick = onCycleWeather,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1426).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, AsphaltBorder),
                        modifier = Modifier.testTag("hud_weather_button")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WbSunny, contentDescription = "Cycle weather", tint = GoldAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(weather.label, style = MaterialTheme.typography.labelSmall, color = PlatinumText)
                        }
                    }
                    Surface(
                        onClick = {
                            cameraMode = if (cameraMode == CameraMode.CHASE) CameraMode.COCKPIT else CameraMode.CHASE
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1426).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.82f)),
                        modifier = Modifier.testTag("hud_camera_button")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, contentDescription = "Switch camera", tint = TelemetryCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(cameraMode.label, style = MaterialTheme.typography.labelSmall, color = PlatinumText)
                        }
                    }
                    IconButton(
                        onClick = { paused = true },
                        modifier = Modifier
                            .background(Color(0xFF0A1426).copy(alpha = 0.85f), CircleShape)
                            .testTag("hud_pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause", tint = PlatinumText)
                    }
                }

                SpeedometerDial(
                    speedKmh = vehicleState.speedKmh,
                    rpm = vehicleState.rpm,
                    gear = vehicleState.gear,
                    fuelPercent = vehicleState.fuelPercent,
                    refuelActive = vehicleState.refuelActive,
                    leftInd = vehicleState.leftIndicator,
                    rightInd = vehicleState.rightIndicator,
                    headlightsOn = vehicleState.headlightsOn
                )
            }

            // Bottom-Left: Steering Controls + Indicators/Hazards/Lights
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallToggleIcon(
                        label = "L",
                        active = vehicleState.leftIndicator,
                        activeColor = WarningOrange,
                        onClick = { vehicleState = vehicleState.copy(leftIndicator = !vehicleState.leftIndicator, rightIndicator = false) }
                    )
                    SmallToggleIcon(
                        label = "R",
                        active = vehicleState.rightIndicator,
                        activeColor = WarningOrange,
                        onClick = { vehicleState = vehicleState.copy(rightIndicator = !vehicleState.rightIndicator, leftIndicator = false) }
                    )
                    IconButton(
                        onClick = { vehicleState = vehicleState.copy(hazardsOn = !vehicleState.hazardsOn) },
                        modifier = Modifier.background(if (vehicleState.hazardsOn) RacingCrimson else Color(0xFF0A1426).copy(alpha = 0.82f), CircleShape)
                    ) { Icon(Icons.Default.Warning, contentDescription = "Hazards", tint = PlatinumText, modifier = Modifier.size(18.dp)) }
                    IconButton(
                        onClick = { vehicleState = vehicleState.copy(headlightsOn = !vehicleState.headlightsOn) },
                        modifier = Modifier.background(if (vehicleState.headlightsOn) GoldAmber else Color(0xFF0A1426).copy(alpha = 0.82f), CircleShape)
                    ) { Icon(Icons.Default.Highlight, contentDescription = "Headlights", tint = if (vehicleState.headlightsOn) AsphaltDeep else PlatinumText, modifier = Modifier.size(18.dp)) }
                }

                when (settings.controlMode) {
                    ControlMode.WHEEL -> TouchSteeringWheel(onSteerChanged = { wheelSteer = it })
                    ControlMode.TILT -> Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1426).copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, TelemetryCyan)
                    ) {
                        Text("TILT DEVICE TO STEER", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                    }
                    ControlMode.BUTTONS -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier
                                .size(66.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures(onPress = {
                                        steerLeftHeld = true
                                        try { awaitRelease() } finally { steerLeftHeld = false }
                                    })
                                },
                            shape = CircleShape,
                            color = Color(0xFF0A1426).copy(alpha = 0.84f),
                            border = BorderStroke(2.dp, Color(0xFFCBD5E1).copy(alpha = 0.8f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Steer left", tint = PlatinumText, modifier = Modifier.size(30.dp))
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(66.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures(onPress = {
                                        steerRightHeld = true
                                        try { awaitRelease() } finally { steerRightHeld = false }
                                    })
                                },
                            shape = CircleShape,
                            color = Color(0xFF0A1426).copy(alpha = 0.84f),
                            border = BorderStroke(2.dp, Color(0xFFCBD5E1).copy(alpha = 0.8f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Steer right", tint = PlatinumText, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }

            // Bottom-Right: Horn, Handbrake, Manual Gears, Ribbed Brake & Accelerator Pedals
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (settings.transmissionMode == TransmissionMode.MANUAL) {
                        Button(onClick = { pendingGearDown = true }, modifier = Modifier.height(48.dp)) { Text("G-") }
                        Button(onClick = { pendingGearUp = true }, modifier = Modifier.height(48.dp)) { Text("G+") }
                    }
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .width(62.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onPress = {
                                    hornHeld = true
                                    try { awaitRelease() } finally { hornHeld = false }
                                })
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (hornHeld) GoldAmber else Color(0xFF0A1426).copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, GoldAmber)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Campaign, contentDescription = "Horn", tint = if (hornHeld) AsphaltDeep else GoldAmber)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .width(74.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onPress = {
                                    handbrakeHeld = true
                                    try { awaitRelease() } finally { handbrakeHeld = false }
                                })
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (handbrakeHeld) RacingCrimson else Color(0xFF0A1426).copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, RacingCrimson)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("HOLD P", style = MaterialTheme.typography.labelSmall, color = PlatinumText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldPedalButton("BRAKE", RacingCrimson, height = 84.dp, width = 68.dp, onPressChanged = { brakeHeld = it })
                    HoldPedalButton("GAS", EmeraldGo, height = 112.dp, width = 66.dp, onPressChanged = { throttleHeld = it })
                }
            }
        }
    }

    // Pause Dialog matching reference Panel #14
    if (paused) {
        AlertDialog(
            onDismissRequest = { paused = false },
            containerColor = Color(0xFF0B1426),
            title = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("PAUSED", style = MaterialTheme.typography.headlineLarge, color = PlatinumText, fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${car.name} • ${"%.2f".format(vehicleState.distanceTraveledM / 1000f)} km • Fuel ${vehicleState.fuelPercent.toInt()}%",
                        color = SteelMuted
                    )
                    Button(
                        onClick = { paused = false },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = PlatinumText)
                    ) { Text("Resume", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { paused = false; onOpenSettings() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = PlatinumText)
                    ) { Text("Settings", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { paused = false; onExitToMenu() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED), contentColor = PlatinumText)
                    ) { Text("Main Menu", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { paused = false; onExitToMenu() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = PlatinumText)
                    ) { Text("Quit Game", fontWeight = FontWeight.Bold) }
                }
            },
            confirmButton = {}
        )
    }

    // Mission Completed / Failed Dialog
    val outcome = missionOutcome
    if (outcome != null && activeMission != null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = Color(0xFF0B1426),
            title = {
                Text(
                    if (outcome.success) "MISSION COMPLETED!" else "MISSION FAILED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (outcome.success) GoldAmber else RacingCrimson,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (outcome.success) {
                        StarRatingRow(stars = outcome.stars, size = 34.dp)
                        Text(
                            if (grantedCoins > 0) "+%,d VIRTUAL COINS".format(grantedCoins)
                            else "Reward already claimed earlier!",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (grantedCoins > 0) GoldAmber else EmeraldGo
                        )
                    }
                    Text(outcome.message, color = SteelMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = onExitToMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF0A0F1C)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("OK", fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
private fun SmallToggleIcon(label: String, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) activeColor else Color(0xFF0A1426).copy(alpha = 0.82f),
        border = BorderStroke(1.dp, if (active) PlatinumText else AsphaltBorder)
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) AsphaltDeep else PlatinumText, fontWeight = FontWeight.Bold)
        }
    }
}

private data class MissionOutcome(val success: Boolean, val stars: Int, val message: String)

private fun computeStars(m: MissionSpec, elapsedSec: Float, hits: Int): Int {
    var stars = 3
    if (hits > 0) stars -= 1
    if (m.timeLimitSec > 0 && elapsedSec > m.timeLimitSec * 0.75f) stars -= 1
    return stars.coerceIn(1, 3)
}
