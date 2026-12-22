package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.WeatherMode
import com.example.ui.components.AhxanLogoLockup
import com.example.ui.components.CoinBalancePill
import com.example.ui.theme.AsphaltBorder
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.TelemetryCyan

@Composable
fun MainMenuScreen(
    profile: UserProfile,
    weather: WeatherMode,
    onCycleWeather: () -> Unit,
    onPlayClick: () -> Unit,
    onMultiplayerClick: () -> Unit,
    onGarageClick: () -> Unit,
    onCollectionClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onExitConfirmed: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    val selectedCar = VehicleCatalog.byId(profile.selectedVehicleId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        AsphaltDeep.copy(alpha = 0.80f),
                        Color.Transparent,
                        AsphaltDeep.copy(alpha = 0.55f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(18.dp)
    ) {
        // Top status bar: Wallet & Weather quick toggle
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AhxanLogoLockup(compact = true)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onCycleWeather,
                    shape = RoundedCornerShape(24.dp),
                    color = AsphaltSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AsphaltBorder),
                    modifier = Modifier.testTag("menu_weather_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.WbSunny, contentDescription = "Weather", tint = GoldAmber, modifier = Modifier.size(18.dp))
                        Text(weather.label, style = MaterialTheme.typography.labelMedium, color = PlatinumText)
                    }
                }
                CoinBalancePill(coins = profile.coins)
            }
        }

        // Left navigation stack (matching reference design)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(top = 68.dp, bottom = 12.dp)
                .width(248.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary Play CTA
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("menu_play_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PLAY", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            MenuActionRow("Multiplayer", Icons.Default.Groups, TelemetryCyan, "menu_multiplayer_button", onMultiplayerClick)
            MenuActionRow("Garage", Icons.Default.Build, GoldAmber, "menu_garage_button", onGarageClick)
            MenuActionRow("Car Collection", Icons.Default.DirectionsCar, PlatinumText, "menu_collection_button", onCollectionClick)
            MenuActionRow("Missions", Icons.Default.EmojiEvents, GoldAmber, "menu_missions_button", onMissionsClick)
            MenuActionRow("Profile", Icons.Default.Person, TelemetryCyan, "menu_profile_button", onProfileClick)
            MenuActionRow("Settings", Icons.Default.Settings, SteelMuted, "menu_settings_button", onSettingsClick)
            MenuActionRow("Exit", Icons.AutoMirrored.Filled.ExitToApp, RacingCrimson, "menu_exit_button") {
                showExitDialog = true
            }
        }

        // Bottom-right selected vehicle showcase chip
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 6.dp),
            shape = RoundedCornerShape(14.dp),
            color = AsphaltSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("ACTIVE VEHICLE", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                Text(selectedCar.name, style = MaterialTheme.typography.titleLarge, color = PlatinumText)
                Text(
                    "${selectedCar.segment} • ${selectedCar.topSpeedKmh.toInt()} km/h",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelMuted
                )
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = AsphaltSurface,
            title = { Text("Exit Ahxan Drive?", color = PlatinumText) },
            text = { Text("Your profile, cars, and virtual coins are safely synced.", color = SteelMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson)
                ) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Stay", color = PlatinumText)
                }
            }
        )
    }
}

@Composable
private fun MenuActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = AsphaltSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, AsphaltBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = PlatinumText)
        }
    }
}

@Composable
fun PlayMenuScreen(
    coins: Int,
    onFreeDrive: () -> Unit,
    onParkingMode: () -> Unit,
    onMissions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.78f))
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp).testTag("play_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back", color = PlatinumText)
                    }
                    Text("PLAY MODE", style = MaterialTheme.typography.headlineLarge, color = PlatinumText)
                }
                CoinBalancePill(coins = coins)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayModeCard(
                    title = "Free Drive",
                    subtitle = "Explore the Indian open-world city with live AI traffic & weather",
                    icon = Icons.Default.Explore,
                    accent = TelemetryCyan,
                    tag = "mode_free_drive",
                    onClick = onFreeDrive,
                    modifier = Modifier.weight(1f)
                )
                PlayModeCard(
                    title = "Parking Mode",
                    subtitle = "Practice precision parking inside marked yellow city bays",
                    icon = Icons.Default.LocalParking,
                    accent = EmeraldGo,
                    tag = "mode_parking",
                    onClick = onParkingMode,
                    modifier = Modifier.weight(1f)
                )
                PlayModeCard(
                    title = "Missions",
                    subtitle = "Complete deliveries, checkpoints & trials for virtual coins",
                    icon = Icons.Default.EmojiEvents,
                    accent = GoldAmber,
                    tag = "mode_missions",
                    onClick = onMissions,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(210.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = AsphaltSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted, maxLines = 3)
            }
        }
    }
}
