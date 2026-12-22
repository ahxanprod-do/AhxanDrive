package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MultiplayerRoom
import com.example.data.model.RoomPlayerState
import com.example.data.model.UiState
import com.example.data.model.VehicleCatalog
import com.example.data.model.WeatherMode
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
fun MultiplayerMenuScreen(
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onRoomList: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.86f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.5.dp, TelemetryCyan.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Public, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(44.dp))
                Text("ONLINE MULTIPLAYER", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                Text("Drive together in real time using 6-character room codes powered by Cloud Firestore.", style = MaterialTheme.typography.bodyMedium, color = SteelMuted)

                Button(
                    onClick = onCreateRoom,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mp_create_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = AsphaltDeep)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CREATE ROOM", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onJoinRoom,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mp_join_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("JOIN BY CODE", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onRoomList,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mp_list_button")
                ) {
                    Icon(Icons.Default.List, contentDescription = null, tint = PlatinumText)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PUBLIC ROOM LIST", color = PlatinumText)
                }
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = SteelMuted)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back", color = SteelMuted)
                }
            }
        }
    }
}

@Composable
fun CreateRoomScreen(
    onCreateConfirmed: (isPublic: Boolean, maxPlayers: Int, weather: WeatherMode) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var isPublic by remember { mutableStateOf(true) }
    var maxPlayers by remember { mutableIntStateOf(8) }
    var weather by remember { mutableStateOf(WeatherMode.SUNNY) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("CREATE ROOM", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isPublic) "Public Room (listed)" else "Private Room (code only)", color = PlatinumText)
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
                Text("Max Players: $maxPlayers", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 6, 8).forEach { cap ->
                        FilterChip(
                            selected = maxPlayers == cap,
                            onClick = { maxPlayers = cap },
                            label = { Text("$cap") }
                        )
                    }
                }
                Text("Weather", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeatherMode.entries.forEach { w ->
                        FilterChip(
                            selected = weather == w,
                            onClick = { weather = w },
                            label = { Text(w.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back", color = PlatinumText) }
                    Button(
                        onClick = { onCreateConfirmed(isPublic, maxPlayers, weather) },
                        modifier = Modifier.weight(1.5f).height(48.dp).testTag("confirm_create_room_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = AsphaltDeep)
                    ) { Text("CREATE & OPEN", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun JoinRoomScreen(
    onJoin: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var code by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(20.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("JOIN ROOM", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 6) code = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                    label = { Text("6-Character Room Code") },
                    placeholder = { Text("e.g. A7K92P") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("room_code_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back", color = PlatinumText) }
                    Button(
                        onClick = { onJoin(code) },
                        enabled = code.length == 6,
                        modifier = Modifier.weight(1.5f).height(48.dp).testTag("confirm_join_room_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                    ) { Text("JOIN", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun PublicRoomListScreen(
    roomsState: UiState<List<MultiplayerRoom>>,
    onJoinRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back", color = PlatinumText)
                }
                Text("PUBLIC ROOMS", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
            }
            Spacer(modifier = Modifier.height(12.dp))
            when (roomsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAmber)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(roomsState.message, color = RacingCrimson)
                }
                is UiState.Success -> {
                    if (roomsState.data.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = SteelMuted, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No open public rooms yet. Create one to invite friends!", color = SteelMuted)
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(roomsState.data, key = { it.roomCode }) { room ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onJoinRoom(room.roomCode) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = AsphaltSurface,
                                    border = BorderStroke(1.dp, AsphaltBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Room ${room.roomCode}", style = MaterialTheme.typography.titleLarge, color = GoldAmber)
                                            Text("Host: ${room.hostName} • ${room.weather}", style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                                        }
                                        Text(
                                            "${room.memberUids.size}/${room.maxPlayers} • ${room.status}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (room.status == "WAITING") EmeraldGo else TelemetryCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomLobbyScreen(
    room: MultiplayerRoom?,
    players: List<RoomPlayerState>,
    currentUserId: String,
    onCopyToast: (String) -> Unit,
    onChangeWeather: (WeatherMode) -> Unit,
    onKickPlayer: (String) -> Unit,
    onStartGame: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    BackHandler { onLeaveRoom() }
    val context = LocalContext.current
    val isHost = room?.hostUid == currentUserId

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (room == null) {
            CircularProgressIndicator(color = GoldAmber)
            return@Box
        }
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp),
            shape = RoundedCornerShape(20.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.5.dp, GoldAmber.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        Text(room.roomCode, style = MaterialTheme.typography.displayMedium, color = GoldAmber, letterSpacing = 4.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                            onCopyToast("Copied code ${room.roomCode}")
                        }) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy room code", tint = TelemetryCyan) }
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Join my Ahxan Drive room! Code: ${room.roomCode}")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Room Code"))
                        }) { Icon(Icons.Default.Share, contentDescription = "Share room code", tint = PlatinumText) }
                    }
                }

                Text("Players: ${room.memberUids.size}/${room.maxPlayers} • Status: ${room.status}", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)

                if (isHost) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeatherMode.entries.forEach { w ->
                            FilterChip(
                                selected = room.weather == w.name,
                                onClick = { onChangeWeather(w) },
                                label = { Text(w.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(players, key = { it.playerId }) { p ->
                        val carName = VehicleCatalog.byId(p.vehicleId).name
                        Surface(shape = RoundedCornerShape(10.dp), color = AsphaltDeep) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "${p.displayName}${if (p.playerId == room.hostUid) " (Host)" else ""}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (p.playerId == room.hostUid) GoldAmber else PlatinumText
                                    )
                                    Text("$carName • ${p.plateText}", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                                }
                                if (isHost && p.playerId != currentUserId) {
                                    IconButton(onClick = { onKickPlayer(p.playerId) }) {
                                        Icon(Icons.Default.PersonRemove, contentDescription = "Remove player", tint = RacingCrimson)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onLeaveRoom,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson)
                    ) { Text("LEAVE ROOM", fontWeight = FontWeight.Bold) }
                    if (isHost || room.status == "RACING") {
                        Button(
                            onClick = onStartGame,
                            modifier = Modifier.weight(1.4f).height(50.dp).testTag("start_mp_game_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = AsphaltDeep)
                        ) { Text(if (room.status == "RACING") "JOIN DRIVE" else "START GAME", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
