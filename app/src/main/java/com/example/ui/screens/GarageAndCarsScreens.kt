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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
            .background(AsphaltDeep.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", color = PlatinumText)
                    }
                    Text("CAR COLLECTION (${VehicleCatalog.all.size})", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                }
                CoinBalancePill(coins = profile.coins)
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 185.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(VehicleCatalog.all, key = { it.id }) { car ->
                    val owned = profile.ownedVehicleIds.contains(car.id)
                    val active = profile.selectedVehicleId == car.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                            .testTag("car_card_${car.id}")
                            .clickable { onSelectInspect(car) },
                        shape = RoundedCornerShape(14.dp),
                        color = AsphaltSurface,
                        border = BorderStroke(
                            if (active) 2.dp else 1.dp,
                            if (active) GoldAmber else if (owned) TelemetryCyan.copy(alpha = 0.5f) else AsphaltBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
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
                                        .background(parseColorSafe(car.defaultPaintHex))
                                        .border(1.dp, PlatinumText.copy(alpha = 0.5f), CircleShape)
                                )
                                if (active) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = GoldAmber) {
                                        Text("ACTIVE", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = AsphaltDeep, fontWeight = FontWeight.Bold)
                                    }
                                } else if (owned) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Owned", tint = EmeraldGo, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SteelMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column {
                                Text(car.name, style = MaterialTheme.typography.titleLarge, color = PlatinumText, maxLines = 1)
                                Text(car.segment, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${car.topSpeedKmh.toInt()} km/h", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                                Text(
                                    text = if (owned) "OWNED" else "%,d".format(car.price),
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
            .background(AsphaltDeep.copy(alpha = 0.55f))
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
                .padding(top = 56.dp),
            shape = RoundedCornerShape(18.dp),
            color = AsphaltSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(car.name, style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                Text("${car.segment} • ${car.gears}-Speed • ${car.interior.variantLabel}", style = MaterialTheme.typography.labelMedium, color = GoldAmber)

                StatBar("Top Speed", "${car.topSpeedKmh.toInt()} km/h", car.topSpeedKmh / 220f, TelemetryCyan)
                StatBar("Acceleration", "${"%.1f".format(car.accelForce)}", car.accelForce / 16f, GoldAmber)
                StatBar("Braking", "${"%.1f".format(car.brakeForce)}", car.brakeForce / 24f, EmeraldGo)
                StatBar("Grip & Handling", "${(car.grip * 100).toInt()}%", car.grip, RacingCrimson)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AsphaltSurfaceHigh
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("MODEL-SPECIFIC 3D INTERIOR", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(car.interior.interiorNote, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    }
                }

                if (owned) {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("select_car_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (profile.selectedVehicleId == car.id) "SELECTED" else "SELECT CAR")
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGo,
                            contentColor = AsphaltDeep
                        )
                    ) {
                        Text(
                            if (canAfford) "UNLOCK • %,d COINS".format(car.price)
                            else "NEED %,d COINS".format(car.price)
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
            text = { Text("Spend %,d virtual coins to add ${car.name} to your garage?".format(car.price), color = SteelMuted) },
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

@Composable
fun GarageScreen(
    car: VehicleSpec,
    saved: VehicleCustomization,
    coins: Int,
    onPreviewChanged: (VehicleCustomization) -> Unit,
    onOrbitDrag: (dx: Float, dy: Float) -> Unit,
    onApplyPurchase: (VehicleCustomization, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var draft by remember(saved, car.id) { mutableStateOf(saved) }
    var activeTab by remember { mutableIntStateOf(0) }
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

    fun updateDraft(updated: VehicleCustomization) {
        draft = updated
        onPreviewChanged(updated)
    }

    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        // Left drag-to-orbit interactive 3D showroom zone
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back", color = PlatinumText)
                }
                Column {
                    Text("3D GARAGE", style = MaterialTheme.typography.titleLarge, color = PlatinumText)
                    Text("${car.name} • Drag to rotate", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                }
            }
            CoinBalancePill(coins = coins)
        }

        // Right-hand Customization Panel
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(340.dp)
                .padding(top = 68.dp, bottom = 14.dp, end = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = AsphaltSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, AsphaltBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = Color.Transparent,
                    contentColor = GoldAmber
                ) {
                    listOf("Color", "Style", "Tune").forEachIndexed { idx, title ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            Text("Body Paint (500 coins)", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(VehicleCatalog.paintSwatches) { (hex, _) ->
                                    val selected = draft.paintHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(parseColorSafe(hex))
                                            .border(if (selected) 3.dp else 1.dp, if (selected) GoldAmber else AsphaltBorder, CircleShape)
                                            .clickable { updateDraft(draft.copy(paintHex = hex)) }
                                    )
                                }
                            }
                            Text("Paint Finish", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaintFinish.entries.forEach { fin ->
                                    FilterChip(
                                        selected = draft.finish == fin.name,
                                        onClick = { updateDraft(draft.copy(finish = fin.name)) },
                                        label = { Text("${fin.label} ${if (fin.price > 0) "(${fin.price})" else ""}") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldAmber, selectedLabelColor = AsphaltDeep)
                                    )
                                }
                            }
                        }
                        1 -> {
                            Text("Wheel Rims (600 coins)", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                            VehicleCatalog.rimStyleNames.forEachIndexed { idx, name ->
                                FilterChip(
                                    selected = draft.rimStyle == idx,
                                    onClick = { updateDraft(draft.copy(rimStyle = idx)) },
                                    label = { Text(name) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text("Interior Trim (700 coins)", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VehicleCatalog.interiorTrimNames.forEachIndexed { idx, name ->
                                    FilterChip(
                                        selected = draft.interiorTrim == idx,
                                        onClick = { updateDraft(draft.copy(interiorTrim = idx)) },
                                        label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.plateText,
                                onValueChange = {
                                    if (it.length <= 12) updateDraft(draft.copy(plateText = it.uppercase()))
                                },
                                label = { Text("Indian Number Plate (300 coins)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        2 -> {
                            Text("Performance Upgrades (900 / level)", style = MaterialTheme.typography.labelMedium, color = GoldAmber)
                            UpgradeRow("Engine", draft.engineLv, saved.engineLv) { updateDraft(draft.copy(engineLv = it)) }
                            UpgradeRow("Braking", draft.brakeLv, saved.brakeLv) { updateDraft(draft.copy(brakeLv = it)) }
                            UpgradeRow("Handling", draft.handlingLv, saved.handlingLv) { updateDraft(draft.copy(handlingLv = it)) }
                            UpgradeRow("Suspension", draft.suspensionLv, saved.suspensionLv) { updateDraft(draft.copy(suspensionLv = it)) }
                        }
                    }
                }

                // Apply Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltDeep.copy(alpha = 0.8f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("COST", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        Text(if (totalCost == 0) "Free" else "%,d".format(totalCost), style = MaterialTheme.typography.titleLarge, color = GoldAmber)
                    }
                    Button(
                        onClick = {
                            if (totalCost > 0) showConfirm = true
                            else onApplyPurchase(draft, 0)
                        },
                        enabled = coins >= totalCost && draft != saved,
                        modifier = Modifier.height(48.dp).testTag("apply_custom_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                    ) {
                        Text("APPLY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = AsphaltSurface,
            title = { Text("Apply Customizations?", color = PlatinumText) },
            text = { Text("Confirm spending %,d virtual coins on your ${car.name}?".format(totalCost), color = SteelMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirm = false
                        onApplyPurchase(draft, totalCost)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel", color = PlatinumText) }
            }
        )
    }
}

@Composable
private fun UpgradeRow(label: String, level: Int, minLevel: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("$label Lv.$level/5", style = MaterialTheme.typography.titleMedium, color = PlatinumText)
            LinearProgressIndicator(
                progress = { level / 5f },
                modifier = Modifier.width(120.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = TelemetryCyan,
                trackColor = AsphaltBorder
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { if (level > minLevel) onChange(level - 1) },
                enabled = level > minLevel,
                modifier = Modifier.height(48.dp)
            ) { Text("-") }
            Button(
                onClick = { if (level < 5) onChange(level + 1) },
                enabled = level < 5,
                modifier = Modifier.height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
            ) { Text("+") }
        }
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
