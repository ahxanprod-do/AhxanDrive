package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MissionSpec
import com.example.engine.AiTrafficCar
import com.example.engine.VehicleState
import com.example.engine.WorldData
import com.example.ui.theme.AsphaltBorder
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.WarningOrange
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AhxanLogoLockup(compact: Boolean = false, modifier: Modifier = Modifier) {
    val boxW = if (compact) 168.dp else 290.dp
    val boxH = if (compact) 74.dp else 118.dp
    Box(
        modifier = modifier.size(width = boxW, height = boxH),
        contentAlignment = Alignment.Center
    ) {
        // Curved tachometer arc behind the italic emblem matching reference sheet
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcW = size.width * 0.62f
            val arcH = size.height * 0.92f
            val arcLeft = size.width * 0.34f
            val arcTop = size.height * 0.04f
            drawArc(
                color = Color(0xFF0A1020).copy(alpha = 0.85f),
                startAngle = -140f,
                sweepAngle = 215f,
                useCenter = false,
                topLeft = Offset(arcLeft, arcTop),
                size = Size(arcW, arcH),
                style = Stroke(width = if (compact) 9.dp.toPx() else 14.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFCBD5E1).copy(alpha = 0.55f),
                startAngle = -135f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(arcLeft, arcTop),
                size = Size(arcW, arcH),
                style = Stroke(width = if (compact) 4.dp.toPx() else 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = RacingCrimson,
                startAngle = 5f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(arcLeft, arcTop),
                size = Size(arcW, arcH),
                style = Stroke(width = if (compact) 4.dp.toPx() else 6.dp.toPx(), cap = StrokeCap.Round)
            )
            // Tachometer tick marks
            val cx = arcLeft + arcW / 2f
            val cy = arcTop + arcH / 2f
            val rx = arcW * 0.42f
            val ry = arcH * 0.42f
            for (i in 0..8) {
                val deg = -130f + i * 24f
                val rad = deg * PI.toFloat() / 180f
                val inner = 0.82f
                drawLine(
                    color = if (i >= 6) RacingCrimson else PlatinumText.copy(alpha = 0.8f),
                    start = Offset(cx + cos(rad) * rx * inner, cy + sin(rad) * ry * inner),
                    end = Offset(cx + cos(rad) * rx, cy + sin(rad) * ry),
                    strokeWidth = if (compact) 1.5.dp.toPx() else 2.2.dp.toPx()
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "AHXAN",
                style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
                color = Color(0xFFF1F5F9),
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                letterSpacing = if (compact) 3.sp else 5.sp
            )
            Text(
                text = "DRIVE",
                style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                color = Color(0xFFFF3B28),
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                letterSpacing = if (compact) 4.sp else 7.sp
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Realistic 3D Car Simulator",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAmber,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun CoinBalancePill(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0A1426).copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, GoldAmber.copy(alpha = 0.78f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = "Virtual coins",
                tint = GoldAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.labelLarge,
                color = PlatinumText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StarRatingRow(stars: Int, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..3) {
            Icon(
                imageVector = if (i <= stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                contentDescription = if (i <= stars) "Earned star" else "Empty star",
                tint = if (i <= stars) GoldAmber else SteelMuted.copy(alpha = 0.45f),
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
fun SpeedometerDial(
    speedKmh: Float,
    rpm: Float,
    gear: Int,
    fuelPercent: Float,
    refuelActive: Boolean,
    leftInd: Boolean,
    rightInd: Boolean,
    headlightsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val fuelFrac = (fuelPercent / 100f).coerceIn(0f, 1f)
    val fuelColor = when {
        refuelActive -> EmeraldGo
        fuelFrac < 0.18f -> RacingCrimson
        fuelFrac < 0.35f -> WarningOrange
        else -> GoldAmber
    }

    Box(
        modifier = modifier
            .size(124.dp)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF0E1A30).copy(alpha = 0.90f), Color(0xFF050912).copy(alpha = 0.94f))
                ),
                CircleShape
            )
            .border(1.8.dp, Color(0xFF64748B).copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val strokeW = 9.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)

            // Outer chrome ring
            drawCircle(
                color = Color(0xFF1E293B),
                radius = size.minDimension / 2f - 1.dp.toPx(),
                style = Stroke(1.5.dp.toPx())
            )

            // Base arc track
            drawArc(
                color = Color(0xFF1E2C47),
                startAngle = 140f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )

            // Redline zone
            drawArc(
                color = RacingCrimson.copy(alpha = 0.45f),
                startAngle = 315f,
                sweepAngle = 45f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )

            // RPM sweep
            val rpmFrac = ((rpm - 800f) / 6000f).coerceIn(0f, 1f)
            val sweepCol = when {
                rpmFrac > 0.80f -> RacingCrimson
                rpmFrac > 0.58f -> GoldAmber
                else -> TelemetryCyan
            }
            drawArc(
                color = sweepCol,
                startAngle = 140f,
                sweepAngle = 220f * rpmFrac,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )

            // Tick marks around outer dial
            val cx = size.width / 2f
            val cy = size.height / 2f
            val tickOuter = size.minDimension / 2f - strokeW - 3.dp.toPx()
            val tickInner = tickOuter - 5.dp.toPx()
            for (i in 0..8) {
                val deg = 140f + i * (220f / 8f)
                val rad = deg * PI.toFloat() / 180f
                drawLine(
                    color = if (i >= 7) RacingCrimson else PlatinumText.copy(alpha = 0.55f),
                    start = Offset(cx + cos(rad) * tickInner, cy + sin(rad) * tickInner),
                    end = Offset(cx + cos(rad) * tickOuter, cy + sin(rad) * tickOuter),
                    strokeWidth = 1.6.dp.toPx()
                )
            }

            // Bottom integrated fuel bar arc
            val barW = size.width * 0.50f
            val barH = 5.dp.toPx()
            val barX = (size.width - barW) / 2f
            val barY = size.height - 15.dp.toPx()
            drawRoundRect(
                color = Color(0xFF1F2937),
                topLeft = Offset(barX, barY),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = fuelColor,
                topLeft = Offset(barX, barY),
                size = Size(barW * fuelFrac, barH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◄", fontSize = 9.sp, color = if (leftInd) WarningOrange else SteelMuted.copy(alpha = 0.25f))
                Text("●", fontSize = 7.sp, color = if (headlightsOn) GoldAmber else SteelMuted.copy(alpha = 0.2f))
                Text("►", fontSize = 9.sp, color = if (rightInd) WarningOrange else SteelMuted.copy(alpha = 0.25f))
            }
            Text(
                text = "${kotlin.math.abs(speedKmh).toInt()}",
                style = MaterialTheme.typography.headlineLarge,
                color = PlatinumText,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "KM/H",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted,
                letterSpacing = 1.sp
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (gear == -1) RacingCrimson else GoldAmber.copy(alpha = 0.22f)
            ) {
                Text(
                    text = when (gear) {
                        -1 -> "R"
                        0 -> "N"
                        else -> "$gear"
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (gear == -1) PlatinumText else GoldAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tiny fuel label beside bottom bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalGasStation,
                contentDescription = "Fuel gauge",
                tint = fuelColor,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = "${fuelPercent.toInt()}%",
                fontSize = 8.sp,
                color = fuelColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CityMinimap(
    vehicleState: VehicleState,
    aiTraffic: List<AiTrafficCar>,
    activeMission: MissionSpec?,
    currentCpIdx: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(106.dp)
            .background(Color(0xFF0A1424).copy(alpha = 0.88f), CircleShape)
            .border(2.dp, Color(0xFF94A3B8).copy(alpha = 0.78f), CircleShape)
            .padding(5.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfW = size.width / 2f
            val halfH = size.height / 2f
            val scale = (size.width * 0.46f) / WorldData.WORLD_HALF

            fun mapX(wx: Float) = halfW + wx * scale
            fun mapY(wz: Float) = halfH + wz * scale

            // Crosshair compass lines
            drawLine(
                color = TelemetryCyan.copy(alpha = 0.22f),
                start = Offset(halfW, 4f),
                end = Offset(halfW, size.height - 4f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = TelemetryCyan.copy(alpha = 0.22f),
                start = Offset(4f, halfH),
                end = Offset(size.width - 4f, halfH),
                strokeWidth = 1.dp.toPx()
            )

            // Road grid
            for (rc in WorldData.roadCenters) {
                drawLine(
                    Color(0xFF475569),
                    Offset(mapX(rc), 6f),
                    Offset(mapX(rc), size.height - 6f),
                    strokeWidth = 5f
                )
                drawLine(
                    Color(0xFF475569),
                    Offset(6f, mapY(rc)),
                    Offset(size.width - 6f, mapY(rc)),
                    strokeWidth = 5f
                )
            }

            // Fuel pump marker (green dot)
            drawCircle(
                color = EmeraldGo,
                radius = 4f,
                center = Offset(mapX(WorldData.FUEL_X), mapY(WorldData.FUEL_Z))
            )

            // Arch Gate marker
            drawRect(
                color = GoldAmber.copy(alpha = 0.75f),
                topLeft = Offset(mapX(-6f), mapY(WorldData.ARCH_Z) - 2f),
                size = Size(12f * scale * 2f, 4f)
            )

            // AI traffic dots
            for (ai in aiTraffic) {
                drawCircle(Color(0xFFCBD5E1), radius = 2.4f, center = Offset(mapX(ai.x), mapY(ai.z)))
            }

            // Mission checkpoint or parking bay
            if (activeMission != null) {
                if (activeMission.checkpoints.isNotEmpty() && currentCpIdx < activeMission.checkpoints.size) {
                    val cp = activeMission.checkpoints[currentCpIdx]
                    drawCircle(GoldAmber, radius = 5.5f, center = Offset(mapX(cp.x), mapY(cp.z)))
                }
                if (activeMission.parkingBayX != 0f || activeMission.parkingBayZ != 0f) {
                    drawRect(
                        color = TelemetryCyan,
                        topLeft = Offset(mapX(activeMission.parkingBayX) - 4.5f, mapY(activeMission.parkingBayZ) - 4.5f),
                        size = Size(9f, 9f)
                    )
                }
            }

            // Player directional chevron
            val px = mapX(vehicleState.x)
            val py = mapY(vehicleState.z)
            rotate(degrees = 180f - vehicleState.headingDeg, pivot = Offset(px, py)) {
                val p = Path().apply {
                    moveTo(px, py - 7f)
                    lineTo(px - 5f, py + 5f)
                    lineTo(px, py + 2.5f)
                    lineTo(px + 5f, py + 5f)
                    close()
                }
                drawPath(p, color = RacingCrimson)
            }
        }
        // Compass cardinal labels N / S / W / E
        Text("N", fontSize = 8.sp, color = GoldAmber, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter))
        Text("S", fontSize = 8.sp, color = SteelMuted, modifier = Modifier.align(Alignment.BottomCenter))
        Text("W", fontSize = 8.sp, color = SteelMuted, modifier = Modifier.align(Alignment.CenterStart).padding(start = 1.dp))
        Text("E", fontSize = 8.sp, color = SteelMuted, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 1.dp))
    }
}

@Composable
fun TouchSteeringWheel(
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Full 360° lock-to-lock drag sweep (-180° .. +180°)
    var wheelAngle by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(136.dp)
            .pointerInput(Unit) {
                var prevAngle = 0f
                var totalAngle = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        prevAngle = atan2(offset.y - cy, offset.x - cx) * (180f / PI.toFloat())
                        totalAngle = wheelAngle
                    },
                    onDragEnd = {
                        wheelAngle = 0f
                        onSteerChanged(0f)
                    },
                    onDragCancel = {
                        wheelAngle = 0f
                        onSteerChanged(0f)
                    }
                ) { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ang = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                    var delta = ang - prevAngle
                    while (delta > 180f) delta -= 360f
                    while (delta < -180f) delta += 360f
                    prevAngle = ang
                    totalAngle = (totalAngle + delta).coerceIn(-180f, 180f)
                    wheelAngle = totalAngle
                    onSteerChanged(totalAngle / 180f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.42f
            val c = Offset(size.width / 2f, size.height / 2f)
            rotate(degrees = wheelAngle, pivot = c) {
                drawCircle(
                    color = Color(0xFF0A1220).copy(alpha = 0.78f),
                    radius = r + 5.dp.toPx(),
                    center = c
                )
                drawCircle(
                    color = Color(0xFFCBD5E1),
                    radius = r,
                    center = c,
                    style = Stroke(width = 13.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF1F2937),
                    radius = r,
                    center = c,
                    style = Stroke(width = 8.dp.toPx())
                )
                // Red 12-o'clock motorsport marker
                drawLine(
                    color = RacingCrimson,
                    start = Offset(c.x, c.y - r - 6.dp.toPx()),
                    end = Offset(c.x, c.y - r + 6.dp.toPx()),
                    strokeWidth = 6.dp.toPx()
                )
                // Metallic spokes
                drawLine(Color(0xFF94A3B8), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 10.dp.toPx())
                drawLine(Color(0xFF94A3B8), c, Offset(c.x, c.y + r), strokeWidth = 10.dp.toPx())
                // Center horn boss
                drawCircle(Color(0xFF111827), radius = 19.dp.toPx(), center = c)
                drawCircle(GoldAmber, radius = 19.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))
                drawCircle(GoldAmber, radius = 6.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
fun RainOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val count = 64
        for (i in 0 until count) {
            val x = ((i * 73) % 1000) / 1000f * size.width
            val y = ((i * 197 + (System.currentTimeMillis() / 2L).toInt()) % 1000) / 1000f * size.height
            drawLine(
                color = Color(0x66CBD5E1),
                start = Offset(x, y),
                end = Offset(x - 10f, y + 36f),
                strokeWidth = 2f
            )
        }
    }
}

@Composable
fun HoldPedalButton(
    label: String,
    accent: Color,
    height: Dp,
    width: Dp,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFD1D5DB), Color(0xFF6B7280), Color(0xFF374151))
                ),
                RoundedCornerShape(10.dp)
            )
            .border(2.dp, accent.copy(alpha = 0.92f), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        try {
                            awaitRelease()
                        } finally {
                            onPressChanged(false)
                        }
                    }
                )
            }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            val ribCount = if (height > 90.dp) 5 else 3
            repeat(ribCount) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(5.dp)
                        .background(Color(0xFF111827).copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PlatinumText,
                fontWeight = FontWeight.Black
            )
        }
    }
}
