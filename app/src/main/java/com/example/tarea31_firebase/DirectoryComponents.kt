package com.example.tarea31_firebase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal enum class DirectorySymbol { PEOPLE, PLUS, SEARCH, CLOSE, NEXT, BACK, CALENDAR }

@Composable
internal fun DirectoryIcon(
    symbol: DirectorySymbol,
    description: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val direction = LocalLayoutDirection.current
    val mirrored = direction == LayoutDirection.Rtl &&
        (symbol == DirectorySymbol.NEXT || symbol == DirectorySymbol.BACK)
    val semantics = if (description == null) Modifier else Modifier.semantics {
        contentDescription = description
    }
    Canvas(modifier.then(semantics).size(24.dp)) {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            scale(if (mirrored) -1f else 1f, 1f, Offset(12f, 12f)) {
                val stroke = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), stroke.width, stroke.cap)
                }
                when (symbol) {
                    DirectorySymbol.PEOPLE -> {
                        drawCircle(tint, 3.35f, Offset(9f, 7.4f), style = stroke)
                        drawPath(Path().apply {
                            moveTo(2.5f, 19.8f)
                            lineTo(2.5f, 18.4f)
                            cubicTo(2.5f, 12.7f, 15.5f, 12.7f, 15.5f, 18.4f)
                            lineTo(15.5f, 19.8f)
                            moveTo(16.3f, 4.1f)
                            cubicTo(20.4f, 4.9f, 20.4f, 9.9f, 16.3f, 10.8f)
                            moveTo(17.8f, 14.8f)
                            cubicTo(20.1f, 15.2f, 21.5f, 16.6f, 21.5f, 18.4f)
                            lineTo(21.5f, 19.8f)
                        }, tint, style = stroke)
                    }
                    DirectorySymbol.PLUS -> {
                        line(5f, 12f, 19f, 12f)
                        line(12f, 5f, 12f, 19f)
                    }
                    DirectorySymbol.SEARCH -> {
                        drawCircle(tint, 5.5f, Offset(10.5f, 10.5f), style = stroke)
                        line(14.5f, 14.5f, 20f, 20f)
                    }
                    DirectorySymbol.CLOSE -> {
                        line(6f, 6f, 18f, 18f)
                        line(6f, 18f, 18f, 6f)
                    }
                    DirectorySymbol.NEXT -> {
                        line(9f, 6f, 15f, 12f)
                        line(15f, 12f, 9f, 18f)
                    }
                    DirectorySymbol.BACK -> {
                        line(5f, 12f, 19f, 12f)
                        line(5f, 12f, 11.5f, 5.5f)
                        line(5f, 12f, 11.5f, 18.5f)
                    }
                    DirectorySymbol.CALENDAR -> {
                        drawRoundRect(
                            tint, Offset(4f, 5.5f), Size(16f, 15f),
                            CornerRadius(2f), style = stroke,
                        )
                        line(4f, 10f, 20f, 10f)
                        line(8f, 3.5f, 8f, 7f)
                        line(16f, 3.5f, 16f, 7f)
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmployeeAvatar(employee: Employee?, size: Dp = 48.dp) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (employee?.get(EmployeeField.DEPARTMENT)?.hashCode()?.mod(3)) {
        1 -> colors.secondaryContainer to colors.onSecondaryContainer
        2 -> colors.tertiaryContainer to colors.onTertiaryContainer
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(container, RoundedCornerShape(15.dp))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val initials = employee?.initials.orEmpty()
        if (initials.isEmpty()) {
            DirectoryIcon(DirectorySymbol.PEOPLE, tint = content)
        } else {
            Text(initials, color = content, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
internal fun ScreenActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (primary) colors.primary else colors.secondaryContainer,
            contentColor = if (primary) colors.onPrimary else colors.onSecondaryContainer,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = description)
    }
}
