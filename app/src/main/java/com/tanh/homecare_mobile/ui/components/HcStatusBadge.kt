package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import com.tanh.homecare_mobile.ui.theme.StatusDomain

@Composable
fun HcStatusBadge(
    status: String,
    domain: StatusDomain = StatusDomain.GENERAL,
    modifier: Modifier = Modifier
) {
    val statusColor = HcStatusBadgeColors.resolveColors(status, domain)

    Box(
        modifier = modifier
            .background(
                color = statusColor.containerColor,
                shape = RoundedCornerShape(HcRadius.sm)
            )
            .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
    ) {
        Text(
            text = statusColor.labelVi,
            color = statusColor.contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(name = "Status Badges Light", showBackground = true)
@Composable
private fun HcStatusBadgePreview() {
    HomecaremobileTheme(darkTheme = false) {
        HcStatusBadge(status = "PENDING", domain = StatusDomain.SCHEDULE)
    }
}
