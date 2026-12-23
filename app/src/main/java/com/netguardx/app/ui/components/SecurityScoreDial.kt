package com.netguardx.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.data.model.OverallSecurityStatus
import com.netguardx.app.ui.theme.CyberSurfaceVariant
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.ScoreModerate
import com.netguardx.app.ui.theme.ScoreRisk
import com.netguardx.app.ui.theme.ScoreSecure

@Composable
fun SecurityScoreDial(
    score: Int,
    status: OverallSecurityStatus,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp
) {
    val animatedScore = remember { Animatable(0f) }

    LaunchedEffect(score) {
        animatedScore.animateTo(
            targetValue = score.toFloat(),
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    val scoreColor = when (status) {
        OverallSecurityStatus.SECURE -> ScoreSecure
        OverallSecurityStatus.MODERATE_RISK -> ScoreModerate
        OverallSecurityStatus.HIGH_RISK -> ScoreRisk
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = 14.dp.toPx()
            val sweepTotal = 260f
            val startAngle = 140f

            // Background Arc
            drawArc(
                color = CyberSurfaceVariant,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Value Progress Arc
            val currentSweep = (animatedScore.value / 100f) * sweepTotal
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(scoreColor.copy(alpha = 0.7f), scoreColor)
                ),
                startAngle = startAngle,
                sweepAngle = currentSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${animatedScore.value.toInt()}",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = CyberTextPrimary
            )
            Text(
                text = "/ 100",
                fontSize = 13.sp,
                color = CyberTextMuted,
                fontFamily = FontFamily.Monospace
            )
            StatusBadge(
                statusText = status.displayName,
                color = scoreColor
            )
        }
    }
}
