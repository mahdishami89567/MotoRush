package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboOrange
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480
    val scale = remember { Animatable(0.7f) }
    val alpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(450))
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
        delay(120)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MidnightNavy, DeepCarbon, Color(0xFF060B18))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient hero tint
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1797352972284),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.16f),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(if(compact) 12.dp else 32.dp)
                .scale(scale.value)
                .alpha(alpha.value),
        ) {
            Box(
                modifier = Modifier
                    .size(if(compact) 88.dp else 132.dp)
                    .clip(CircleShape)
                    .background(MidnightNavy)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(TurboOrange, CyberCyan)),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.moto_rush_icon_1797352950430),
                    contentDescription = "نشان موتوراش",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(if(compact) 8.dp else 24.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary)) { append("موتو") }
                    withStyle(SpanStyle(color = TurboOrange)) { append("راش") }
                },
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if(compact) 30.sp else 46.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.sp,
                ),
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "بپر، بچرخ، قهرمان شو!",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                letterSpacing = 0.sp,
            )

            Spacer(Modifier.height(if(compact) 16.dp else 36.dp))

            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .width(200.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = TurboOrange,
                trackColor = Color(0xFF1E293B),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "در حال روشن کردن موتور…",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}
