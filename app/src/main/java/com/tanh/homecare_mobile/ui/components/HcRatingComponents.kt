package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.feature.customer.review.RatingSummaryDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import java.util.Locale

fun formatRatingScore(avg: Double): String =
    String.format(Locale.forLanguageTag("vi-VN"), "%.1f", avg.coerceIn(0.0, 5.0))

/**
 * Compact inline rating badge. Never fabricates a score when reviewCount <= 0.
 */
@Composable
fun HcInlineRatingBadge(
    ratingAvg: Double?,
    reviewCount: Int,
    scopeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    val hasReviews = reviewCount > 0 && (ratingAvg ?: 0.0) > 0.0
    val a11yText = if (hasReviews) {
        val base = "${formatRatingScore(ratingAvg ?: 0.0)} trên 5 sao từ $reviewCount đánh giá"
        if (scopeLabel != null) "$scopeLabel: $base" else base
    } else {
        if (scopeLabel != null) "$scopeLabel: Chưa có đánh giá" else "Chưa có đánh giá"
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = a11yText
        },
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = if (hasReviews) semantic.warning else scheme.outline,
                modifier = Modifier.size(14.dp)
            )
            if (hasReviews) {
                Text(
                    text = formatRatingScore(ratingAvg ?: 0.0),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "($reviewCount đánh giá)",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Chưa có đánh giá",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!scopeLabel.isNullOrBlank()) {
            Text(
                text = scopeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full rating summary + 5-star distribution card backed by review-service /summary API.
 */
@Composable
fun HcRatingSummaryCard(
    summary: RatingSummaryDto,
    scopeLabel: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    val total = summary.reviewCount.coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        if (total == 0) {
            Column(
                modifier = Modifier.padding(HcSpacing.base),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = scopeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    text = "Chưa có đánh giá",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.base),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.base),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.width(88.dp)
                ) {
                    Text(
                        text = formatRatingScore(summary.ratingAvg),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { idx ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (idx < summary.ratingAvg.toInt()) semantic.warning else scheme.outlineVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = "$total đánh giá",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = scopeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    for (star in 5 downTo 1) {
                        val bucketCount = summary.distribution[star.toString()] ?: 0L
                        val progress = if (total > 0) (bucketCount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$star★",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp)
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = semantic.warning,
                                trackColor = scheme.surfaceVariant
                            )
                            Text(
                                text = bucketCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HcReviewItemCard(
    review: ReviewDto,
    verifiedLabel: String = "Đã xác thực",
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = review.authorName?.takeIf { it.isNotBlank() } ?: "Khách hàng",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (review.verified) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = verifiedLabel,
                            tint = scheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(review.rating.coerceIn(1, 5)) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = semantic.warning,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Text(
                text = review.comment.ifBlank { "Đánh giá ${review.rating}/5 sao" },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface
            )
            val dateText = review.createdAt?.take(10)
            if (!dateText.isNullOrBlank()) {
                Text(
                    text = if (review.editCount > 0) "$dateText · Đã chỉnh sửa" else dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HcReviewsErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.errorContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onErrorContainer
            )
            OutlinedButton(onClick = onRetry) {
                Text("Thử lại")
            }
        }
    }
}

@Composable
fun HcReviewsLoadingRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = HcSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Đang tải đánh giá...",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
