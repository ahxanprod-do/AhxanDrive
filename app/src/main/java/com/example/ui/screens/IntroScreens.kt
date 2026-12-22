package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AhxanLogoLockup
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import kotlinx.coroutines.delay

/**
 * Screen 1 of mandatory two-step cinematic intro: "AHXAN PRESENTS"
 */
@Composable
fun IntroPresentsScreen(
    reducedMotion: Boolean,
    showSkip: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 700),
        label = "presents_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(if (reducedMotion) 800L else 1600L)
        visible = false
        delay(if (reducedMotion) 150L else 550L)
        onNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060D))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AHXAN PRESENTS",
                style = MaterialTheme.typography.headlineLarge,
                color = PlatinumText,
                letterSpacing = 8.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, GoldAmber, Color.Transparent)
                        )
                    )
            )
        }
        if (showSkip) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("skip_intro_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = PlatinumText.copy(alpha = 0.78f))
            ) {
                Text("SKIP INTRO")
            }
        }
    }
}

/**
 * Screen 2 of mandatory two-step cinematic intro: "AHXAN DRIVE" with glossy amber loading bar
 * over live golden-hour 3D Indian city showcase.
 */
@Composable
fun IntroTitleScreen(
    reducedMotion: Boolean,
    showSkip: Boolean,
    onDone: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    var targetProgress by remember { mutableFloatStateOf(0.08f) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 650),
        label = "title_alpha"
    )
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 360),
        label = "loading_progress"
    )

    LaunchedEffect(Unit) {
        visible = true
        val steps = if (reducedMotion) listOf(0.5f, 1f) else listOf(0.28f, 0.56f, 0.78f, 1.0f)
        val stepDelay = if (reducedMotion) 260L else 520L
        for (s in steps) {
            delay(stepDelay)
            targetProgress = s
        }
        delay(280L)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AsphaltDeep.copy(alpha = 0.35f),
                        Color.Transparent,
                        AsphaltDeep.copy(alpha = 0.86f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AhxanLogoLockup(compact = false)
        }

        // Glossy amber loading progress bar matching reference Panel #1
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(340.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B1222).copy(alpha = 0.90f))
                    .border(1.2.dp, Color(0xFF64748B).copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFF59E0B), Color(0xFFFACC15), Color(0xFFFBBF24))
                            )
                        )
                )
            }
            Text(
                text = "Loading... ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = PlatinumText,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }

        if (showSkip) {
            TextButton(
                onClick = onDone,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .testTag("skip_title_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = GoldAmber)
            ) {
                Text("SKIP")
            }
        }
    }
}
