package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.theme.HcPreferredProviderPurple
import com.tanh.homecare_mobile.ui.theme.HcPreferredProviderPurpleBg
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcReturnBlue
import com.tanh.homecare_mobile.ui.theme.HcReturnBlueBg
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcWarrantyGreen
import com.tanh.homecare_mobile.ui.theme.HcWarrantyGreenBg

enum class DispatchMode {
    WARRANTY_CLAIM,
    PREFERRED_PROVIDER,
    STANDARD_AI
}

@Composable
fun HcDispatchBadge(
    mode: DispatchMode,
    modifier: Modifier = Modifier
) {
    val (bgColor, contentColor, icon, textRes) = when (mode) {
        DispatchMode.WARRANTY_CLAIM -> Quadruple(
            HcWarrantyGreenBg,
            HcWarrantyGreen,
            Icons.Default.Security,
            R.string.dispatch_mode_warranty
        )
        DispatchMode.PREFERRED_PROVIDER -> Quadruple(
            HcPreferredProviderPurpleBg,
            HcPreferredProviderPurple,
            Icons.Default.Person,
            R.string.dispatch_mode_preferred
        )
        DispatchMode.STANDARD_AI -> Quadruple(
            HcReturnBlueBg,
            HcReturnBlue,
            Icons.Default.Handyman,
            R.string.dispatch_mode_standard_ai
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(HcRadius.sm),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(HcSpacing.xs))
            Text(
                text = stringResource(textRes),
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
