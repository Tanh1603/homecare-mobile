package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet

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
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Chọn ngôi nhà / Căn hộ",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Quản lý thiết bị và dịch vụ theo từng địa chỉ",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(households, key = { it.id }) { home ->
                    val isSelected = home.id == selectedHouseholdId
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.surface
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
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = home.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = home.address,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Đang chọn",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    onDismissRequest()
                    onAddNewHouseholdClick()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Thêm ngôi nhà mới")
            }

            Spacer(Modifier.height(24.dp))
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
            label = { Text("Tên gợi nhớ (VD: Nhà riêng, Chung cư S2) *") },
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
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            onDismissRequest()
                            onManageAddressesClick()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mở Sổ địa chỉ")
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
                fontSize = 12.sp
            )
        }
    }
}
