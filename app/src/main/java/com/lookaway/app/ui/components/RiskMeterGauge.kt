package com.lookaway.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lookaway.app.core.domain.RiskLevel
import com.lookaway.app.ui.theme.*

/**
 * Animated arc gauge displaying the privacy risk score (0–100).
 *
 * The arc sweeps from 225° to 315° (270° total, "horseshoe" style).
 * A gradient colour transitions through Low → Medium → High → Critical.
 * The needle and score animate smoothly with [spring] interpolation.
 *
 * @param score      Current privacy risk score (0–100).
 * @param riskLevel  Corresponding [RiskLevel] for colour selection.
 */
@Composable
fun RiskMeterGauge(
    score: Int,
    riskLevel: RiskLevel,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "risk_score"
    )

    val riskColor = when (riskLevel) {
        RiskLevel.LOW      -> RiskLow
        RiskLevel.MEDIUM   -> RiskMedium
        RiskLevel.HIGH     -> RiskHigh
        RiskLevel.CRITICAL -> RiskCritical
    }

    val animatedColor by animateColorAsState(
        targetValue = riskColor,
        animationSpec = tween(600),
        label = "risk_color"
    )

    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    val bgColor = MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val strokeWidth = 16.dp.toPx()
                val padding = strokeWidth / 2
                val rect = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(padding, padding)

                // Track arc
                drawArc(
                    color = trackColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = rect,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )

                // Progress arc
                val sweepAngle = (animatedScore / 100f) * 270f
                if (sweepAngle > 0f) {
                    drawArc(
                        color = animatedColor,
                        startAngle = 135f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = rect,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$animatedScore",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = animatedColor
                )
                Text(
                    text = "/ 100",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val pulse = rememberInfiniteTransition(label = "pulse")
            val alpha by pulse.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                label = "dot_alpha"
            )
            Canvas(modifier = Modifier.size(8.dp)) {
                drawCircle(animatedColor.copy(alpha = alpha))
            }
            Text(
                text = when (riskLevel) {
                    RiskLevel.LOW      -> "Low Risk"
                    RiskLevel.MEDIUM   -> "Moderate Risk"
                    RiskLevel.HIGH     -> "High Risk"
                    RiskLevel.CRITICAL -> "CRITICAL — Shoulder Surf Detected"
                },
                style = MaterialTheme.typography.labelLarge,
                color = animatedColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
