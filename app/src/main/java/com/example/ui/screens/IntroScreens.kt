package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 750),
        label = "presents_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(if (reducedMotion) 900L else 1900L)
        visible = false
        delay(if (reducedMotion) 150L else 650L)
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
                letterSpacing = 7.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .padding(horizontal = 40.dp)
                    .background(GoldAmber.copy(alpha = 0.7f))
            )
        }
        if (showSkip) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("skip_intro_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = PlatinumText.copy(alpha = 0.75f))
            ) {
                Text("SKIP INTRO")
            }
        }
    }
}

/**
 * Screen 2 of mandatory two-step cinematic intro: "AHXAN DRIVE" over live 3D Indian city showcase
 */
@Composable
fun IntroTitleScreen(
    reducedMotion: Boolean,
    showSkip: Boolean,
    onDone: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 800),
        label = "title_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(if (reducedMotion) 1000L else 2400L)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AsphaltDeep.copy(alpha = 0.45f),
                        Color.Transparent,
                        AsphaltDeep.copy(alpha = 0.85f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AhxanLogoLockup(compact = false)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Drive. Explore. Enjoy!",
                style = MaterialTheme.typography.titleMedium,
                color = PlatinumText.copy(alpha = 0.9f),
                letterSpacing = 1.5.sp
            )
        }
        if (showSkip) {
            TextButton(
                onClick = onDone,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .testTag("skip_title_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = GoldAmber)
            ) {
                Text("SKIP")
            }
        }
    }
}
