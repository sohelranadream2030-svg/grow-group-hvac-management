package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CompanyConstants
import com.example.ui.theme.GrowNavy
import com.example.ui.theme.GrowOrange
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

/**
 * Official Grow Group launch splash screen displaying the EXACT uploaded logo,
 * company title, TIN, and HVAC Operations & Financial Management System subtitle.
 */
@Composable
fun GrowSplashScreen(
    onFinished: () -> Unit,
) {
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 380))
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            )
        )
        delay(950L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GrowNavy, Color(0xFF0A101C))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(32.dp)
                .alpha(alpha.value)
                .scale(scale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            GrowLogoBadge(
                height = 84.dp,
                horizontalPadding = 24.dp,
                verticalPadding = 16.dp,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = CompanyConstants.COMPANY_NAME,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .height(3.dp)
                    .fillMaxWidth(0.35f)
                    .background(GrowOrange)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "HVAC OPERATIONS &\nFINANCIAL MANAGEMENT SYSTEM",
                color = Color(0xFFFFB38A),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "TIN: ${CompanyConstants.COMPANY_TIN}  •  ${CompanyConstants.COMPANY_LOCATION}",
                color = Color(0xFF94A3B8),
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(34.dp))
            CircularProgressIndicator(
                color = GrowOrange,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
