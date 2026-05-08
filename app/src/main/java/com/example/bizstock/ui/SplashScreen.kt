package com.example.bizstock.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    
    // Core Animation States
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.9f) }
    val contentAlpha = remember { Animatable(0f) }
    val contentOffsetY = remember { Animatable(30f) }
    val backgroundAlpha = remember { Animatable(0f) }

    // Subtle ambient background motion
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_motion")
    val ambientOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset"
    )

    LaunchedEffect(Unit) {
        // Step 1: Fade in background subtly
        launch {
            backgroundAlpha.animateTo(1f, animationSpec = tween(1500))
        }

        // Step 2: Reveal Logo with premium spring
        delay(300)
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(1000, easing = EaseOutQuart))
            logoScale.animateTo(1f, animationSpec = spring(
                dampingRatio = 0.7f,
                stiffness = Spring.StiffnessLow
            ))
        }

        // Step 3: Reveal Brand and Slogan
        delay(800)
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(1200, easing = EaseOutQuart))
            contentOffsetY.animateTo(0f, animationSpec = tween(1200, easing = EaseOutQuart))
        }

        // Final delay for brand absorption
        delay(3500)
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF080808) else Color(0xFFFCFCFC))
    ) {
        // Premium Ambient Background Layer
        PremiumAmbientLayer(isDark, ambientOffset, backgroundAlpha.value)

        // Main Brand Core
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Sophisticated Logo Construction
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
                contentAlignment = Alignment.Center
            ) {
                // Outer Blur Glow (The "Aura")
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .blur(40.dp)
                        .alpha(0.4f)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary, Color.Transparent)
                            ),
                            shape = RoundedCornerShape(50.dp)
                        )
                )

                // High-End Logo Surface
                Surface(
                    modifier = Modifier.size(88.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 16.dp,
                    shadowElevation = 12.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Subtle inner gradient for depth
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.15f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Typography Stack
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(contentAlpha.value)
                    .offset(y = contentOffsetY.value.dp)
            ) {
                Text(
                    text = "BizStock",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp,
                        color = if (isDark) Color.White else Color(0xFF121212)
                    )
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "Smart Business. Smarter Inventory.",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp,
                        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.5f)
                    )
                )
            }
        }

        // Footer Branding (Legal/Origin)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
                .alpha(contentAlpha.value * 0.4f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "SYSTEMS & ENTERPRISE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(2.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            RoundedCornerShape(1.dp)
                        )
                )
            }
        }
    }
}

@Composable
fun PremiumAmbientLayer(isDark: Boolean, offset: Float, alpha: Float) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha)
            .graphicsLayer {
                renderEffect = null // Placeholder for potential future blur effect
            }
    ) {
        val width = size.width
        val height = size.height

        // Top-Right Fluid Blob
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(
                    width * 0.8f + (offset * 40),
                    height * 0.2f - (offset * 60)
                ),
                radius = width * 0.7f
            ),
            radius = width * 0.7f
        )

        // Bottom-Left Fluid Blob
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(
                    width * 0.1f - (offset * 30),
                    height * 0.8f + (offset * 50)
                ),
                radius = width * 0.8f
            ),
            radius = width * 0.8f
        )
        
        // Very subtle grid or texture could go here if needed
    }
}
