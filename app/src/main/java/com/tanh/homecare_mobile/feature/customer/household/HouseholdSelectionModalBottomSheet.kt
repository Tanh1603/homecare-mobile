package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseholdSelectionModalBottomSheet(
    sheetState: SheetState,
    households: List<HouseholdDto>,
    selectedHouseholdId: String?,
    onSelectHousehold: (HouseholdDto) -> Unit,
    onAddNewHouseholdClick: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = HcSpacing.lg, vertical = HcSpacing.md)
        ) {
            Text(
                text = "Chọn ngôi nhà / Căn hộ",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(HcSpacing.xs))
            Text(
                text = "Quản lý thiết bị và dịch vụ theo từng địa chỉ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(HcSpacing.base))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(HcSpacing.md))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
            ) {
                items(households, key = { it.id }) { home ->
                    val isSelected = home.id == selectedHouseholdId
                    Card(
                        shape = RoundedCornerShape(HcRadius.md),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectHousehold(home)
                                onDismissRequest()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HcSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(HcSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = home.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = home.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(HcSpacing.sm))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Đang chọn",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(HcSpacing.base))

            OutlinedButton(
                onClick = {
                    onDismissRequest()
                    onAddNewHouseholdClick()
                },
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HcTouchTarget.buttonHeight)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(HcSpacing.sm))
                Text("Thêm ngôi nhà mới", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun CreateHouseholdDialog(
    savedAddresses: List<UserAddressDto> = emptyList(),
    isSubmitting: Boolean = false,
    onManageAddressesClick: () -> Unit = {},
    onDismissRequest: () -> Unit,
    onConfirm: (name: String, defaultServiceAddressId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var selectedAddressId by remember(savedAddresses) {
        mutableStateOf(savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id)
    }
    var isError by remember { mutableStateOf(false) }

    HcFormBottomSheet(
        title = "Thêm ngôi nhà mới",
        subtitle = "Chọn địa chỉ chuẩn (Tỉnh/TP → Phường/Xã) từ Sổ địa chỉ để thợ đến đúng nơi.",
        isSubmitting = isSubmitting,
        hasUnsavedChanges = name.isNotBlank(),
        confirmLabel = "Lưu ngôi nhà",
        submittingLabel = "Đang lưu...",
        confirmEnabled = selectedAddressId != null,
        onDismiss = onDismissRequest,
        onConfirm = {
            val addrId = selectedAddressId
            if (name.isBlank() || addrId.isNullOrBlank()) {
                isError = true
            } else {
                onConfirm(name.trim(), addrId)
            }
        },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                isError = false
            },
            label = { HcSingleLineText("Tên gợi nhớ (VD: Nhà riêng, Chung cư S2) *") },
            singleLine = true,
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )

        if (savedAddresses.isEmpty()) {
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Chưa có địa chỉ trong Sổ địa chỉ. Vui lòng thêm địa chỉ chuẩn (Tỉnh/TP → Phường/Xã) trước.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            onDismissRequest()
                            onManageAddressesClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = HcTouchTarget.buttonHeight),
                        shape = RoundedCornerShape(HcRadius.md)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(HcSpacing.sm))
                        Text("Mở Sổ địa chỉ", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            SavedAddressSelector(
                addresses = savedAddresses,
                selectedAddressId = selectedAddressId,
                onSelectAddress = { addr ->
                    selectedAddressId = addr?.id
                    isError = false
                },
                onManageAddressesClick = {
                    onDismissRequest()
                    onManageAddressesClick()
                }
            )
        }

        if (isError) {
            Text(
                text = "Vui lòng nhập tên gợi nhớ và chọn địa chỉ từ Sổ địa chỉ",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
