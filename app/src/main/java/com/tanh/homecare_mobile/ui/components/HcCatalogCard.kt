package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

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
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    var availableWidthPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val resolvedSp = remember(text, baseSp, minFontSizeSp, availableWidthPx) {
        if (availableWidthPx <= 0) {
            baseSp
        } else {
            var candidate = baseSp
            while (candidate > minFontSizeSp) {
                val measured = textMeasurer.measure(
                    text = text,
                    style = baseStyle.copy(
                        fontSize = candidate.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                if (measured.size.width <= availableWidthPx) break
                candidate = (candidate - 1f).coerceAtLeast(minFontSizeSp)
            }
            candidate
        }
    }

    Text(
        text = text,
        style = baseStyle.copy(
            fontSize = resolvedSp.sp,
            fontFeatureSettings = "tnum"
        ),
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 2,
        softWrap = true,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.onSizeChanged { size ->
            if (size.width != availableWidthPx) {
                availableWidthPx = size.width
            }
        }
    )
}

/**
 * Maps generic dynamic icon keys returned by the backend (never hardcoded category codes)
 * to Material icons, defaulting to [Icons.Default.Build].
 */
fun resolveCategoryIconVector(iconKey: String?): ImageVector =
    when (iconKey?.trim()?.lowercase()) {
        "wind", "ac_unit" -> Icons.Default.AcUnit
        "zap", "bolt" -> Icons.Default.Bolt
        "droplets", "water_drop" -> Icons.Default.WaterDrop
        "refrigerator", "kitchen" -> Icons.Default.Kitchen
        "flame", "local_fire_department" -> Icons.Default.LocalFireDepartment
        "shield" -> Icons.Default.Shield
        "sparkles", "cleaning_services" -> Icons.Default.CleaningServices
        "settings" -> Icons.Default.Settings
        "wrench", "build" -> Icons.Default.Build
        else -> Icons.Default.Build
    }

enum class ServiceCardMode { Compact, Detailed }

/**
 * Two-tier Service Card (PA1) shared by Customer Home ([ServiceCardMode.Compact])
 * and Service Catalog ([ServiceCardMode.Detailed]). Eliminates dead whitespace under the thumbnail.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HcServiceCard(
    name: String,
    categoryLabel: String,
    categoryIconKey: String?,
    thumbnailUrl: String?,
    providerName: String?,
    ratingAvg: Double?,
    reviewCount: Int,
    formattedPrice: String,
    isQuoteRequired: Boolean,
    mode: ServiceCardMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    durationMinutes: Int? = null,
    description: String? = null,
    onProviderClick: (() -> Unit)? = null,
    onActionClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    val actionLabel = if (isQuoteRequired) "Nhận báo giá" else "Đặt lịch"
    val resolvedProvider = providerName?.takeIf { it.isNotBlank() } ?: "Đơn vị đối tác HomeCare"

    HcCatalogCardSurface(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.md)
        ) {
            // Tier 1 — Header: 64dp thumbnail aligned with 2-line title + category/badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val thumbShape = RoundedCornerShape(HcRadius.md)
                HcNetworkImage(
                    model = thumbnailUrl,
                    contentDescription = name,
                    compactFallback = true,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(thumbShape),
                    fallback = {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(scheme.secondaryContainer, thumbShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = resolveCategoryIconVector(categoryIconKey),
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = HcSpacing.xs)
                        )
                        HcSemanticPill(
                            text = if (isQuoteRequired) "Yêu cầu báo giá" else "Đặt trực tiếp",
                            containerColor = if (isQuoteRequired) semantic.infoContainer else semantic.successContainer,
                            contentColor = if (isQuoteRequired) semantic.info else semantic.success
                        )
                    }
                }
            }

            Spacer(Modifier.height(HcSpacing.sm))

            // Tier 2 — Full-width body: provider + rating on same row when space allows
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = if (onProviderClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(HcRadius.xs))
                            .clickable(onClick = onProviderClick)
                            .padding(vertical = 2.dp)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = if (onProviderClick != null) scheme.secondary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = resolvedProvider,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (onProviderClick != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (onProviderClick != null) scheme.secondary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HcInlineRatingBadge(
                    ratingAvg = ratingAvg,
                    reviewCount = reviewCount,
                    scopeLabel = null,
                    showScopeWhenEmpty = false
                )
            }

            if (mode == ServiceCardMode.Detailed && !description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(HcSpacing.sm))
            HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
            Spacer(Modifier.height(HcSpacing.sm))

            // Tier 3 — Footer: price · duration on one row when space allows | CTA button (>= 48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = HcSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    HcCatalogPriceText(
                        text = formattedPrice,
                        color = scheme.primary
                    )
                    if (durationMinutes != null && durationMinutes > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "~$durationMinutes phút",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Button(
                    onClick = onActionClick ?: onClick,
                    shape = RoundedCornerShape(HcRadius.md),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .widthIn(min = 108.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
