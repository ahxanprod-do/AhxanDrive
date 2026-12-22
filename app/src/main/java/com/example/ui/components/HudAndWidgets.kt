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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.model.RoomPlayerState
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AhxanLogoLockup(compact: Boolean = false, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AHXAN",
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            color = PlatinumText,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (compact) 4.sp else 6.sp
        )
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(listOf(RacingCrimson, Color(0xFFFF5533))),
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = if (compact) 14.dp else 22.dp, vertical = 2.dp)
        ) {
            Text(
                text = "DRIVE",
                style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                color = PlatinumText,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (compact) 4.sp else 7.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "INDIAN 3D CAR SIMULATOR",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAmber,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CoinBalancePill(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = AsphaltSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GoldAmber.copy(alpha = 0.6f))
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
                style = MaterialTheme.typography.labelMedium,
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
    leftInd: Boolean,
    rightInd: Boolean,
    headlightsOn: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(116.dp)
            .background(AsphaltDeep.copy(alpha = 0.78f), CircleShape)
            .border(1.5.dp, AsphaltBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val strokeW = 9.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)

            // Base arc track
            drawArc(
                color = Color(0xFF222E4A),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )

            // RPM sweep
            val rpmFrac = ((rpm - 800f) / 6000f).coerceIn(0f, 1f)
            val sweepCol = when {
                rpmFrac > 0.82f -> RacingCrimson
                rpmFrac > 0.62f -> GoldAmber
                else -> TelemetryCyan
            }
            drawArc(
                color = sweepCol,
                startAngle = 135f,
                sweepAngle = 270f * rpmFrac,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${kotlin.math.abs(speedKmh).toInt()}",
                style = MaterialTheme.typography.headlineLarge,
                color = PlatinumText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "KM/H",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (gear == -1) RacingCrimson else GoldAmber.copy(alpha = 0.22f)
            ) {
                Text(
                    text = when (gear) {
                        -1 -> "R"
                        0 -> "N"
                        else -> "G$gear"
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (gear == -1) PlatinumText else GoldAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CityMinimap(
    vehicleState: VehicleState,
    aiTraffic: List<AiTrafficCar>,
    remotePlayers: List<RoomPlayerState>,
    activeMission: MissionSpec?,
    currentCpIdx: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(106.dp)
            .background(AsphaltDeep.copy(alpha = 0.82f), CircleShape)
            .border(1.5.dp, TelemetryCyan.copy(alpha = 0.65f), CircleShape)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfW = size.width / 2f
            val halfH = size.height / 2f
            val scale = (size.width * 0.48f) / WorldData.WORLD_HALF

            fun mapX(wx: Float) = halfW + wx * scale
            fun mapY(wz: Float) = halfH + wz * scale

            // Road grid
            for (rc in WorldData.roadCenters) {
                drawLine(
                    Color(0xFF475569),
                    Offset(mapX(rc), 4f),
                    Offset(mapX(rc), size.height - 4f),
                    strokeWidth = 5f
                )
                drawLine(
                    Color(0xFF475569),
                    Offset(4f, mapY(rc)),
                    Offset(size.width - 4f, mapY(rc)),
                    strokeWidth = 5f
                )
            }

            // Arch Gate marker
            drawRect(
                color = GoldAmber.copy(alpha = 0.6f),
                topLeft = Offset(mapX(-6f), mapY(WorldData.ARCH_Z) - 2f),
                size = Size(12f * scale * 2f, 4f)
            )

            // AI traffic dots
            for (ai in aiTraffic) {
                drawCircle(Color(0xFF94A3B8), radius = 2.5f, center = Offset(mapX(ai.x), mapY(ai.z)))
            }

            // Remote multiplayer players (cyan diamonds/circles)
            for (rp in remotePlayers) {
                drawCircle(TelemetryCyan, radius = 4.2f, center = Offset(mapX(rp.x.toFloat()), mapY(rp.z.toFloat())))
            }

            // Mission checkpoint or parking bay
            if (activeMission != null) {
                if (activeMission.checkpoints.isNotEmpty() && currentCpIdx < activeMission.checkpoints.size) {
                    val cp = activeMission.checkpoints[currentCpIdx]
                    drawCircle(GoldAmber, radius = 5.5f, center = Offset(mapX(cp.x), mapY(cp.z)))
                }
                if (activeMission.parkingBayX != 0f || activeMission.parkingBayZ != 0f) {
                    drawRect(
                        color = EmeraldGo,
                        topLeft = Offset(mapX(activeMission.parkingBayX) - 4f, mapY(activeMission.parkingBayZ) - 4f),
                        size = Size(8f, 8f)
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
    }
}

@Composable
fun TouchSteeringWheel(
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var wheelAngle by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(132.dp)
            .pointerInput(Unit) {
                detectDragGestures(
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
                    val mapped = (ang + 90f).let {
                        var a = it
                        while (a > 180f) a -= 360f
                        while (a < -180f) a += 360f
                        a.coerceIn(-110f, 110f)
                    }
                    wheelAngle = mapped
                    onSteerChanged(mapped / 110f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.42f
            val c = Offset(size.width / 2f, size.height / 2f)
            rotate(degrees = wheelAngle, pivot = c) {
                drawCircle(
                    color = AsphaltDeep.copy(alpha = 0.65f),
                    radius = r,
                    center = c
                )
                drawCircle(
                    color = Color(0xFFCBD5E1),
                    radius = r,
                    center = c,
                    style = Stroke(width = 12.dp.toPx())
                )
                // Red 12-o'clock centering stripe
                drawLine(
                    color = RacingCrimson,
                    start = Offset(c.x, c.y - r - 6.dp.toPx()),
                    end = Offset(c.x, c.y - r + 6.dp.toPx()),
                    strokeWidth = 6.dp.toPx()
                )
                // Spokes
                drawLine(Color(0xFF94A3B8), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 10.dp.toPx())
                drawLine(Color(0xFF94A3B8), c, Offset(c.x, c.y + r), strokeWidth = 10.dp.toPx())
                // Center hub
                drawCircle(AsphaltSurface, radius = 18.dp.toPx(), center = c)
                drawCircle(GoldAmber, radius = 6.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
fun RainOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val count = 58
        for (i in 0 until count) {
            val x = ((i * 73) % 1000) / 1000f * size.width
            val y = ((i * 197 + (System.currentTimeMillis() / 2L).toInt()) % 1000) / 1000f * size.height
            drawLine(
                color = Color(0x66CBD5E1),
                start = Offset(x, y),
                end = Offset(x - 10f, y + 34f),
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
    Surface(
        modifier = modifier
            .width(width)
            .height(height)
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
            },
        shape = RoundedCornerShape(14.dp),
        color = AsphaltDeep.copy(alpha = 0.78f),
        border = BorderStroke(2.dp, accent.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .width(width * 0.65f)
                        .height(4.dp)
                        .background(accent.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = PlatinumText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
