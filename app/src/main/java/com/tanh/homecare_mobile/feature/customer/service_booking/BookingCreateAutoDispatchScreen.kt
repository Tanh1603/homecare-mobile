package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.household.SavedAddressSelector
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import com.tanh.homecare_mobile.ui.components.HcSearchableDropdownField
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingCreateAutoDispatchScreen(
    serviceId: String,
    deviceId: String? = null,
    warrantyId: String? = null,
    preferredProviderId: String? = null,
    initialAddress: String? = null,
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onBookingCreated: (bookingId: String) -> Unit,
    savedAddresses: List<UserAddressDto> = emptyList(),
    onManageAddressesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val createState by viewModel.createState.collectAsState()
    val catalogState by viewModel.catalogState.collectAsState()

    val hasValidInitialService = remember(serviceId) { BookingViewModel.isValidUuid(serviceId) }
    var selectedServiceId by remember(serviceId, catalogState.services) {
        mutableStateOf(
            if (hasValidInitialService) serviceId
            else catalogState.services.firstOrNull()?.id ?: ""
        )
    }
    val selectedService = catalogState.services.firstOrNull { it.id == selectedServiceId }

    var selectedAddressId by remember(savedAddresses, initialAddress) {
        mutableStateOf(
            if (initialAddress.isNullOrBlank()) {
                savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id
            } else null
        )
    }
    var address by remember { mutableStateOf(initialAddress ?: "") }
    var notes by remember { mutableStateOf("") }
    var selectedTimeSlotIndex by remember { mutableIntStateOf(0) }
    var successBookingId by remember { mutableStateOf<String?>(null) }

    val isWarrantyClaim = !warrantyId.isNullOrBlank()
    val hasPreferredProvider = !preferredProviderId.isNullOrBlank()

    val timeSlots = listOf(
        "Hôm nay (Trong 2 giờ tới)",
        "Sáng mai (08:00 - 12:00)",
        "Chiều mai (13:30 - 17:30)"
    )

    LaunchedEffect(createState) {
        when (val state = createState) {
            is BookingCreateUiState.Success -> {
                successBookingId = state.booking.id
            }
            is BookingCreateUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    if (successBookingId != null) {
        val bId = successBookingId!!
        AlertDialog(
            onDismissRequest = {
                viewModel.resetCreateState()
                onBookingCreated(bId)
            },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text("Đặt lịch thành công!", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Mã đặt lịch: #$bId", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (isWarrantyClaim) {
                            "Yêu cầu bảo hành miễn phí 0 ₫ đã được gửi tới hệ thống. Hệ thống AI đang ưu tiên điều phối thợ kỹ thuật chính hãng gần bạn nhất."
                        } else if (hasPreferredProvider) {
                            "Yêu cầu đã được gửi tới đơn vị sửa chữa yêu thích của bạn (+25 điểm ưu tiên Auto-Dispatch)."
                        } else {
                            "Hệ thống AI Auto-Dispatch đang quét kỹ thuật viên trong bán kính 10km và điều phối thợ có tay nghề phù hợp nhất."
                        },
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetCreateState()
                        onBookingCreated(bId)
                    }
                ) {
                    Text("Theo dõi trong Hoạt động")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Đặt lịch dịch vụ") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Banner chế độ đặt lịch trực quan
            when {
                isWarrantyClaim -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "YÊU CẦU BẢO HÀNH MIỄN PHÍ 0 ₫",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1B5E20)
                                )
                                Text(
                                    text = "Áp dụng theo hợp đồng bảo hành điện tử chính hãng. Bạn không phải thanh toán tiền công kiểm tra.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    }
                }
                hasPreferredProvider -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF512DA8), modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "ĐẶT THỢ QUEN (+25đ Ưu tiên)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF311B92)
                                )
                                Text(
                                    text = "Ưu tiên phân công kỹ thuật viên của đơn vị quen thuộc mà bạn đã chọn.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF512DA8)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Handyman, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "ĐẶT LỊCH DỊCH VỤ NHANH",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Hệ thống kết nối đơn vị dịch vụ có kỹ thuật viên phù hợp theo khu vực địa chỉ của bạn.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Chọn địa chỉ chuẩn từ Sổ địa chỉ (Tỉnh/TP -> Phường/Xã + địa chỉ chi tiết)
            Text("Địa chỉ thực hiện dịch vụ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (savedAddresses.isNotEmpty()) {
                SavedAddressSelector(
                    addresses = savedAddresses,
                    selectedAddressId = selectedAddressId,
                    onSelectAddress = { addr -> selectedAddressId = addr?.id },
                    onManageAddressesClick = onManageAddressesClick
                )
            } else {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bạn chưa có địa chỉ chuẩn trong Sổ địa chỉ",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Vui lòng thêm địa chỉ theo chuẩn Tỉnh/TP → Phường/Xã để xác định chính xác vùng phục vụ.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onManageAddressesClick,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thêm địa chỉ trong Sổ địa chỉ")
                        }
                    }
                }
            }

            // Khung giờ mong muốn
            Text("Khung giờ mong muốn", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timeSlots.forEachIndexed { index, slot ->
                    FilterChip(
                        selected = selectedTimeSlotIndex == index,
                        onClick = { selectedTimeSlotIndex = index },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(slot)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Mô tả sự cố
            if (!hasValidInitialService) {
                HcSearchableDropdownField(
                    label = "Dịch vụ cần đặt *",
                    selectedText = selectedService?.name ?: "",
                    placeholder = "Chọn dịch vụ từ danh mục",
                    sheetTitle = "Chọn dịch vụ",
                    searchPlaceholder = "Tìm dịch vụ sửa chữa, bảo dưỡng...",
                    items = catalogState.services,
                    itemKey = { it.id },
                    itemLabel = { it.name },
                    itemSubtitle = { "${it.categoryVi} • ${it.formattedPrice}" },
                    selectedKey = selectedServiceId.takeIf { it.isNotBlank() },
                    isLoading = catalogState.isLoading,
                    errorMessage = catalogState.errorMessage,
                    onRetry = { viewModel.loadServices() },
                    onSelect = { picked -> selectedServiceId = picked.id }
                )
            }

            Text("Mô tả hiện tượng / Yêu cầu chi tiết", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("VD: Điều hòa bật không mát, có tiếng kêu rè rè ở cục nóng...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            HorizontalDivider()

            // Chi phí ước tính
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chi phí dự kiến:", fontSize = 15.sp)
                Text(
                    text = if (isWarrantyClaim) "0 ₫ (Miễn phí)" else "Theo giá niêm yết dịch vụ",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isWarrantyClaim) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val selectedSaved = savedAddresses.firstOrNull { it.id == selectedAddressId }
                    if (selectedAddressId.isNullOrBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng chọn hoặc thêm địa chỉ chuẩn từ Sổ địa chỉ")
                        }
                        return@Button
                    }
                    val resolvedServiceId = selectedServiceId.trim()
                    if (!BookingViewModel.isValidUuid(resolvedServiceId)) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng chọn dịch vụ cần đặt trước khi xác nhận")
                        }
                        return@Button
                    }
                    val resolvedDeviceId = deviceId?.trim()?.takeIf { BookingViewModel.isValidUuid(it) }
                    val resolvedProviderId = preferredProviderId?.trim()?.takeIf { BookingViewModel.isValidUuid(it) }
                    val resolvedAddressText = selectedSaved?.formattedAddress ?: address.trim()

                    if (isWarrantyClaim && resolvedDeviceId != null) {
                        viewModel.createWarrantyClaimBooking(
                            serviceId = resolvedServiceId,
                            deviceId = resolvedDeviceId,
                            warrantyId = warrantyId!!.trim(),
                            address = resolvedAddressText,
                            notes = notes.trim().ifEmpty { null },
                            serviceAddressId = selectedAddressId
                        )
                    } else if (hasPreferredProvider && resolvedProviderId != null) {
                        viewModel.createPreferredProviderBooking(
                            serviceId = resolvedServiceId,
                            providerId = resolvedProviderId,
                            deviceId = resolvedDeviceId,
                            address = resolvedAddressText,
                            notes = notes.trim().ifEmpty { null },
                            serviceAddressId = selectedAddressId
                        )
                    } else {
                        viewModel.createStandardMarketplaceBooking(
                            serviceId = resolvedServiceId,
                            deviceId = resolvedDeviceId,
                            address = resolvedAddressText,
                            notes = notes.trim().ifEmpty { null },
                            serviceAddressId = selectedAddressId
                        )
                    }
                },
                enabled = createState !is BookingCreateUiState.Submitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (createState is BookingCreateUiState.Submitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isWarrantyClaim) "Xác nhận yêu cầu bảo hành 0 ₫" else "Xác nhận đặt lịch dịch vụ",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
