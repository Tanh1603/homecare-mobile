package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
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
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.core.media.ContentUriMediaSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.feature.customer.household.DeviceDto
import com.tanh.homecare_mobile.feature.customer.household.SavedAddressSelector
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import com.tanh.homecare_mobile.ui.components.HcSearchableDropdownField
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Modifier.BookingCreateAutoDispatchScreen(
    serviceId: String,
    deviceId: String? = null,
    warrantyId: String? = null,
    preferredProviderId: String? = null,
    initialAddress: String? = null,
    orderId: String? = null,
    orderLineId: String? = null,
    purpose: String? = null,
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onBookingCreated: (bookingId: String) -> Unit,
    onQuoteRequestSent: (requestId: String) -> Unit,
    savedAddresses: List<UserAddressDto> = emptyList(),
    availableDevices: List<DeviceDto> = emptyList(),
    isLoadingDevices: Boolean = false,
    deviceLoadError: String? = null,
    onRetryLoadDevices: () -> Unit = {},
    mediaUploadRepository: MediaUploadRepository,
    initialIssueMediaIds: List<String> = emptyList(),
    onManageAddressesClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val createState by viewModel.createState.collectAsState()
    val catalogState by viewModel.catalogState.collectAsState()
    val availabilityState by viewModel.availabilityPreviewState.collectAsState()

    val hasValidInitialService = remember(serviceId) { BookingViewModel.isValidUuid(serviceId) }
    var selectedServiceId by remember(serviceId, catalogState.services) {
        mutableStateOf(
            if (hasValidInitialService) serviceId
            else catalogState.services.firstOrNull()?.id ?: ""
        )
    }
    val catalogService = catalogState.services.firstOrNull { it.id == selectedServiceId }
    val serviceDetails by produceState<Result<ServiceOfferingDto>?>(null, selectedServiceId, catalogService) {
        value = null
        if (catalogService == null && BookingViewModel.isValidUuid(selectedServiceId)) {
            value = viewModel.loadServiceDetails(selectedServiceId)
        }
    }
    val selectedService = catalogService ?: serviceDetails?.getOrNull()?.takeIf { it.id == selectedServiceId }

    var selectedAddressId by remember(savedAddresses, initialAddress) {
        mutableStateOf(
            if (initialAddress.isNullOrBlank()) {
                savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id
            } else null
        )
    }
    var address by remember { mutableStateOf(initialAddress ?: "") }
    var selectedDeviceId by remember(deviceId) { mutableStateOf(deviceId) }
    var issueMediaIds by rememberSaveable(initialIssueMediaIds) {
        mutableStateOf(ArrayList(initialIssueMediaIds))
    }
    var isUploadingIssueMedia by remember { mutableStateOf(false) }
    var issueMediaUploadProgress by remember { mutableStateOf(0) }
    var issueMediaUploadError by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }
    var selectedTimeSlot by rememberSaveable { mutableStateOf<BookingTimeSlot?>(null) }
    var useCustomSchedule by rememberSaveable { mutableStateOf(false) }
    var customDayOffset by rememberSaveable { mutableIntStateOf(1) }
    var customHourStart by rememberSaveable { mutableIntStateOf(8) }
    var successBookingId by remember { mutableStateOf<String?>(null) }

    val isWarrantyClaim = !warrantyId.isNullOrBlank()
    val hasPreferredProvider = !preferredProviderId.isNullOrBlank()
    val needsQuote = !isWarrantyClaim && selectedService?.priceType == "QUOTE_REQUIRED"
    var bookingWindowAnchorMillis by rememberSaveable(
        selectedServiceId, selectedAddressId, selectedDeviceId, selectedTimeSlot,
        useCustomSchedule, customDayOffset, customHourStart,
        selectedService?.estimatedDurationMinutes, needsQuote, isWarrantyClaim
    ) { mutableLongStateOf(System.currentTimeMillis()) }
    val upcomingDays = remember(bookingWindowAnchorMillis) {
        buildUpcomingBookingDays(bookingWindowAnchorMillis)
    }
    val availableCustomSlots = remember(bookingWindowAnchorMillis, customDayOffset) {
        availableHourSlotsForDay(bookingWindowAnchorMillis, customDayOffset)
    }
    val selectedCustomHourSlot = availableCustomSlots.firstOrNull { it.startHour == customHourStart }
        ?: availableCustomSlots.firstOrNull()
    val bookingWindow = if (useCustomSchedule) {
        selectedCustomHourSlot?.let { slot ->
            computeCustomBookingWindow(
                nowMillis = bookingWindowAnchorMillis,
                dayOffset = customDayOffset,
                hourSlot = slot,
                isWindowRange = needsQuote || isWarrantyClaim,
                durationMinutes = selectedService?.estimatedDurationMinutes ?: 60
            )
        }
    } else {
        selectedTimeSlot?.let { slot ->
            if (needsQuote || isWarrantyClaim) slot.window(bookingWindowAnchorMillis)
            else slot.appointment(bookingWindowAnchorMillis, selectedService?.estimatedDurationMinutes ?: 60)
        }
    }

    val issueMediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_BOOKING_ISSUE_MEDIA)
    ) { uris ->
        if (uris.isNotEmpty() && issueMediaIds.size < MAX_BOOKING_ISSUE_MEDIA && !isUploadingIssueMedia) {
            scope.launch {
                isUploadingIssueMedia = true
                issueMediaUploadError = null
                uris.take(remainingBookingIssueMediaSlots(issueMediaIds.size)).forEach { uri ->
                    val result = mediaUploadRepository.uploadMedia(
                        purpose = MediaPurpose.PRIVATE_IMAGE,
                        source = ContentUriMediaSource(context.contentResolver, uri, "booking_issue"),
                        onProgress = { issueMediaUploadProgress = it }
                    )
                    result.fold(
                        onSuccess = { uploaded ->
                            issueMediaIds = ArrayList(addBookingIssueMedia(issueMediaIds, uploaded.mediaId))
                        },
                        onFailure = { error ->
                            issueMediaUploadError = error.message ?: "Không thể tải ảnh sự cố lên."
                        }
                    )
                }
                isUploadingIssueMedia = false
                issueMediaUploadProgress = 0
            }
        }
    }

    LaunchedEffect(createState) {
        when (val state = createState) {
            is BookingCreateUiState.Success -> {
                successBookingId = state.booking.id
            }
            is BookingCreateUiState.QuoteRequestSent -> {
                viewModel.resetCreateState()
                onQuoteRequestSent(state.requestId)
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
                    tint = MaterialTheme.hcSemanticColors.success,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text("Đặt lịch thành công!", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Bạn có thể theo dõi lịch trong Hoạt động.")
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
                title = { Text(if (needsQuote) "Yêu cầu báo giá" else "Đặt lịch dịch vụ") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = this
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
            val flowTitle = when {
                isWarrantyClaim -> "Yêu cầu bảo hành thiết bị (0 ₫)"
                needsQuote -> "Quy trình khảo sát & báo giá"
                purpose?.equals("INSTALLATION", ignoreCase = true) == true -> "Đặt lịch lắp đặt thiết bị"
                else -> "Đặt lịch trực tiếp theo giá niêm yết"
            }
            val flowDescription = when {
                isWarrantyClaim -> "Yêu cầu được chuyển tới đơn vị phụ trách để kiểm tra và xử lý theo phạm vi bảo hành."
                needsQuote -> "Đơn vị cung cấp sẽ xem xét yêu cầu, hẹn khảo sát nếu cần và gửi báo giá trước khi bạn xác nhận sửa chữa."
                purpose?.equals("INSTALLATION", ignoreCase = true) == true -> "Đặt lịch cho kỹ thuật viên lắp đặt thiết bị thuộc đơn hàng của bạn."
                else -> "Hệ thống điều phối kỹ thuật viên theo lịch hẹn; mọi chi phí phát sinh đều cần bạn phê duyệt."
            }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = flowTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = flowDescription,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (hasPreferredProvider) {
                        Text(
                            text = "Ưu tiên đơn vị/thợ bạn đã chọn",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (hasValidInitialService && selectedService != null) {
                Text(selectedService.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (needsQuote) {
                selectedService?.providerName?.takeIf { it.isNotBlank() }?.let {
                    Text("Đơn vị tiếp nhận: $it", style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Chọn địa chỉ chuẩn từ Sổ địa chỉ (Tỉnh/TP -> Phường/Xã + địa chỉ chi tiết)
            Text("Địa chỉ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                            text = "Cần thêm địa chỉ để đặt lịch",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Button(
                            onClick = onManageAddressesClick,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thêm địa chỉ")
                        }
                    }
                }
            }

            Text(
                when {
                    needsQuote -> "Giờ khảo sát mong muốn"
                    isWarrantyClaim -> "Khung giờ mong muốn"
                    else -> "Thời điểm bắt đầu"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BookingTimeSlot.entries.forEach { slot ->
                    val durationMinutes = selectedService?.estimatedDurationMinutes?.coerceAtLeast(1) ?: 60
                    val slotLabel = if (!needsQuote && !isWarrantyClaim) {
                        val start = if (!useCustomSchedule && selectedTimeSlot == slot) bookingWindow?.start
                            else slot.appointment(System.currentTimeMillis(), durationMinutes).start
                        "${formatLocalBookingTime(start) ?: slot.label} · khoảng $durationMinutes phút"
                    } else {
                        slot.label
                    }
                    FilterChip(
                        selected = !useCustomSchedule && selectedTimeSlot == slot,
                        onClick = {
                            useCustomSchedule = false
                            selectedTimeSlot = slot
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(slotLabel)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                FilterChip(
                    selected = useCustomSchedule,
                    onClick = {
                        useCustomSchedule = true
                        selectedTimeSlot = null
                        val firstSlot = availableHourSlotsForDay(System.currentTimeMillis(), customDayOffset).firstOrNull()
                        if (firstSlot != null) {
                            customHourStart = firstSlot.startHour
                        } else {
                            customDayOffset = 1
                            customHourStart = BOOKING_HOUR_SLOTS.first().startHour
                        }
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chọn ngày & khung giờ khác")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (useCustomSchedule) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(upcomingDays, key = { it.dayOffset }) { day ->
                            FilterChip(
                                selected = customDayOffset == day.dayOffset,
                                onClick = {
                                    customDayOffset = day.dayOffset
                                    val validSlots = availableHourSlotsForDay(bookingWindowAnchorMillis, day.dayOffset)
                                    if (validSlots.none { it.startHour == customHourStart }) {
                                        validSlots.firstOrNull()?.let { customHourStart = it.startHour }
                                    }
                                },
                                label = { Text(day.label) }
                            )
                        }
                    }
                    if (availableCustomSlots.isEmpty()) {
                        Text(
                            text = "Hôm nay đã hết khung giờ nhận lịch, vui lòng chọn ngày mai hoặc ngày khác.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableCustomSlots.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { slot ->
                                        FilterChip(
                                            selected = selectedCustomHourSlot?.startHour == slot.startHour,
                                            onClick = { customHourStart = slot.startHour },
                                            label = { Text(slot.label) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!needsQuote && !isWarrantyClaim && selectedService != null) {
                Text(
                    "Lịch được tính theo thời lượng dịch vụ ${selectedService.estimatedDurationMinutes.coerceAtLeast(1)} phút.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

            Text("Mô tả sự cố", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("Ví dụ: Máy lạnh bật nhưng không mát") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            if (isLoadingDevices) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Đang tải thiết bị gia đình…", style = MaterialTheme.typography.bodySmall)
                }
            } else if (deviceLoadError != null) {
                Text(deviceLoadError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(onClick = onRetryLoadDevices) { Text("Tải lại thiết bị") }
            } else if (availableDevices.isNotEmpty()) {
                val selectedDevice = availableDevices.firstOrNull { it.id == selectedDeviceId }
                HcSearchableDropdownField(
                    label = "Thiết bị gia đình (tùy chọn)",
                    selectedText = selectedDevice?.let { "${it.name} (${it.brand})" } ?: "",
                    placeholder = "Chọn thiết bị cần phục vụ",
                    sheetTitle = "Chọn thiết bị gia đình",
                    searchPlaceholder = "Tìm tên hoặc hãng thiết bị...",
                    items = availableDevices,
                    itemKey = { it.id },
                    itemLabel = { it.name },
                    itemSubtitle = { listOfNotNull(it.brand.takeIf { b -> b.isNotBlank() }, it.model).joinToString(" • ") },
                    selectedKey = selectedDeviceId,
                    isLoading = false,
                    errorMessage = null,
                    onRetry = {},
                    onSelect = { picked -> selectedDeviceId = picked.id }
                )
            } else {
                Text(
                    "Chưa có thiết bị trong hồ sơ gia đình. Một số dịch vụ cần thiết bị đã xác minh để kiểm tra tương thích.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text("Ảnh sự cố (tối đa $MAX_BOOKING_ISSUE_MEDIA)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Button(
                enabled = !isUploadingIssueMedia && remainingBookingIssueMediaSlots(issueMediaIds.size) > 0,
                onClick = {
                    issueMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) { Text(if (isUploadingIssueMedia) "Đang tải ảnh…" else "Chọn ảnh") }
            if (isUploadingIssueMedia) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Đang tải ảnh lên: $issueMediaUploadProgress%", style = MaterialTheme.typography.bodySmall)
                }
            }
            issueMediaUploadError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (issueMediaIds.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    issueMediaIds.forEachIndexed { index, mediaId ->
                        FilterChip(
                            selected = true,
                            onClick = { issueMediaIds = ArrayList(issueMediaIds.filterNot { it == mediaId }) },
                            label = { Text("Ảnh #${index + 1} ×") }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Kiểm tra lịch trống & tương thích (MVP-05.1 — không giữ chỗ)
            LaunchedEffect(
                selectedServiceId, selectedAddressId, selectedDeviceId, selectedTimeSlot,
                selectedService?.estimatedDurationMinutes, needsQuote, isWarrantyClaim, bookingWindow
            ) {
                if (!isWarrantyClaim && BookingViewModel.isValidUuid(selectedServiceId)
                    && !selectedAddressId.isNullOrBlank() && bookingWindow != null) {
                    viewModel.previewAvailability(
                        serviceId = selectedServiceId,
                        serviceAddressId = selectedAddressId,
                        deviceId = selectedDeviceId,
                        deviceType = null,
                        preferredStart = bookingWindow.start,
                        preferredEnd = bookingWindow.end
                    )
                } else {
                    viewModel.clearAvailabilityPreview()
                }
            }
            val retryAvailabilityPreview = {
                val addressId = selectedAddressId
                if (!isWarrantyClaim && BookingViewModel.isValidUuid(selectedServiceId)
                    && !addressId.isNullOrBlank() && (bookingWindow != null || selectedTimeSlot != null)) {
                    bookingWindowAnchorMillis = System.currentTimeMillis()
                } else {
                    viewModel.clearAvailabilityPreview()
                }
            }
            if (!isWarrantyClaim && BookingViewModel.isValidUuid(selectedServiceId)) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Kiểm tra khả năng phục vụ (dự kiến)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        when (val state = availabilityState) {
                            AvailabilityPreviewUiState.Idle -> {
                                Text(
                                    text = "Chọn địa chỉ và khung giờ để xem khả năng phục vụ.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            AvailabilityPreviewUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Đang kiểm tra lịch trống & tương thích...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            is AvailabilityPreviewUiState.Loaded -> {
                                val preview = state.preview
                                val summaryText = when (preview.status) {
                                    "AVAILABLE" -> "Có thể phục vụ khung giờ này (dự kiến, chưa giữ chỗ)."
                                    "MISSING_REQUIRED_INFO" -> "Cần bổ sung thông tin thiết bị trước khi đặt trực tiếp."
                                    "DEPENDENCY_UNAVAILABLE" -> "Hệ thống kiểm tra tạm thời gián đoạn."
                                    else -> "Chưa thể phục vụ khung giờ hoặc thiết bị này."
                                }
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = when (preview.status) {
                                        "AVAILABLE" -> MaterialTheme.hcSemanticColors.success
                                        "UNAVAILABLE" -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                preview.messages.forEach { msg ->
                                    Text(text = "• $msg", style = MaterialTheme.typography.bodySmall)
                                }
                                if (preview.status == "DEPENDENCY_UNAVAILABLE") {
                                    Button(
                                        onClick = retryAvailabilityPreview,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Thử lại")
                                    }
                                }
                            }
                            is AvailabilityPreviewUiState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Button(
                                    onClick = retryAvailabilityPreview,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Thử lại")
                                }
                            }
                        }
                    }
                }
            }

            // Chi phí ước tính
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chi phí dự kiến", fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(
                    text = when {
                        isWarrantyClaim -> "0 ₫ (Bảo hành)"
                        needsQuote -> "Chờ báo giá"
                        selectedService != null -> selectedService.formattedPrice
                        selectedServiceId.isBlank() -> "Chọn dịch vụ"
                        serviceDetails?.isFailure == true -> "Chưa tải được giá"
                        else -> "Đang tải giá"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isWarrantyClaim) MaterialTheme.hcSemanticColors.success else MaterialTheme.colorScheme.secondary
                )
            }
            if (!isWarrantyClaim && selectedService != null) {
                val fee = selectedService.inspectionFee
                if (fee != null && (needsQuote || fee > 0)) {
                    val feeLabel = if (fee > 0) String.format(java.util.Locale.GERMANY, "%,d ₫", fee) else "Miễn phí"
                    Text("Phí khảo sát: $feeLabel", style = MaterialTheme.typography.bodyMedium)
                    if (fee > 0) {
                        val policy = when (selectedService.inspectionFeePolicy) {
                            "CREDIT_FULL" -> "Khấu trừ khi tiếp tục sửa chữa."
                            "NON_CREDITABLE" -> "Thu riêng, không khấu trừ vào phí sửa chữa."
                            else -> null
                        }
                        policy?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val service = selectedService ?: return@Button
                    val addressId = selectedAddressId
                    if (addressId.isNullOrBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("Vui lòng chọn hoặc thêm địa chỉ.") }
                        return@Button
                    }
                    val window = bookingWindow ?: selectedTimeSlot?.let { slot ->
                        if (needsQuote || isWarrantyClaim) {
                            slot.window(System.currentTimeMillis())
                        } else {
                            slot.appointment(System.currentTimeMillis(), service.estimatedDurationMinutes)
                        }
                    } ?: return@Button
                    viewModel.submitServiceOrder(
                        service = service,
                        warrantyId = warrantyId?.trim()?.takeIf { it.isNotEmpty() },
                        preferredProviderId = preferredProviderId?.trim()?.takeIf { BookingViewModel.isValidUuid(it) },
                        deviceId = selectedDeviceId?.trim()?.takeIf { BookingViewModel.isValidUuid(it) },
                        address = savedAddresses.firstOrNull { it.id == addressId }?.formattedAddress ?: address.trim(),
                        notes = notes.trim().ifEmpty { null },
                        addressId = addressId,
                        window = window,
                        issueMediaIds = issueMediaIds,
                        orderId = orderId?.trim()?.takeIf { it.isNotEmpty() },
                        orderLineId = orderLineId?.trim()?.takeIf { it.isNotEmpty() },
                        purpose = purpose?.trim()?.takeIf { it.isNotEmpty() }
                    )
                },
                enabled = (bookingWindow != null || selectedTimeSlot != null) && selectedService != null &&
                    createState !is BookingCreateUiState.Submitting &&
                    createState !is BookingCreateUiState.QuoteRequestSent && !isUploadingIssueMedia,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (createState is BookingCreateUiState.Submitting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isWarrantyClaim -> "Xác nhận yêu cầu bảo hành"
                            needsQuote -> "Gửi yêu cầu báo giá"
                            else -> "Xác nhận đặt lịch dịch vụ"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
