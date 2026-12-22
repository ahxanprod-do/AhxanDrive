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
                        Color(0xFF060B18).copy(alpha = 0.84f),
                        Color(0xFF060B18).copy(alpha = 0.25f),
                        Color(0xFF060B18).copy(alpha = 0.35f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        // Top-right HUD status: Weather toggle & Offline Coins
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onCycleWeather,
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0A1426).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color(0xFF64748B).copy(alpha = 0.65f)),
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

        // Left Sidebar Menu matching reference Panel #2
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(236.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AhxanLogoLockup(compact = true)
            Spacer(modifier = Modifier.height(2.dp))

            // Primary bright amber-yellow PLAY button
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("menu_play_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFACC15),
                    contentColor = Color(0xFF0A0F1C)
                )
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }

            MenuActionRow("Garage", Icons.Default.Build, GoldAmber, "menu_garage_button", onGarageClick)
            MenuActionRow("Car Collection", Icons.Default.DirectionsCar, PlatinumText, "menu_collection_button", onCollectionClick)
            MenuActionRow("Missions", Icons.Default.EmojiEvents, GoldAmber, "menu_missions_button", onMissionsClick)
            MenuActionRow("Settings", Icons.Default.Settings, SteelMuted, "menu_settings_button", onSettingsClick)
            MenuActionRow("Profile", Icons.Default.Person, TelemetryCyan, "menu_profile_button", onProfileClick)
            MenuActionRow("Exit", Icons.AutoMirrored.Filled.ExitToApp, RacingCrimson, "menu_exit_button") {
                showExitDialog = true
            }
        }

        // Bottom-right Active Vehicle info pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0A1426).copy(alpha = 0.88f),
            border = BorderStroke(1.dp, Color(0xFF64748B).copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("OFFLINE • SINGLE PLAYER", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                Text(selectedCar.name, style = MaterialTheme.typography.titleLarge, color = PlatinumText, fontWeight = FontWeight.Bold)
                Text(
                    "${selectedCar.segment} • ${selectedCar.topSpeedKmh.toInt()} km/h",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelMuted
                )
            }
        }
    }

    // Exit Confirmation matching reference Panel #15 (Blue Cancel / Red Exit)
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF0B1426),
            title = {
                Text("Exit Game?", style = MaterialTheme.typography.headlineMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Are you sure you want to exit? Your progress, cars, and virtual coins are saved locally on this device.",
                    color = SteelMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = PlatinumText),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("Exit", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Button(
                    onClick = { showExitDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = PlatinumText),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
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
        color = Color(0xFF0B1528).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = PlatinumText, fontWeight = FontWeight.SemiBold)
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
            .background(Color(0xFF060B18).copy(alpha = 0.80f))
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.height(48.dp).testTag("play_back_button"),
                        border = BorderStroke(1.dp, AsphaltBorder)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back", color = PlatinumText)
                    }
                    Text("PLAY MENU", style = MaterialTheme.typography.headlineLarge, color = PlatinumText, fontWeight = FontWeight.Bold)
                }
                CoinBalancePill(coins = coins)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PlayModeCard(
                    title = "Free Drive\n(Open World)",
                    subtitle = "Explore the golden-hour Indian city, petrol pump, flyover & traffic",
                    icon = Icons.Default.Explore,
                    accent = TelemetryCyan,
                    tag = "mode_free_drive",
                    onClick = onFreeDrive,
                    modifier = Modifier.weight(1f)
                )
                PlayModeCard(
                    title = "Parking\nMode",
                    subtitle = "Precision parking between orange-white cones inside yellow bays",
                    icon = Icons.Default.LocalParking,
                    accent = Color(0xFFFACC15),
                    tag = "mode_parking",
                    onClick = onParkingMode,
                    modifier = Modifier.weight(1f)
                )
                PlayModeCard(
                    title = "Missions &\nChallenges",
                    subtitle = "Deliveries, checkpoints & daily drives for offline coin rewards",
                    icon = Icons.Default.EmojiEvents,
                    accent = EmeraldGo,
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
            .height(216.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0A1426).copy(alpha = 0.92f),
        border = BorderStroke(1.8.dp, accent.copy(alpha = 0.78f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.22f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = PlatinumText, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted, maxLines = 3)
            }
        }
    }
}
