package com.ungker.ungkeh

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreenComposable(onSplashFinished: () -> Unit) {
    var startAnimation by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }

    val exitAlpha by animateFloatAsState(
        targetValue = if (isExiting) 0f else 1f,
        animationSpec = tween(durationMillis = 600),
        label = "ExitAlpha"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(1800) // Total wait time before starting exit animation
        isExiting = true
        delay(600) // Wait for exit animation
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1B4332), // Dark Green
                        Color(0xFF12100E)  // Near Black
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Name Animation
            AnimatedVisibility(
                visible = startAnimation,
                enter = fadeIn(animationSpec = tween(600)) + 
                        scaleIn(initialScale = 0.8f, animationSpec = tween(600, easing = EaseOutBack))
            ) {
                Text(
                    text = "UNGKER",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF52B788), // Green brand
                    letterSpacing = 4.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tagline Animation
            AnimatedVisibility(
                visible = startAnimation,
                enter = fadeIn(animationSpec = tween(600, delayMillis = 300))
            ) {
                Text(
                    text = "(YoUNG KEeper for Recitation)",
                    fontSize = 14.sp,
                    color = Color(0xFFFEF3C7).copy(alpha = 0.8f),
                    fontWeight = FontWeight.Light
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Arabic Text Animation
            AnimatedVisibility(
                visible = startAnimation,
                enter = fadeIn(animationSpec = tween(600, delayMillis = 500))
            ) {
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                    fontSize = 18.sp,
                    color = Color(0xFFF59E0B), // Amber
                    fontWeight = FontWeight.Normal
                )
            }
        }

        // Version Text at Bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 32.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 12.sp,
                color = Color(0xFFFEF3C7).copy(alpha = 0.4f)
            )
        }
    }
}
