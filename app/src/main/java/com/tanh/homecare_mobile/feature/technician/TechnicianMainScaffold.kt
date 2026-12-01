package com.tanh.homecare_mobile.feature.technician

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcBrandLogo
import com.tanh.homecare_mobile.ui.theme.HcBrandRail
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondaryLight
import com.tanh.homecare_mobile.ui.theme.HcNotificationBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcRailOfflineContent
import com.tanh.homecare_mobile.ui.theme.HcRailOnlineContainer
import com.tanh.homecare_mobile.ui.theme.HcRailOnlineContent
import com.tanh.homecare_mobile.ui.theme.HcRailPillSurface
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcTypography

sealed class TechNavigationItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Jobs : TechNavigationItem(
        title = "Điều phối",
        selectedIcon = Icons.Filled.Engineering,
        unselectedIcon = Icons.Outlined.Engineering
    )
    data object Schedule : TechNavigationItem(
        title = "Ca trực",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    )
    data object History : TechNavigationItem(
        title = "Thu nhập",
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    )
    data object Profile : TechNavigationItem(
        title = "Hồ sơ KTV",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianMainScaffold(
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    isShiftOnline: Boolean = true,
    onToggleShiftOnline: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    onNavigateToNotifications: () -> Unit = {},
    content: @Composable (selectedTab: Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var currentTab by rememberSaveable { mutableIntStateOf(selectedTabIndex) }

    BackHandler(enabled = currentTab != 0) {
        currentTab = 0
        onTabSelected(0)
    }

    val navItems = listOf(
        TechNavigationItem.Jobs,
        TechNavigationItem.Schedule,
        TechNavigationItem.History,
        TechNavigationItem.Profile
    )

    val industrialSlate = HcBrandRail

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HcBrandLogo(
                            size = 32.dp,
                            withContainer = true,
                            containerColor = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.tech_brand_name),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        // Interactive Online / Offline Shift Switch Pill
                        val shiftStateText = stringResource(if (isShiftOnline) R.string.tech_shift_pill_online else R.string.tech_shift_pill_offline)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(HcRadius.xl))
                                .background(
                                    if (isShiftOnline) HcRailOnlineContainer else HcRailPillSurface
                                )
                                .clickable(role = Role.Switch) { onToggleShiftOnline() }
                                .semantics { stateDescription = shiftStateText }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isShiftOnline) HcBrandSecondaryLight else HcStatusWarning)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = shiftStateText,
                                    color = if (isShiftOnline) HcRailOnlineContent else HcRailOfflineContent,
                                    style = HcTypography.badgeLabel
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToNotifications) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(containerColor = HcNotificationBadge) {
                                        Text(unreadNotificationCount.toString(), color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (unreadNotificationCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                contentDescription = stringResource(R.string.tech_notifications_desc),
                                tint = Color.White
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = industrialSlate,
                    titleContentColor = Color.White
                )
            )
        },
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
                    navItems.forEachIndexed { index, item ->
                        val isSelected = currentTab == index
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentTab = index
                                    onTabSelected(index)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title
                                )
                            },
                            label = {
                                Text(
                                    text = item.title,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = HcBrandSecondary,
                                selectedTextColor = HcBrandSecondary,
                                indicatorColor = HcBrandSecondary.copy(alpha = 0.14f),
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
                label = "TechTabCrossfade"
            ) { tab ->
                content(tab)
            }
        }
    }
}
