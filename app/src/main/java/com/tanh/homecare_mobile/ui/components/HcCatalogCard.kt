package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing

/**
 * Shared flat card surface for Service and Product catalog/home cards.
 * Keeps radius, border, and elevation aligned without coupling domain layouts.
 */
@Composable
fun HcCatalogCardSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
        content = content
    )
}

/**
 * Compact semantic pill badge shared by Service and Product cards.
 */
@Composable
fun HcSemanticPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = containerColor,
                shape = RoundedCornerShape(HcRadius.sm)
            )
            .padding(horizontal = HcSpacing.sm, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Unified single-line catalog price text starting at [MaterialTheme.typography.titleMedium].
 * Steps down gently on narrow 2-column grid cards instead of scrolling with basicMarquee().
 */
@Composable
fun HcCatalogPriceText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    minFontSizeSp: Float = 12f
) {
    val baseStyle = MaterialTheme.typography.titleMedium
    val baseSp = if (baseStyle.fontSize.isSp) baseStyle.fontSize.value else 16f
    var currentSp by remember(text, baseSp) { mutableFloatStateOf(baseSp) }

    Text(
        text = text,
        style = baseStyle.copy(fontSize = currentSp.sp),
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && currentSp > minFontSizeSp) {
                currentSp = (currentSp - 1f).coerceAtLeast(minFontSizeSp)
            }
        },
        modifier = modifier
    )
}
