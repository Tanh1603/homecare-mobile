package com.tanh.homecare_mobile.feature.customer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class CustomerTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Trang chủ", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    SERVICES("Dịch vụ", Icons.Filled.Handyman, Icons.Outlined.Handyman),
    ACTIVITY("Hoạt động", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    DEVICES("Thiết bị", Icons.Filled.Devices, Icons.Outlined.Devices),
    PROFILE("Tài khoản", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun CustomerMainScaffold(
    currentTab: CustomerTab,
    onTabSelected: (CustomerTab) -> Unit,
    cartBadgeCount: Int = 0,
    notificationBadgeCount: Int = 0,
    content: @Composable (CustomerTab) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Scaffold(
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    CustomerTab.entries.forEach { tab ->
                        val isSelected = currentTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabSelected(tab)
                                }
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (tab == CustomerTab.HOME && cartBadgeCount > 0) {
                                            Badge {
                                                Text(
                                                    text = if (cartBadgeCount > 99) "99+" else cartBadgeCount.toString(),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        } else if (tab == CustomerTab.PROFILE && notificationBadgeCount > 0) {
                                            Badge {
                                                Text(
                                                    text = if (notificationBadgeCount > 99) "99+" else notificationBadgeCount.toString(),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title
                                    )
                                }
                            },
                            label = {
                                val baseStyle = MaterialTheme.typography.labelSmall
                                val baseSp = if (baseStyle.fontSize.isSp) baseStyle.fontSize.value else 11f
                                var labelSp by remember(tab.title, baseSp) {
                                    mutableFloatStateOf(baseSp)
                                }
                                Text(
                                    text = tab.title,
                                    style = baseStyle.copy(fontSize = labelSp.sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { result ->
                                        if (result.hasVisualOverflow && labelSp > 9f) {
                                            labelSp = (labelSp - 0.5f).coerceAtLeast(9f)
                                        }
                                    }
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(durationMillis = 180),
                label = "CustomerTabCrossfade"
            ) { tab ->
                content(tab)
            }
        }
    }
}
