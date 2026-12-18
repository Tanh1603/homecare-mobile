package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import java.util.Locale

fun formatVnd(amount: Long): String = try {
    String.format(Locale.GERMANY, "%,d ₫", amount)
} catch (_: Exception) {
    "$amount ₫"
}

@Composable
fun HcPriceText(
    amount: Long,
    modifier: Modifier = Modifier,
    isWarrantyZeroCost: Boolean = false,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    color: Color = Color.Unspecified
) {
    val resolvedColor = when {
        color != Color.Unspecified -> color
        isWarrantyZeroCost -> MaterialTheme.hcSemanticColors.success
        else -> MaterialTheme.colorScheme.secondary
    }
    if (isWarrantyZeroCost) {
        Text(
            text = stringResource(R.string.price_warranty_zero_cost),
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = resolvedColor,
            modifier = modifier
        )
    } else {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = modifier
        ) {
            val formatted = try {
                String.format(Locale.GERMANY, "%,d", amount)
            } catch (_: Exception) {
                amount.toString()
            }

            Text(
                text = formatted,
                style = TextStyle(
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    fontFeatureSettings = "tnum"
                ),
                color = resolvedColor
            )
            Text(
                text = " ₫",
                fontSize = (fontSize.value * 0.8f).sp,
                fontWeight = fontWeight,
                color = resolvedColor
            )
        }
    }
}
