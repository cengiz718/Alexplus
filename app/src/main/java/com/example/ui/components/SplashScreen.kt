package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.PlatinumSilver
import kotlinx.coroutines.delay

/**
 * Fast, luxury opening animation (< 1.5s) with metallic ALEX PLUS LASER logo,
 * animated golden aperture ring, and subtle optical scan lines.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.88f) }
    val progress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ring")
    val ringAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )
    val scanY by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(120)
        onFinished()
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_alex_plus_logo)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center
    ) {
        // Subtle animated technological lines & golden aperture halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height * 0.44f
            val cx = size.width * 0.5f
            val lineY = size.height * scanY
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, OpticalSapphire.copy(alpha = 0.16f), ChampagneGold.copy(alpha = 0.22f), Color.Transparent)
                ),
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = 2f
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, ChampagneGoldBright.copy(alpha = 0.65f), ChampagneGold.copy(alpha = 0.2f), Color.Transparent)
                ),
                startAngle = ringAngle,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - 170.dp.toPx(), cy - 170.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(340.dp.toPx(), 340.dp.toPx()),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = ChampagneGold.copy(alpha = 0.10f),
                radius = 152.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
        ) {
            AsyncImage(
                model = R.drawable.img_alex_plus_logo,
                contentDescription = "ALEX PLUS LASER Logo",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "BAĞIMSIZ YAPAY ZEKÂ DESTEKLİ YARDIMCI SİSTEM",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = PlatinumSilver.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(28.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .size(width = 190.dp, height = 3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = ChampagneGoldBright,
                trackColor = ChampagneGold.copy(alpha = 0.18f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Güvenli yerel sistem hazırlanıyor...",
                style = MaterialTheme.typography.bodySmall,
                color = PlatinumMuted,
                modifier = Modifier.alpha(0.85f)
            )
        }
    }
}
