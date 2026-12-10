package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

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
            fontWeight = FontWeight.Bold,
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
                String.format(java.util.Locale.GERMANY, "%,d", amount)
            } catch (e: Exception) {
                amount.toString()
            }

            Text(
                text = formatted,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                fontWeight = fontWeight,
                color = resolvedColor
            )
            Text(
                text = " ₫",
                fontSize = (fontSize.value * 0.8f).sp,
                fontWeight = FontWeight.SemiBold,
                fontWeight = fontWeight,
                color = resolvedColor
            )
        }
    }
}
