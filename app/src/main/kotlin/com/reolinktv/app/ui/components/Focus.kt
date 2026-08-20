package com.reolinktv.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reolinktv.app.ui.theme.FocusRing

/**
 * TV focus treatment: a bright rounded ring drawn *over* the content (no layout
 * shift, always visible at 10ft) plus an optional gentle scale-up.
 *
 * The ring is drawn in the draw phase after [drawContent], so it can never be
 * hidden behind a background or ripple.
 */
@Composable
fun Modifier.focusHighlight(
    focused: Boolean,
    cornerRadius: Dp = 14.dp,
    ringWidth: Dp = 3.dp,
    scale: Float = 1f,
): Modifier {
    val animatedScale by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "focusScale",
    )
    val ringColor by animateColorAsState(
        targetValue = if (focused) FocusRing else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "focusRingColor",
    )
    return this
        .scale(animatedScale)
        .drawWithContent {
            drawContent()
            if (ringColor.alpha > 0f) {
                val inset = ringWidth.toPx() / 2f
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                    style = Stroke(width = ringWidth.toPx()),
                )
            }
        }
}
