package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.R

/**
 * Reusable HomeCare HC monogram logo mark synced with homecare-web/public/homecare-logo.svg.
 */
@Composable
fun HcBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    withContainer: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    showWordmark: Boolean = false,
    wordmarkColor: Color = MaterialTheme.colorScheme.secondary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (withContainer) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.26f))
                    .background(containerColor)
                    .padding(size * 0.14f),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_homecare_logo),
                    contentDescription = "HomeCare",
                    modifier = Modifier.size(size * 0.72f)
                )
            }
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_homecare_logo),
                contentDescription = "HomeCare",
                modifier = Modifier.size(size)
            )
        }

        if (showWordmark) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "HomeCare",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = wordmarkColor
            )
        }
    }
}
