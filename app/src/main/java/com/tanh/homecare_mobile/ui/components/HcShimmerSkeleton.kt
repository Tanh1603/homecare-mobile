package com.tanh.homecare_mobile.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcShimmerBase
import com.tanh.homecare_mobile.ui.theme.HcShimmerBaseDark
import com.tanh.homecare_mobile.ui.theme.HcShimmerHighlight
import com.tanh.homecare_mobile.ui.theme.HcShimmerHighlightDark

@Composable
fun HcShimmerBox(
    height: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = HcRadius.sm,
    baseColor: Color = if (isSystemInDarkTheme()) HcShimmerBaseDark else HcShimmerBase,
    highlightColor: Color = if (isSystemInDarkTheme()) HcShimmerHighlightDark else HcShimmerHighlight
) {
    val transition = rememberInfiniteTransition(label = "ShimmerTransition")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslate"
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset.Zero,
        end = Offset(x = translateAnim.value, y = translateAnim.value)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun HcListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 4,
    itemHeight: Dp = 88.dp
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(itemCount) {
            Card(
                shape = RoundedCornerShape(HcRadius.md),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HcShimmerBox(height = 16.dp, modifier = Modifier.fillMaxWidth(0.55f))
                    HcShimmerBox(height = 13.dp, modifier = Modifier.fillMaxWidth(0.9f))
                    if (itemHeight >= 80.dp) {
                        HcShimmerBox(height = 12.dp, modifier = Modifier.fillMaxWidth(0.4f))
                    }
                }
            }
        }
    }
}

@Composable
fun HcDetailSkeleton(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HcShimmerBox(height = 120.dp, cornerRadius = HcRadius.lg)
        HcShimmerBox(height = 20.dp, modifier = Modifier.fillMaxWidth(0.65f))
        HcShimmerBox(height = 14.dp, modifier = Modifier.fillMaxWidth(0.95f))
        HcShimmerBox(height = 14.dp, modifier = Modifier.fillMaxWidth(0.8f))
        Spacer(modifier = Modifier.height(4.dp))
        HcShimmerBox(height = 96.dp, cornerRadius = HcRadius.md)
        HcShimmerBox(height = 96.dp, cornerRadius = HcRadius.md)
    }
}

@Composable
fun HcProductGridShimmer(
    modifier: Modifier = Modifier,
    rows: Int = 2
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(2) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            HcShimmerBox(
                                height = 140.dp,
                                cornerRadius = 0.dp,
                                modifier = Modifier.aspectRatio(1f)
                            )
                            Column(modifier = Modifier.padding(10.dp)) {
                                HcShimmerBox(height = 14.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                HcShimmerBox(height = 14.dp, modifier = Modifier.fillMaxWidth(0.7f))
                                Spacer(modifier = Modifier.height(10.dp))
                                HcShimmerBox(height = 18.dp, modifier = Modifier.fillMaxWidth(0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}
