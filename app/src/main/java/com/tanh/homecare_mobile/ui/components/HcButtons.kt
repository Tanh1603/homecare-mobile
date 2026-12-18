package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

/**
 * Arranges action buttons in one horizontal row when all labels fit on a single line;
 * otherwise stacks each button onto its own full-width row to avoid multi-line wrapping or truncation.
 */
@Composable
fun HcAdaptiveButtonRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = HcSpacing.sm,
    verticalSpacing: Dp = HcSpacing.sm,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(0, 0) {}
        }
        val hGap = horizontalSpacing.roundToPx()
        val vGap = verticalSpacing.roundToPx()
        val bounded = constraints.hasBoundedWidth
        val maxWidth = if (bounded) constraints.maxWidth else constraints.minWidth

        if (measurables.size == 1 || !bounded) {
            val childConstraints = if (bounded) {
                constraints.copy(minWidth = maxWidth, maxWidth = maxWidth, minHeight = 0)
            } else {
                constraints.copy(minHeight = 0)
            }
            val placeables = measurables.map { it.measure(childConstraints) }
            val totalHeight = (placeables.sumOf { it.height } + vGap * (placeables.size - 1))
                .coerceAtLeast(constraints.minHeight)
            val layoutWidth = if (bounded) maxWidth else placeables.maxOf { it.width }
            return@Layout layout(layoutWidth, totalHeight) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + vGap
                }
            }
        }

        val intrinsicWidths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val totalGap = hGap * (measurables.size - 1)
        val availableWidth = (maxWidth - totalGap).coerceAtLeast(0)

        if (intrinsicWidths.sum() <= availableWidth) {
            val equalSlot = availableWidth / measurables.size
            val slotWidths = if (intrinsicWidths.all { it <= equalSlot }) {
                val remainder = availableWidth - equalSlot * measurables.size
                List(measurables.size) { idx ->
                    equalSlot + if (idx == measurables.lastIndex) remainder else 0
                }
            } else {
                val extra = availableWidth - intrinsicWidths.sum()
                val perItemExtra = extra / measurables.size
                val remainder = extra - perItemExtra * measurables.size
                intrinsicWidths.mapIndexed { idx, w ->
                    w + perItemExtra + if (idx == intrinsicWidths.lastIndex) remainder else 0
                }
            }
            val placeables = measurables.mapIndexed { idx, measurable ->
                val targetW = slotWidths[idx]
                measurable.measure(
                    constraints.copy(
                        minWidth = targetW,
                        maxWidth = targetW,
                        minHeight = 0
                    )
                )
            }
            val rowHeight = placeables.maxOf { it.height }.coerceAtLeast(constraints.minHeight)
            layout(maxWidth, rowHeight) {
                var x = 0
                placeables.forEach { placeable ->
                    val y = (rowHeight - placeable.height) / 2
                    placeable.placeRelative(x, y)
                    x += placeable.width + hGap
                }
            }
        } else {
            val fullWidthConstraints = constraints.copy(
                minWidth = maxWidth,
                maxWidth = maxWidth,
                minHeight = 0
            )
            val placeables = measurables.map { it.measure(fullWidthConstraints) }
            val totalHeight = (placeables.sumOf { it.height } + vGap * (placeables.size - 1))
                .coerceAtLeast(constraints.minHeight)
            layout(maxWidth, totalHeight) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + vGap
                }
            }
        }
    }
}

@Composable
fun HcPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = com.tanh.homecare_mobile.ui.theme.HcTouchTarget.buttonHeight),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(HcRadius.md),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                maxLines = 2,
                softWrap = true,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HcOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = com.tanh.homecare_mobile.ui.theme.HcTouchTarget.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(HcRadius.md),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            contentColor = MaterialTheme.colorScheme.secondary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            softWrap = true,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HcGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.height(HcTouchTarget.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(HcRadius.md),
        colors = ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
            contentColor = MaterialTheme.colorScheme.secondary,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            softWrap = true,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HcBadgedIconButton(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = LocalContentColor.current,
    badgeContainerColor: Color = MaterialTheme.colorScheme.error,
    badgeContentColor: Color = MaterialTheme.colorScheme.onError
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(HcTouchTarget.minSize)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = badgeContainerColor,
                        contentColor = badgeContentColor,
                        modifier = Modifier.clearAndSetSemantics {}
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint
            )
        }
    }
}
