package com.v2ray.ang.ui.mobile.v2rexo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** پس‌زمینه‌ی «Aurora»: گرادیان تیره + درخشش رنگ تاکیدی از بالا. */
fun Modifier.v2rexoBackground(dark: Boolean, accent: Color): Modifier = this.drawWithCache {
    val base = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF04070D), Color(0xFF07101F), Color(0xFF04070D)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF6FAFF), Color(0xFFE9F1FF)))
    }
    val glow = Brush.radialGradient(
        colors = listOf(accent.copy(alpha = if (dark) 0.30f else 0.16f), Color.Transparent),
        center = Offset(size.width * 0.5f, size.height * 0.10f),
        radius = size.width * 0.95f,
    )
    onDrawBehind {
        drawRect(base)
        drawRect(glow)
    }
}

/** بخش بالای صفحه‌ی اصلی: دکمه‌ی اتصال بزرگ با حلقه‌های متحرک. */
@Composable
fun V2RexoHero(
    isRunning: Boolean,
    statusText: String,
    onToggle: () -> Unit,
    onTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = V2Palettes.current.accent
    val ringColor = if (isRunning) Color(0xFF22D3A6) else accent

    val transition = rememberInfiniteTransition(label = "orb")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 5000 else 14000, easing = LinearEasing)
        ),
        label = "spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(208.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(208.dp)) {
                val c = center
                val r = size.minDimension / 2f
                // درخشش نرم
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor.copy(alpha = 0.38f), Color.Transparent),
                        center = c,
                        radius = r,
                    ),
                    radius = r * pulse,
                    center = c,
                )
                // حلقه‌ی ثابت
                drawCircle(
                    color = ringColor.copy(alpha = 0.28f),
                    radius = r * 0.86f,
                    center = c,
                    style = Stroke(width = 2.dp.toPx()),
                )
                // دو کمان چرخان (الهام‌گرفته از دو خمِ لوگو)
                val outer = r * 0.86f
                rotate(degrees = spin, pivot = c) {
                    drawArc(
                        color = ringColor,
                        startAngle = 20f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(c.x - outer, c.y - outer),
                        size = Size(outer * 2f, outer * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                val inner = r * 0.74f
                rotate(degrees = -spin * 0.7f, pivot = c) {
                    drawArc(
                        color = ringColor.copy(alpha = 0.6f),
                        startAngle = 200f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(c.x - inner, c.y - inner),
                        size = Size(inner * 2f, inner * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            // خود دکمه
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ringColor, ringColor.copy(alpha = 0.55f))
                        )
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(46.dp)) {
                    val w = 5.dp.toPx()
                    val rr = size.minDimension / 2f - w
                    val c = center
                    drawArc(
                        color = Color.White,
                        startAngle = -50f,
                        sweepAngle = 280f,
                        useCenter = false,
                        topLeft = Offset(c.x - rr, c.y - rr + 3.dp.toPx()),
                        size = Size(rr * 2f, rr * 2f),
                        style = Stroke(width = w, cap = StrokeCap.Round),
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(c.x, c.y - rr - 1.dp.toPx()),
                        end = Offset(c.x, c.y + 2.dp.toPx()),
                        strokeWidth = w,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        Text(
            text = if (isRunning) "متصل شد" else "آماده‌ی اتصال",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = if (isRunning) ringColor else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .clickable(onClick = onTest)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "تست پینگ",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
