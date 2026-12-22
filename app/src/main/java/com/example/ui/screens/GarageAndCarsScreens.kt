package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TireRepair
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PaintFinish
import com.example.data.model.UserProfile
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.VehicleSpec
import com.example.ui.components.CoinBalancePill
import com.example.ui.theme.AsphaltBorder
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltSurfaceHigh
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.TelemetryCyan

@Composable
fun CarCollectionScreen(
    profile: UserProfile,
    onSelectInspect: (VehicleSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B18).copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", color = PlatinumText)
                    }
                    Text(
                        "CAR COLLECTION (${VehicleCatalog.all.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlatinumText,
                        fontWeight = FontWeight.Bold
                    )
                }
                CoinBalancePill(coins = profile.coins)
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Glossy 3-column landscape grid matching reference Panel #11
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(VehicleCatalog.all, key = { it.id }) { car ->
                    val owned = profile.ownedVehicleIds.contains(car.id)
                    val active = profile.selectedVehicleId == car.id
                    val paintCol = parseColorSafe(car.defaultPaintHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .testTag("car_card_${car.id}")
                            .clickable { onSelectInspect(car) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0B1426),
                        border = BorderStroke(
                            if (active) 2.2.dp else 1.dp,
                            if (active) Color(0xFFFACC15) else if (owned) TelemetryCyan.copy(alpha = 0.6f) else AsphaltBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(paintCol.copy(alpha = 0.24f), Color.Transparent)
                                    )
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(paintCol)
                                        .border(1.2.dp, PlatinumText.copy(alpha = 0.6f), CircleShape)
                                )
                                if (active) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFACC15)) {
                                        Text(
                                            "ACTIVE",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF0A0F1C),
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                } else if (owned) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Owned", tint = EmeraldGo, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SteelMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column {
                                Text(car.name, style = MaterialTheme.typography.titleMedium, color = PlatinumText, maxLines = 1, fontWeight = FontWeight.Bold)
                                Text(car.segment, style = MaterialTheme.typography.labelSmall, color = SteelMuted, maxLines = 1)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${car.topSpeedKmh.toInt()} km/h", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                                Text(
                                    text = if (owned) "Owned" else "%,d".format(car.price),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (owned) EmeraldGo else GoldAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CarDetailScreen(
    car: VehicleSpec,
    profile: UserProfile,
    onSelect: () -> Unit,
    onBuyConfirmed: () -> Unit,
    onOpenGarage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val owned = profile.ownedVehicleIds.contains(car.id)
    var showBuyConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B18).copy(alpha = 0.45f))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back", color = PlatinumText)
            }
            CoinBalancePill(coins = profile.coins)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(340.dp)
                .padding(top = 54.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0B1426).copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, AsphaltBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(car.name, style = MaterialTheme.typography.headlineMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
                Text("${car.segment} • ${car.gears}-Speed • ${car.interior.variantLabel}", style = MaterialTheme.typography.labelMedium, color = GoldAmber)

                StatBar("Top Speed", "${car.topSpeedKmh.toInt()} km/h", car.topSpeedKmh / 290f, TelemetryCyan)
                StatBar("Acceleration", "${"%.1f".format(car.accelForce)}", car.accelForce / 18f, GoldAmber)
                StatBar("Braking", "${"%.1f".format(car.brakeForce)}", car.brakeForce / 24f, EmeraldGo)
                StatBar("Grip & Handling", "${(car.grip * 100).toInt()}%", car.grip, RacingCrimson)

                Surface(shape = RoundedCornerShape(10.dp), color = AsphaltSurfaceHigh) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("MODEL-SPECIFIC 3D RHD INTERIOR", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(car.interior.interiorNote, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    }
                }

                if (owned) {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("select_car_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF0A0F1C))
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (profile.selectedVehicleId == car.id) "SELECTED" else "SELECT CAR", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenGarage,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = PlatinumText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CUSTOMIZE IN GARAGE", color = PlatinumText)
                    }
                } else {
                    val canAfford = profile.coins >= car.price
                    Button(
                        onClick = { showBuyConfirm = true },
                        enabled = canAfford,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_car_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = AsphaltDeep)
                    ) {
                        Text(
                            if (canAfford) "UNLOCK • %,d COINS".format(car.price)
                            else "NEED %,d COINS".format(car.price),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showBuyConfirm) {
        AlertDialog(
            onDismissRequest = { showBuyConfirm = false },
            containerColor = AsphaltSurface,
            title = { Text("Unlock ${car.name}?", color = PlatinumText) },
            text = { Text("Spend %,d virtual coins to add ${car.name} to your offline garage?".format(car.price), color = SteelMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showBuyConfirm = false
                        onBuyConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = AsphaltDeep)
                ) { Text("Confirm Purchase") }
            },
            dismissButton = {
                TextButton(onClick = { showBuyConfirm = false }) { Text("Cancel", color = PlatinumText) }
            }
        )
    }
}

private data class GarageCategory(val label: String, val icon: ImageVector)

@Composable
fun GarageScreen(
    car: VehicleSpec,
    ownedVehicles: List<VehicleSpec>,
    selectedVehicleId: String,
    saved: VehicleCustomization,
    coins: Int,
    onSwitchGarageCar: (VehicleSpec) -> Unit,
    onSelectActiveCar: () -> Unit,
    onPreviewChanged: (VehicleCustomization) -> Unit,
    onOrbitDrag: (dx: Float, dy: Float) -> Unit,
    onApplyPurchase: (VehicleCustomization, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val categories = remember {
        listOf(
            GarageCategory("Cars", Icons.Default.DirectionsCar),
            GarageCategory("Colors", Icons.Default.Palette),
            GarageCategory("Wheels", Icons.Default.TireRepair),
            GarageCategory("Plate", Icons.Default.Pin),
            GarageCategory("Interior", Icons.Default.EventSeat),
            GarageCategory("Tune", Icons.Default.Speed)
        )
    }

    var draft by remember(saved, car.id) { mutableStateOf(saved) }
    var activeCat by remember { mutableIntStateOf(0) }
    var showConfirm by remember { mutableStateOf(false) }

    val paintCost = if (draft.paintHex != saved.paintHex) 500 else 0
    val finishCost = if (draft.finish != saved.finish) {
        PaintFinish.entries.firstOrNull { it.name == draft.finish }?.price ?: 0
    } else 0
    val rimCost = if (draft.rimStyle != saved.rimStyle) 600 else 0
    val trimCost = if (draft.interiorTrim != saved.interiorTrim) 700 else 0
    val plateCost = if (draft.plateText != saved.plateText) 300 else 0
    val upgradeCost = ((draft.engineLv - saved.engineLv).coerceAtLeast(0) +
        (draft.brakeLv - saved.brakeLv).coerceAtLeast(0) +
        (draft.handlingLv - saved.handlingLv).coerceAtLeast(0) +
        (draft.suspensionLv - saved.suspensionLv).coerceAtLeast(0)) * 900
    val totalCost = paintCost + finishCost + rimCost + trimCost + plateCost + upgradeCost
    val hasChanges = draft != saved

    fun updateDraft(updated: VehicleCustomization) {
        draft = updated
        onPreviewChanged(updated)
    }

    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        // Full-screen interactive 3D drag-to-orbit turntable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onOrbitDrag(drag.x * 0.45f, drag.y * 0.25f)
                    }
                }
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF0A1426).copy(alpha = 0.85f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back", color = PlatinumText)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0A1426).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AsphaltBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(car.name, style = MaterialTheme.typography.titleMedium, color = PlatinumText, fontWeight = FontWeight.Bold)
                        Text("Drag showroom to rotate 360°", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    }
                }
            }
            CoinBalancePill(coins = coins)
        }

        // Left-side vertical category rail matching reference Panel #10
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp, top = 64.dp, bottom = 14.dp)
                .width(126.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEachIndexed { idx, cat ->
                val selected = activeCat == idx
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("garage_cat_${cat.label.lowercase()}")
                        .clickable { activeCat = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFFFACC15) else Color(0xFF0A1426).copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, if (selected) Color(0xFFFACC15) else AsphaltBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            cat.icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF0A0F1C) else GoldAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF0A0F1C) else PlatinumText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Compact Bottom-Center / Right Options Tray leaving center 3D car prominently visible
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 152.dp, end = 176.dp, bottom = 14.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0A1426).copy(alpha = 0.90f),
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (activeCat) {
                    0 -> {
                        Text("Owned Vehicles (${ownedVehicles.size})", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ownedVehicles, key = { it.id }) { v ->
                                val isShowing = v.id == car.id
                                FilterChip(
                                    selected = isShowing,
                                    onClick = { onSwitchGarageCar(v) },
                                    label = { Text(v.name, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFACC15),
                                        selectedLabelColor = Color(0xFF0A0F1C)
                                    )
                                )
                            }
                        }
                    }
                    1 -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            items(VehicleCatalog.paintSwatches) { (hex, _) ->
                                val selected = draft.paintHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(parseColorSafe(hex))
                                        .border(if (selected) 3.dp else 1.2.dp, if (selected) Color(0xFFFACC15) else AsphaltBorder, CircleShape)
                                        .clickable { updateDraft(draft.copy(paintHex = hex)) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PaintFinish.entries) { fin ->
                                FilterChip(
                                    selected = draft.finish == fin.name,
                                    onClick = { updateDraft(draft.copy(finish = fin.name)) },
                                    label = { Text("${fin.label}${if (fin.price > 0) " (${fin.price})" else ""}") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldAmber, selectedLabelColor = AsphaltDeep)
                                )
                            }
                        }
                    }
                    2 -> {
                        Text("Wheel Rims (600 coins)", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VehicleCatalog.rimStyleNames.size) { idx ->
                                FilterChip(
                                    selected = draft.rimStyle == idx,
                                    onClick = { updateDraft(draft.copy(rimStyle = idx)) },
                                    label = { Text(VehicleCatalog.rimStyleNames[idx]) }
                                )
                            }
                        }
                    }
                    3 -> {
                        OutlinedTextField(
                            value = draft.plateText,
                            onValueChange = { if (it.length <= 12) updateDraft(draft.copy(plateText = it.uppercase())) },
                            label = { Text("Indian Number Plate (300 coins)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    4 -> {
                        Text("Interior Trim (700 coins)", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VehicleCatalog.interiorTrimNames.size) { idx ->
                                FilterChip(
                                    selected = draft.interiorTrim == idx,
                                    onClick = { updateDraft(draft.copy(interiorTrim = idx)) },
                                    label = { Text(VehicleCatalog.interiorTrimNames[idx]) }
                                )
                            }
                        }
                    }
                    5 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CompactUpgrade("ENG", draft.engineLv, saved.engineLv, Modifier.weight(1f)) { updateDraft(draft.copy(engineLv = it)) }
                            CompactUpgrade("BRK", draft.brakeLv, saved.brakeLv, Modifier.weight(1f)) { updateDraft(draft.copy(brakeLv = it)) }
                            CompactUpgrade("HND", draft.handlingLv, saved.handlingLv, Modifier.weight(1f)) { updateDraft(draft.copy(handlingLv = it)) }
                            CompactUpgrade("SUS", draft.suspensionLv, saved.suspensionLv, Modifier.weight(1f)) { updateDraft(draft.copy(suspensionLv = it)) }
                        }
                    }
                }
            }
        }

        // Bottom-Right glossy yellow CTA matching reference Panel #10 ("Select Car" / "Apply")
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 14.dp)
                .width(154.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasChanges) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0A1426).copy(alpha = 0.88f)
                ) {
                    Text(
                        if (totalCost == 0) "Free change" else "Cost: %,d".format(totalCost),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = {
                        if (totalCost > 0) showConfirm = true
                        else onApplyPurchase(draft, 0)
                    },
                    enabled = coins >= totalCost,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_custom_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF0A0F1C))
                ) {
                    Text("APPLY", fontWeight = FontWeight.Black)
                }
            } else {
                Button(
                    onClick = onSelectActiveCar,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("garage_select_car_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF0A0F1C))
                ) {
                    Text(
                        if (selectedVehicleId == car.id) "SELECTED" else "SELECT CAR",
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = AsphaltSurface,
            title = { Text("Apply Customizations?", color = PlatinumText) },
            text = { Text("Spend %,d virtual coins on your ${car.name}?".format(totalCost), color = SteelMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirm = false
                        onApplyPurchase(draft, totalCost)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF0A0F1C))
                ) { Text("Confirm", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel", color = PlatinumText) }
            }
        )
    }
}

@Composable
private fun CompactUpgrade(label: String, level: Int, minLevel: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label $level/5", style = MaterialTheme.typography.labelSmall, color = PlatinumText, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { level / 5f },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = TelemetryCyan,
            trackColor = AsphaltBorder
        )
        Button(
            onClick = { if (level < 5) onChange(level + 1) },
            enabled = level < 5,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
        ) { Text("+900", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun StatBar(label: String, valueText: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = PlatinumText)
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = AsphaltBorder
        )
    }
}

fun parseColorSafe(hex: String): Color =
    try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { AsphaltSurfaceHigh }
