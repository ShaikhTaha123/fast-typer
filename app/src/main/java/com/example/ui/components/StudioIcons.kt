package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.resolvedPrimaryColor

private val StudioCapsuleShape = RoundedCornerShape(13.dp)
private val StudioCapsuleBgBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1A103D).copy(alpha = 0.72f),
        Color(0xFF0E294B).copy(alpha = 0.72f)
    )
)
private val StudioPrismBorderBrush = Brush.sweepGradient(
    colors = listOf(
        Color(0xFF38BDF8),
        Color(0xFFC084FC),
        Color(0xFFF472B6),
        Color(0xFFFACC15),
        Color(0xFF34D399),
        Color(0xFF38BDF8)
    )
)

/**
 * Unique iridescent prism-orb studio icon button placed beside the Dev pill on the home screen.
 * Opens the full Theme Studio customization screen.
 */
@Composable
fun StudioCustomizeButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val customization = LocalAppCustomization.current
    val liveAccent = customization.resolvedPrimaryColor()
    val hasCustomTheme = !customization.isDefault()

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .interactiveBounceClickable(
                hoverScale = 1.10f,
                pressScale = 0.89f,
                onClick = onClick
            )
            .testTag("customize_studio_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(StudioCapsuleShape)
                .background(brush = StudioCapsuleBgBrush)
                .border(width = 1.6.dp, brush = StudioPrismBorderBrush, shape = StudioCapsuleShape),
            contentAlignment = Alignment.Center
        ) {
            PrismStudioGlyph(
                accentColor = liveAccent,
                modifier = Modifier.size(22.dp)
            )
        }
        if (hasCustomTheme) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(liveAccent)
                    .border(1.25.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun PrismStudioGlyph(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokePx = (w * 0.095f).coerceAtLeast(1.6f)

        // Three orbiting color-spectrum arcs (cyan, magenta, mint)
        val arcPad = strokePx * 0.7f
        val arcSize = Size(w - arcPad * 2f, h - arcPad * 2f)
        val arcTopLeft = Offset(arcPad, arcPad)
        drawArc(
            color = Color(0xFF38BDF8),
            startAngle = -145f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFF472B6),
            startAngle = -25f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFF34D399),
            startAngle = 95f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Faceted 4-point diamond spark prism in the center
        val outerR = w * 0.29f
        val innerR = w * 0.105f
        val star = Path().apply {
            moveTo(cx, cy - outerR)
            lineTo(cx + innerR, cy - innerR)
            lineTo(cx + outerR, cy)
            lineTo(cx + innerR, cy + innerR)
            lineTo(cx, cy + outerR)
            lineTo(cx - innerR, cy + innerR)
            lineTo(cx - outerR, cy)
            lineTo(cx - innerR, cy - innerR)
            close()
        }
        drawPath(
            path = star,
            brush = Brush.linearGradient(
                colors = listOf(Color.White, accentColor),
                start = Offset(cx - outerR, cy - outerR),
                end = Offset(cx + outerR, cy + outerR)
            )
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.055f,
            center = Offset(cx, cy)
        )
    }
}
