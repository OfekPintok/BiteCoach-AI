package com.ofekpintok.bitecoach.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
public fun Modifier.shimmer(
    baseColor: Color = BiteCoachColors.SurfaceSubtle,
    highlightColor: Color = Color.White.copy(alpha = 0.7f),
    durationMillis: Int = 1200
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmerTransition")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    this.drawBehind {
        val brush = Brush.linearGradient(
            colors = listOf(
                baseColor,
                highlightColor,
                baseColor
            ),
            start = Offset(translateAnim - 400f, translateAnim - 400f),
            end = Offset(translateAnim, translateAnim)
        )
        drawRect(brush = brush)
    }
}

public fun Modifier.shimmerShared(
    translateAnim: Float,
    baseColor: Color = BiteCoachColors.SurfaceSubtle,
    highlightColor: Color = Color.White.copy(alpha = 0.7f)
): Modifier = this.drawBehind {
    val brush = Brush.linearGradient(
        colors = listOf(
            baseColor,
            highlightColor,
            baseColor
        ),
        start = Offset(translateAnim - 400f, translateAnim - 400f),
        end = Offset(translateAnim, translateAnim)
    )
    drawRect(brush = brush)
}

@Composable
public fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    baseColor: Color = BiteCoachColors.SurfaceSubtle,
    highlightColor: Color = Color.White.copy(alpha = 0.7f),
    sharedTranslateAnim: Float? = null
) {
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (sharedTranslateAnim != null) {
                    Modifier.shimmerShared(
                        translateAnim = sharedTranslateAnim,
                        baseColor = baseColor,
                        highlightColor = highlightColor
                    )
                } else {
                    Modifier.shimmer(
                        baseColor = baseColor,
                        highlightColor = highlightColor
                    )
                }
            )
    )
}
