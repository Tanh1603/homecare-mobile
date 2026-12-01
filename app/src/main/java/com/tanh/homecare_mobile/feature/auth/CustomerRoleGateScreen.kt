package com.tanh.homecare_mobile.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcStatusWarningContainer

@Composable
fun CustomerRoleGateScreen(
    roles: List<String> = emptyList(),
    onLogout: () -> Unit
) {
    val isTechnician = roles.contains("TECHNICIAN")
    val roleDisplay = roles
        .filter { !it.startsWith("default-") }
        .joinToString(", ")
        .ifEmpty { stringResource(R.string.role_unknown) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(HcSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(HcStatusWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTechnician) Icons.Outlined.Engineering else Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = HcStatusWarning,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.xl))

            Text(
                text = stringResource(R.string.role_gate_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            // Role Badge Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(HcRadius.sm))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = HcSpacing.md, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.role_gate_badge, roleDisplay),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.xl))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(HcSpacing.base)) {
                    Text(
                        text = stringResource(
                            if (isTechnician) R.string.role_gate_technician_desc else R.string.role_gate_partner_desc
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.xxl))

            HcOutlinedButton(
                text = stringResource(R.string.role_gate_logout),
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(0.8f)
            )
        }
    }
}
