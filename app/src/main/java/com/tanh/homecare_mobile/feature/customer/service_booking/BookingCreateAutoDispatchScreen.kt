package com.tanh.homecare_mobile.feature.customer.service_booking

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.media.ContentUriMediaSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.feature.customer.household.DeviceDto
import com.tanh.homecare_mobile.feature.customer.household.SavedAddressSelector
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import com.tanh.homecare_mobile.ui.components.HcDiscardChangesDialog
import com.tanh.homecare_mobile.ui.components.HcSearchableDropdownField
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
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
    val serviceAvailabilityState by viewModel.serviceAvailabilityState.collectAsState()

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
    var customStartTotalMinutes by rememberSaveable { mutableIntStateOf(8 * 60) }
    var successBookingId by remember { mutableStateOf<String?>(null) }

    val isWarrantyClaim = !warrantyId.isNullOrBlank()
    val hasPreferredProvider = !preferredProviderId.isNullOrBlank()
    val needsQuote = !isWarrantyClaim && selectedService?.priceType == "QUOTE_REQUIRED"
    val isWindowRange = needsQuote || isWarrantyClaim
    var bookingWindowAnchorMillis by rememberSaveable(
        selectedServiceId, selectedAddressId, selectedDeviceId, selectedTimeSlot,
        useCustomSchedule, customDayOffset, customStartTotalMinutes,
        selectedService?.estimatedDurationMinutes, needsQuote, isWarrantyClaim
    ) { mutableLongStateOf(System.currentTimeMillis()) }
    val upcomingDays = remember(bookingWindowAnchorMillis) {
        buildUpcomingBookingDays(bookingWindowAnchorMillis)
    }
    val customIsoDate = remember(bookingWindowAnchorMillis, customDayOffset) {
        isoDateForDayOffset(bookingWindowAnchorMillis, customDayOffset)
    }
    val selectedAddressObj = savedAddresses.firstOrNull { it.id == selectedAddressId }
    val normalizedSelectedProvince = selectedAddressObj?.provinceCode?.takeIf { it.isNotBlank() }
    val normalizedSelectedWard = selectedAddressObj?.wardCode?.takeIf { it.isNotBlank() }
    val fallbackCustomSlots = remember(bookingWindowAnchorMillis, customDayOffset, isWindowRange) {
        availableHourSlotsForDay(bookingWindowAnchorMillis, customDayOffset, isWindowRange = isWindowRange)
    }
    val loadedDayAvailability = (serviceAvailabilityState as? ServiceAvailabilityUiState.Loaded)
        ?.takeIf {
            it.availability.date == customIsoDate &&
                it.availability.serviceId == selectedServiceId &&
                it.provinceCode == normalizedSelectedProvince &&
                it.wardCode == normalizedSelectedWard
        }
        ?.availability
    val isMatchingError = (serviceAvailabilityState as? ServiceAvailabilityUiState.Error)?.let { err ->
        err.serviceId.isEmpty() || (
            err.serviceId == selectedServiceId &&
                err.dateIso == customIsoDate &&
                err.provinceCode == normalizedSelectedProvince &&
                err.wardCode == normalizedSelectedWard
            )
    } == true
    val isDayAvailabilityLoading = useCustomSchedule &&
        BookingViewModel.isValidUuid(selectedServiceId) &&
        loadedDayAvailability == null &&
        !isMatchingError
    val derivedDayAvailability = remember(
        loadedDayAvailability, customIsoDate, selectedService?.estimatedDurationMinutes, isWindowRange
    ) {
        loadedDayAvailability?.let { avail ->
            if (!avail.coverageMatched) {
                DerivedAvailabilitySlots(slots = emptyList(), nextAvailableIsoDate = null)
            } else {
                slotsFromSuggestedWindows(
                    isoDate = customIsoDate,
                    suggestedWindows = avail.suggestedWindows,
                    durationMinutes = avail.durationMinutes.takeIf { it > 0 }
                        ?: (selectedService?.estimatedDurationMinutes ?: 60),
                    isWindowRange = isWindowRange
                )
            }
        }
    }
    val availableCustomSlots = when {
        derivedDayAvailability != null -> derivedDayAvailability.slots
        isMatchingError || !BookingViewModel.isValidUuid(selectedServiceId) -> fallbackCustomSlots
        else -> emptyList()
    }
    val selectedCustomHourSlot = availableCustomSlots.firstOrNull {
        it.startHour * 60 + it.startMinute == customStartTotalMinutes
    } ?: availableCustomSlots.firstOrNull()
    val bookingWindow = if (useCustomSchedule) {
        selectedCustomHourSlot?.let { slot ->
            computeCustomBookingWindow(
                nowMillis = bookingWindowAnchorMillis,
                dayOffset = customDayOffset,
                hourSlot = slot,
                isWindowRange = isWindowRange,
                durationMinutes = selectedService?.estimatedDurationMinutes ?: 60
            )
        }
    } else {
        selectedTimeSlot?.let { slot ->
            if (isWindowRange) slot.window(bookingWindowAnchorMillis)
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

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearServiceAvailability()
        }
    }

    LaunchedEffect(
        useCustomSchedule,
        selectedServiceId,
        customIsoDate,
        selectedAddressObj?.provinceCode,
        selectedAddressObj?.wardCode
    ) {
        if (useCustomSchedule && BookingViewModel.isValidUuid(selectedServiceId)) {
            viewModel.loadServiceAvailability(
                serviceId = selectedServiceId,
                dateIso = customIsoDate,
                provinceCode = selectedAddressObj?.provinceCode,
                wardCode = selectedAddressObj?.wardCode
            )
        } else {
            viewModel.clearServiceAvailability()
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

    val defaultServiceId = if (hasValidInitialService) serviceId else catalogState.services.firstOrNull()?.id ?: ""
    val defaultAddressId = if (initialAddress.isNullOrBlank()) {
        savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id
    } else null
    val isBusy = createState is BookingCreateUiState.Submitting || isUploadingIssueMedia
    val hasUnsavedChanges = successBookingId == null && (
        notes.isNotBlank() ||
            selectedTimeSlot != null ||
            useCustomSchedule ||
            issueMediaIds != initialIssueMediaIds ||
            address.trim() != (initialAddress ?: "").trim() ||
            selectedServiceId != defaultServiceId ||
            selectedDeviceId != deviceId ||
            selectedAddressId != defaultAddressId
        )
    var showDiscardDialog by remember { mutableStateOf(false) }
    val attemptBack: () -> Unit = {
        when {
            isBusy -> Unit
            hasUnsavedChanges -> showDiscardDialog = true
            else -> onBackClick()
        }
    }
    BackHandler(enabled = isBusy || hasUnsavedChanges) {
        attemptBack()
    }
    if (showDiscardDialog) {
        HcDiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onBackClick()
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (needsQuote) "Yêu cầu báo giá" else "Đặt lịch dịch vụ") },
                navigationIcon = {
                    IconButton(onClick = attemptBack, enabled = !isBusy) {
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
                        val firstSlot = availableHourSlotsForDay(
                            System.currentTimeMillis(), customDayOffset, isWindowRange = isWindowRange
                        ).firstOrNull()
                        if (firstSlot != null) {
                            customStartTotalMinutes = firstSlot.startHour * 60 + firstSlot.startMinute
                        } else {
                            customDayOffset = 1
                            val tomorrowFirst = availableHourSlotsForDay(
                                System.currentTimeMillis(), 1, isWindowRange = isWindowRange
                            ).first()
                            customStartTotalMinutes = tomorrowFirst.startHour * 60 + tomorrowFirst.startMinute
                        }
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chọn ngày & giờ bắt đầu khác (bước 30 phút)")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (useCustomSchedule) {
                    val isBeyondQuickDays = customDayOffset >= upcomingDays.size
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(upcomingDays, key = { it.dayOffset }) { day ->
                            FilterChip(
                                selected = customDayOffset == day.dayOffset,
                                onClick = {
                                    customDayOffset = day.dayOffset
                                    val validSlots = availableHourSlotsForDay(
                                        bookingWindowAnchorMillis, day.dayOffset, isWindowRange = isWindowRange
                                    )
                                    if (validSlots.none { it.startHour * 60 + it.startMinute == customStartTotalMinutes }) {
                                        validSlots.firstOrNull()?.let {
                                            customStartTotalMinutes = it.startHour * 60 + it.startMinute
                                        }
                                    }
                                },
                                label = { Text(day.label) }
                            )
                        }
                        item(key = "pick-any-date") {
                            FilterChip(
                                selected = isBeyondQuickDays,
                                onClick = {
                                    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
                                    val todayCal = Calendar.getInstance(tz).apply {
                                        timeInMillis = bookingWindowAnchorMillis
                                        set(Calendar.HOUR_OF_DAY, 0)
                                        set(Calendar.MINUTE, 0)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }
                                    val currentCal = (todayCal.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_MONTH, customDayOffset.coerceIn(0, MAX_BOOKING_HORIZON_DAYS - 1))
                                    }
                                    val dialog = DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            val pickedCal = Calendar.getInstance(tz).apply {
                                                clear()
                                                set(year, month, dayOfMonth, 0, 0, 0)
                                            }
                                            val diffDays = TimeUnit.MILLISECONDS.toDays(
                                                pickedCal.timeInMillis - todayCal.timeInMillis
                                            ).toInt().coerceIn(0, MAX_BOOKING_HORIZON_DAYS - 1)
                                            customDayOffset = diffDays
                                            val validSlots = availableHourSlotsForDay(
                                                bookingWindowAnchorMillis, diffDays, isWindowRange = isWindowRange
                                            )
                                            if (validSlots.none { it.startHour * 60 + it.startMinute == customStartTotalMinutes }) {
                                                validSlots.firstOrNull()?.let {
                                                    customStartTotalMinutes = it.startHour * 60 + it.startMinute
                                                }
                                            }
                                        },
                                        currentCal.get(Calendar.YEAR),
                                        currentCal.get(Calendar.MONTH),
                                        currentCal.get(Calendar.DAY_OF_MONTH)
                                    )
                                    dialog.datePicker.minDate = todayCal.timeInMillis
                                    dialog.datePicker.maxDate = todayCal.timeInMillis + TimeUnit.DAYS.toMillis((MAX_BOOKING_HORIZON_DAYS - 1).toLong())
                                    dialog.show()
                                },
                                label = {
                                    Text(
                                        if (isBeyondQuickDays) formatCustomBookingDayLabel(bookingWindowAnchorMillis, customDayOffset)
                                        else "Chọn ngày khác..."
                                    )
                                }
                            )
                        }
                    }
                    loadedDayAvailability?.operatingBounds?.let { bounds ->
                        val startStr = bounds.earliestStart
                        val endStr = bounds.latestEnd
                        if (!startStr.isNullOrBlank() && !endStr.isNullOrBlank()) {
                            Text(
                                text = "Giờ phục vụ thực tế trong ngày: $startStr–$endStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isDayAvailabilityLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Đang kiểm tra khung giờ trống…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (loadedDayAvailability != null && !loadedDayAvailability.coverageMatched) {
                        Text(
                            text = "Địa chỉ đã chọn hiện nằm ngoài khu vực phục vụ của dịch vụ này.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (availableCustomSlots.isEmpty()) {
                        Text(
                            text = if (loadedDayAvailability != null && loadedDayAvailability.operatingBounds == null) {
                                "Đơn vị chưa có ca làm việc khả dụng trong ngày đã chọn."
                            } else {
                                "Ngày đã chọn hiện đã hết khung giờ trống, vui lòng chọn ngày khác."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        val nextIso = derivedDayAvailability?.nextAvailableIsoDate
                        val nextOffset = nextIso?.let { dayOffsetForIsoDate(bookingWindowAnchorMillis, it) }
                        if (nextIso != null && nextOffset != null && nextOffset in 0 until MAX_BOOKING_HORIZON_DAYS) {
                            OutlinedButton(
                                onClick = { customDayOffset = nextOffset }
                            ) {
                                val display = nextIso.split("-").reversed().joinToString("/")
                                Text("Chuyển sang ngày gần nhất còn trống ($display)")
                            }
                        }
                    } else {
                        val columns = 4
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableCustomSlots.chunked(columns).forEach { rowSlots ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowSlots.forEach { slot ->
                                        val slotMinutes = slot.startHour * 60 + slot.startMinute
                                        FilterChip(
                                            selected = selectedCustomHourSlot?.let {
                                                it.startHour * 60 + it.startMinute == slotMinutes
                                            } == true,
                                            onClick = { customStartTotalMinutes = slotMinutes },
                                            label = { Text(slot.label, maxLines = 1) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowSlots.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!needsQuote && !isWarrantyClaim && selectedService != null) {
                val endLabel = formatLocalBookingTime(bookingWindow?.end)
                val durationLabel = selectedService.estimatedDurationMinutes.coerceAtLeast(1)
                Text(
                    if (endLabel != null) "Thời lượng dịch vụ $durationLabel phút · dự kiến xong lúc $endLabel."
                    else "Lịch được tính theo thời lượng dịch vụ $durationLabel phút.",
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
                                val isUnknown = preview.outcomeStatus.equals("UNKNOWN", ignoreCase = true)
                                val summaryText = when {
                                    isUnknown -> "Hệ thống điều phối đang kiểm tra quá tải tạm thời, vui lòng thử lại."
                                    preview.status == "AVAILABLE" && preview.feasibleViaReplan ->
                                        "Có thể điều phối ca phù hợp cho khung giờ này (dự kiến, chưa giữ chỗ)."
                                    preview.status == "AVAILABLE" ->
                                        "Có thể phục vụ khung giờ này (dự kiến, chưa giữ chỗ)."
                                    preview.status == "MISSING_REQUIRED_INFO" ->
                                        "Cần bổ sung thông tin thiết bị trước khi đặt trực tiếp."
                                    preview.status == "DEPENDENCY_UNAVAILABLE" ->
                                        "Hệ thống kiểm tra tạm thời gián đoạn."
                                    else -> "Chưa thể phục vụ khung giờ hoặc thiết bị này."
                                }
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        isUnknown -> MaterialTheme.colorScheme.onSurfaceVariant
                                        preview.status == "AVAILABLE" -> MaterialTheme.hcSemanticColors.success
                                        preview.status == "UNAVAILABLE" -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (preview.status == "AVAILABLE") {
                                    Text(
                                        text = "Đã trừ thời gian chuẩn bị, di chuyển & thu dọn (${preview.bufferPrepMinutes + preview.bufferTravelMinutes}p trước / ${preview.bufferCleanupMinutes}p sau).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                preview.messages.forEach { msg ->
                                    Text(text = "• $msg", style = MaterialTheme.typography.bodySmall)
                                }
                                if (preview.status == "DEPENDENCY_UNAVAILABLE" || isUnknown) {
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
                    val feeLabel = if (fee > 0) String.format(Locale.GERMANY, "%,d ₫", fee) else "Miễn phí"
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
                    createState !is BookingCreateUiState.QuoteRequestSent && !isUploadingIssueMedia &&
                    !((availabilityState as? AvailabilityPreviewUiState.Loaded)?.preview?.status in setOf("UNAVAILABLE", "MISSING_REQUIRED_INFO")),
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
