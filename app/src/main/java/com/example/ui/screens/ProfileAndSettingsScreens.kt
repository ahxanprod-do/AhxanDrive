package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ControlMode
import com.example.data.model.GameSettings
import com.example.data.model.GraphicsQuality
import com.example.data.model.TransmissionMode
import com.example.data.model.UserProfile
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
fun ProfileScreen(
    profile: UserProfile,
    onSaveIdentity: (String, Int) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var avatarIdx by remember(profile.avatarIndex) { mutableIntStateOf(profile.avatarIndex) }
    var showResetDialog by remember { mutableStateOf(false) }
    val avatarColors = listOf(GoldAmber, TelemetryCyan, RacingCrimson, EmeraldGo, Color(0xFFA855F7), Color(0xFFF97316))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B18).copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0B1426),
            border = BorderStroke(1.2.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DRIVER PROFILE (OFFLINE)", style = MaterialTheme.typography.headlineMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(avatarColors[avatarIdx % avatarColors.size].copy(alpha = 0.25f))
                            .border(2.dp, avatarColors[avatarIdx % avatarColors.size], CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = avatarColors[avatarIdx % avatarColors.size], modifier = Modifier.size(36.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = PlatinumText, fontWeight = FontWeight.Bold)
                        Text("ID: #${profile.driverId}", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                        Text("Lv. ${profile.level} • ${profile.xp % 1000}/1000 XP", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                        LinearProgressIndicator(
                            progress = { (profile.xp % 1000) / 1000f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFFFACC15),
                            trackColor = AsphaltBorder
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    avatarColors.forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(col.copy(alpha = 0.35f))
                                .border(if (avatarIdx == idx) 3.dp else 1.dp, if (avatarIdx == idx) PlatinumText else AsphaltBorder, CircleShape)
                                .clickable { avatarIdx = idx }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Driver Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Missions", "${profile.missionsCompleted}", Icons.Default.EmojiEvents, Modifier.weight(1f))
                    StatTile("Distance", "${"%.2f".format(profile.distanceKm)} km", Icons.Default.Speed, Modifier.weight(1f))
                    StatTile("Cars", "${profile.ownedVehicleIds.size}", Icons.Default.DirectionsCar, Modifier.weight(1f))
                    StatTile("Coins", "%,d".format(profile.coins), Icons.Default.Star, Modifier.weight(1f))
                }

                Text(
                    "All progress, vehicles, upgrades, and virtual coins are stored locally on your device. No login or internet required.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveIdentity(name, avatarIdx) },
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("save_profile_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = PlatinumText)
                    ) { Text("Save Profile", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("reset_progress_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = PlatinumText)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Progress", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = AsphaltSurface,
            title = { Text("Reset Local Progress?", color = PlatinumText, fontWeight = FontWeight.Bold) },
            text = { Text("This resets coins, unlocked cars, upgrades, and mission history stored on this device back to starter defaults.", color = SteelMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson, contentColor = PlatinumText)
                ) { Text("Reset Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel", color = PlatinumText) }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = AsphaltDeep) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = GoldAmber, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.labelMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
        }
    }
}

private data class SettingsCategory(val label: String, val icon: ImageVector)

@Composable
fun SettingsScreen(
    current: GameSettings,
    onSave: (GameSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var draft by remember(current) { mutableStateOf(current) }
    var activeCat by remember { mutableIntStateOf(0) }

    val categories = remember {
        listOf(
            SettingsCategory("Graphics", Icons.Default.Tune),
            SettingsCategory("Controls", Icons.Default.Gamepad),
            SettingsCategory("Audio", Icons.Default.VolumeUp),
            SettingsCategory("Language", Icons.Default.Language)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B18).copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0B1426),
            border = BorderStroke(1.2.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", color = PlatinumText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Left category rail + Right settings panel matching reference Panel #13
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(
                        modifier = Modifier.width(150.dp).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEachIndexed { idx, cat ->
                            val selected = activeCat == idx
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable { activeCat = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFFFACC15) else Color(0xFF0F1A30),
                                border = BorderStroke(1.dp, if (selected) Color(0xFFFACC15) else AsphaltBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(cat.icon, contentDescription = null, tint = if (selected) Color(0xFF0A0F1C) else GoldAmber, modifier = Modifier.size(20.dp))
                                    Text(cat.label, style = MaterialTheme.typography.titleSmall, color = if (selected) Color(0xFF0A0F1C) else PlatinumText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF080F1E), RoundedCornerShape(12.dp))
                            .border(1.dp, AsphaltBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeCat) {
                            0 -> {
                                Text("Graphics Quality", style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GraphicsQuality.entries.forEach { q ->
                                        FilterChip(
                                            selected = draft.graphicsQuality == q,
                                            onClick = { draft = draft.copy(graphicsQuality = q) },
                                            label = { Text(q.label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFACC15), selectedLabelColor = Color(0xFF0A0F1C))
                                        )
                                    }
                                }
                                Text("FPS Limit", style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(30, 60).forEach { fps ->
                                        FilterChip(
                                            selected = draft.fpsLimit == fps,
                                            onClick = { draft = draft.copy(fpsLimit = fps) },
                                            label = { Text("$fps FPS") },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFACC15), selectedLabelColor = Color(0xFF0A0F1C))
                                        )
                                    }
                                }
                                SliderRow("Chase Camera Distance (${"%.1f".format(draft.cameraDistance)}m)", (draft.cameraDistance - 5f) / 6f) {
                                    draft = draft.copy(cameraDistance = 5f + it * 6f)
                                }
                                ToggleRow("Reduced Motion (Intro/UI)", draft.reducedMotion) { draft = draft.copy(reducedMotion = it) }
                            }
                            1 -> {
                                Text("Steering Controls", style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ControlMode.entries.forEach { cm ->
                                        FilterChip(
                                            selected = draft.controlMode == cm,
                                            onClick = { draft = draft.copy(controlMode = cm) },
                                            label = { Text(cm.label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFACC15), selectedLabelColor = Color(0xFF0A0F1C))
                                        )
                                    }
                                }
                                Text("Transmission", style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TransmissionMode.entries.forEach { tm ->
                                        FilterChip(
                                            selected = draft.transmissionMode == tm,
                                            onClick = { draft = draft.copy(transmissionMode = tm) },
                                            label = { Text(tm.label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFACC15), selectedLabelColor = Color(0xFF0A0F1C))
                                        )
                                    }
                                }
                                SliderRow("Steering Sensitivity", draft.steeringSensitivity) { draft = draft.copy(steeringSensitivity = it) }
                                ToggleRow("Invert Camera", draft.invertCamera) { draft = draft.copy(invertCamera = it) }
                                ToggleRow("Vibration Feedback", draft.vibrationEnabled) { draft = draft.copy(vibrationEnabled = it) }
                            }
                            2 -> {
                                SliderRow("Engine Volume", draft.engineVolume) { draft = draft.copy(engineVolume = it) }
                                SliderRow("Music Volume", draft.musicVolume) { draft = draft.copy(musicVolume = it) }
                                SliderRow("SFX Volume", draft.sfxVolume) { draft = draft.copy(sfxVolume = it) }
                            }
                            3 -> {
                                Text("Game Language", style = MaterialTheme.typography.labelLarge, color = GoldAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = draft.language == lang,
                                            onClick = { draft = draft.copy(language = lang) },
                                            label = { Text(lang.label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFACC15), selectedLabelColor = Color(0xFF0A0F1C))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { draft = GameSettings(hasSeenIntro = true) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Reset", color = PlatinumText) }
                    Button(
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1.6f).height(48.dp).testTag("save_settings_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = AsphaltDeep)
                    ) { Text("Save", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = PlatinumText)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF38BDF8), activeTrackColor = Color(0xFF38BDF8))
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PlatinumText)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
