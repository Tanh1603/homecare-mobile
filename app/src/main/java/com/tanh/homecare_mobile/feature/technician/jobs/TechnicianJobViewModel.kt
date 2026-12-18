package com.tanh.homecare_mobile.feature.technician.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.core.format.formatSpecialtyLabel
import com.tanh.homecare_mobile.core.media.MediaContentSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto
import com.tanh.homecare_mobile.feature.technician.CreatePartsRequestInput
import com.tanh.homecare_mobile.feature.technician.PartsRequestDto
import com.tanh.homecare_mobile.feature.technician.PartsUsageDto
import com.tanh.homecare_mobile.feature.technician.RecordPartsUsageRequest
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EvidenceUploadStatus {
    UPLOADING,
    UPLOADED,
    FAILED
}

data class EvidenceUploadItem(
    val localId: String,
    val localUriString: String,
    val fileName: String,
    val contentType: String,
    val status: EvidenceUploadStatus,
    val progress: Int = 0,
    val mediaId: String? = null,
    val errorMessage: String? = null
)

data class TechJobUiState(
    val isLoading: Boolean = false,
    val isLoadingDetail: Boolean = false,
    val hasLoadedJobs: Boolean = false,
    val jobsLoadError: String? = null,
    val detailLoadError: String? = null,
    val detailErrorBookingId: String? = null,
    val isSubmittingAction: Boolean = false,
    val isShiftOnline: Boolean = true,
    val technicianDisplayTitle: String = "Kỹ thuật viên HomeCare",
    val assignedJobs: List<BookingDto> = emptyList(),
    val inProgressJobs: List<BookingDto> = emptyList(),
    val completedJobs: List<BookingDto> = emptyList(),
    val activeJob: BookingDto? = null,
    val timeline: List<BookingHistoryDto> = emptyList(),
    val partsRequests: List<PartsRequestDto> = emptyList(),
    val partsUsage: List<PartsUsageDto> = emptyList(),
    val evidenceUploads: List<EvidenceUploadItem> = emptyList(),
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null
)

class TechnicianJobViewModel(
    private val repository: TechnicianRepository,
    private val mediaUploadRepository: MediaUploadRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechJobUiState())
    val uiState: StateFlow<TechJobUiState> = _uiState.asStateFlow()

    private var dashboardLoaded = false
    private var jobsRefresh: Job? = null
    private var detailLoadJob: Job? = null
    private var requestedDetailBookingId: String? = null
    private val uploadJobs = mutableMapOf<String, Job>()
    private val uploadSources = mutableMapOf<String, Pair<MediaPurpose, MediaContentSource>>()

    fun ensureDashboardLoaded() {
        if (dashboardLoaded) return
        dashboardLoaded = true
        loadJobs()
        syncOnlineStatus()
    }

    fun syncOnlineStatus() {
        viewModelScope.launch {
            repository.getTechnicianProfile("me").onSuccess { profile ->
                val suffix = profile.providerName.trim().ifBlank {
                    profile.specialties
                        .filter { it.isNotBlank() }
                        .map { formatSpecialtyLabel(it) }
                        .joinToString(", ")
                }
                val title = listOf(profile.fullName.trim(), suffix)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Kỹ thuật viên HomeCare" }
                _uiState.value = _uiState.value.copy(
                    isShiftOnline = profile.isOnline,
                    technicianDisplayTitle = title
                )
            }
        }
    }

    fun toggleShiftOnline() {
        val previous = _uiState.value.isShiftOnline
        val next = !previous
        _uiState.value = _uiState.value.copy(isShiftOnline = next, errorMessage = null)
        viewModelScope.launch {
            repository.updateMyOnlineStatus(next)
                .onSuccess { updated ->
                    _uiState.value = _uiState.value.copy(
                        isShiftOnline = updated.isOnline,
                        actionSuccessMessage = if (updated.isOnline) {
                            "Đã bật trạng thái Online (sẵn sàng nhận booking tức thời trong ca trực)."
                        } else {
                            "Đã chuyển sang Offline (không nhận booking tức thời; các công việc đã nhận vẫn được giữ nguyên)."
                        }
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isShiftOnline = previous,
                        errorMessage = ErrorCodeMapper.toUserMessage(
                            err,
                            "Không thể cập nhật trạng thái Online/Offline."
                        )
                    )
                }
        }
    }

    fun loadJobs(clearError: Boolean = true) {
        if (jobsRefresh?.isActive == true) return
        jobsRefresh = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    jobsLoadError = if (clearError) null else it.jobsLoadError,
                    errorMessage = if (clearError) null else it.errorMessage
                )
            }
            val result = repository.listJobs()
            ensureActive()
            result.onSuccess { allJobs ->
                val assigned = allJobs.filter { it.status == "ASSIGNED" }
                val inProgress = allJobs.filter {
                    it.status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS", "REVISION_REQUESTED")
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasLoadedJobs = true,
                        jobsLoadError = null,
                        assignedJobs = assigned,
                        inProgressJobs = inProgress,
                        completedJobs = allJobs.filter { job -> job.status in completedStatuses }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        jobsLoadError = ErrorCodeMapper.toUserMessage(
                            err,
                            "Không thể tải danh sách công việc."
                        )
                    )
                }
            }
        }
    }

    private val completedStatuses = setOf(
        "COMPLETED", "COMPLETED_PENDING_ACCEPTANCE", "ACCEPTED", "CUSTOMER_NO_SHOW", "CLOSED_UNRESOLVED"
    )

    fun loadJobDetail(bookingId: String) {
        detailLoadJob?.cancel()
        requestedDetailBookingId = bookingId
        detailLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                val isSwitchingJob = state.activeJob != null && state.activeJob.id != bookingId
                state.copy(
                    isLoadingDetail = true,
                    detailLoadError = null,
                    detailErrorBookingId = null,
                    errorMessage = null,
                    activeJob = if (isSwitchingJob) null else state.activeJob,
                    timeline = if (isSwitchingJob) emptyList() else state.timeline,
                    partsRequests = if (isSwitchingJob) emptyList() else state.partsRequests,
                    partsUsage = if (isSwitchingJob) emptyList() else state.partsUsage
                )
            }
            val result = repository.getJobDetail(bookingId)
            ensureActive()
            if (requestedDetailBookingId != bookingId) return@launch
            result.onSuccess { job ->
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        detailLoadError = null,
                        detailErrorBookingId = null,
                        activeJob = job
                    )
                }
                loadTimeline(bookingId)
                loadPartsForJob(bookingId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        detailLoadError = ErrorCodeMapper.toUserMessage(
                            err,
                            "Lỗi tải chi tiết công việc."
                        ),
                        detailErrorBookingId = bookingId
                    )
                }
            }
        }
    }

    fun loadTimeline(bookingId: String) {
        viewModelScope.launch {
            val result = repository.getJobTimeline(bookingId)
            if (requestedDetailBookingId != null && requestedDetailBookingId != bookingId) return@launch
            result.onSuccess { list ->
                _uiState.update { it.copy(timeline = list) }
            }
        }
    }

    fun loadPartsForJob(bookingId: String) {
        viewModelScope.launch {
            val reqs = repository.listPartsRequests(bookingId).getOrNull()
            val usage = repository.listPartsUsage(bookingId).getOrNull()
            if (requestedDetailBookingId != null && requestedDetailBookingId != bookingId) return@launch
            _uiState.update { state ->
                state.copy(
                    partsRequests = reqs ?: state.partsRequests,
                    partsUsage = usage ?: state.partsUsage
                )
            }
        }
    }

    fun resumeFromWaitingForParts(bookingId: String, note: String? = null) {
        _uiState.update { it.copy(isSubmittingAction = true, errorMessage = null) }
        viewModelScope.launch {
            repository.resumeFromWaitingForParts(bookingId, note).onSuccess { updated ->
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeJob = if (it.activeJob == null || it.activeJob.id == bookingId) updated else it.activeJob,
                        actionSuccessMessage = "Đã mở lại trạng thái Đang sửa chữa"
                    )
                }
                loadJobs()
                loadTimeline(bookingId)
                loadPartsForJob(bookingId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        errorMessage = ErrorCodeMapper.toUserMessage(
                            err,
                            "Không thể tiếp tục sửa chữa."
                        )
                    )
                }
            }
        }
    }

    fun enqueueEvidenceUploads(
        actionKind: String,
        sources: List<Pair<String, MediaContentSource>>
    ) {
        val uploader = mediaUploadRepository
        if (uploader == null) {
            _uiState.update { it.copy(errorMessage = "Dịch vụ tải ảnh chưa sẵn sàng.") }
            return
        }
        if (sources.isEmpty()) return

        val purpose = MediaPurpose.PRIVATE_IMAGE

        val activeUris = _uiState.value.evidenceUploads
            .filter { it.status == EvidenceUploadStatus.UPLOADING || it.status == EvidenceUploadStatus.UPLOADED }
            .mapTo(mutableSetOf()) { it.localUriString }

        val toStart = mutableListOf<Triple<String, EvidenceUploadItem, Pair<MediaPurpose, MediaContentSource>>>()
        sources.forEach { (uriString, source) ->
            if (!activeUris.add(uriString)) return@forEach
            val localId = UUID.randomUUID().toString()
            val item = EvidenceUploadItem(
                localId = localId,
                localUriString = uriString,
                fileName = source.fileName,
                contentType = source.contentType,
                status = EvidenceUploadStatus.UPLOADING,
                progress = 0
            )
            uploadSources[localId] = purpose to source
            toStart += Triple(localId, item, purpose to source)
        }

        if (toStart.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                evidenceUploads = state.evidenceUploads + toStart.map { it.second },
                errorMessage = null
            )
        }

        toStart.forEach { (localId, _, req) ->
            startUploadJob(localId, req.first, req.second)
        }
    }

    fun retryEvidenceUpload(localId: String) {
        val req = uploadSources[localId] ?: return
        uploadJobs.remove(localId)?.cancel()
        _uiState.update { state ->
            state.copy(
                evidenceUploads = state.evidenceUploads.map { item ->
                    if (item.localId == localId) {
                        item.copy(
                            status = EvidenceUploadStatus.UPLOADING,
                            progress = 0,
                            errorMessage = null
                        )
                    } else item
                },
                errorMessage = null
            )
        }
        startUploadJob(localId, req.first, req.second)
    }

    fun removeOrCancelEvidenceUpload(localId: String) {
        uploadJobs.remove(localId)?.cancel()
        uploadSources.remove(localId)
        val removed = _uiState.value.evidenceUploads.firstOrNull { it.localId == localId }
        _uiState.update { state ->
            state.copy(evidenceUploads = state.evidenceUploads.filterNot { it.localId == localId })
        }
        val mediaId = removed?.mediaId
        if (!mediaId.isNullOrBlank()) {
            viewModelScope.launch {
                mediaUploadRepository?.cancelUploadBestEffort(mediaId)
            }
        }
    }

    fun clearUnattachedEvidenceUploads(cancelRemote: Boolean = true) {
        uploadJobs.values.forEach { it.cancel() }
        uploadJobs.clear()
        uploadSources.clear()
        val unattachedMediaIds = if (cancelRemote) {
            _uiState.value.evidenceUploads.mapNotNull { it.mediaId?.takeIf { id -> id.isNotBlank() } }
        } else {
            emptyList()
        }
        _uiState.update { it.copy(evidenceUploads = emptyList()) }
        if (unattachedMediaIds.isNotEmpty()) {
            viewModelScope.launch {
                unattachedMediaIds.forEach { mediaUploadRepository?.cancelUploadBestEffort(it) }
            }
        }
    }

    private fun startUploadJob(
        localId: String,
        purpose: MediaPurpose,
        source: MediaContentSource
    ) {
        val uploader = mediaUploadRepository ?: return
        val job = viewModelScope.launch {
            try {
                val result = uploader.uploadMedia(
                    purpose = purpose,
                    source = source,
                    onProgress = { pct ->
                        _uiState.update { state ->
                            state.copy(
                                evidenceUploads = state.evidenceUploads.map { item ->
                                    if (item.localId == localId && item.status == EvidenceUploadStatus.UPLOADING) {
                                        item.copy(progress = pct)
                                    } else item
                                }
                            )
                        }
                    }
                )
                result.onSuccess { uploaded ->
                    _uiState.update { state ->
                        state.copy(
                            evidenceUploads = state.evidenceUploads.map { item ->
                                if (item.localId == localId) {
                                    item.copy(
                                        status = EvidenceUploadStatus.UPLOADED,
                                        progress = 100,
                                        mediaId = uploaded.mediaId,
                                        errorMessage = null
                                    )
                                } else item
                            }
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { state ->
                        state.copy(
                            evidenceUploads = state.evidenceUploads.map { item ->
                                if (item.localId == localId) {
                                    item.copy(
                                        status = EvidenceUploadStatus.FAILED,
                                        progress = 0,
                                        errorMessage = ErrorCodeMapper.toUserMessage(err, "Tải ảnh minh chứng thất bại.")
                                    )
                                } else item
                            }
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                uploadJobs.remove(localId)
            }
        }
        uploadJobs[localId] = job
    }

    fun uploadEvidence(
        bookingId: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
        onUploaded: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            repository.uploadWorkEvidence(bookingId, fileName, contentType, bytes)
                .onSuccess { ev ->
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    onUploaded(ev.id)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = ErrorCodeMapper.toUserMessage(err, "Tải ảnh minh chứng thất bại.")
                    )
                }
        }
    }

    fun updateProgress(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long = 0L,
        evidenceIds: List<String> = emptyList(),
        partSource: String? = null,
        partOrderLineId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingAction) return
        if (_uiState.value.evidenceUploads.any { it.status == EvidenceUploadStatus.UPLOADING }) {
            _uiState.update {
                it.copy(errorMessage = "Vui lòng chờ tải xong tất cả ảnh minh chứng trước khi gửi.")
            }
            return
        }

        val effectiveEvidenceIds = evidenceIds.ifEmpty {
            _uiState.value.evidenceUploads.mapNotNull {
                if (it.status == EvidenceUploadStatus.UPLOADED) it.mediaId else null
            }
        }

        val active = _uiState.value.activeJob?.takeIf { it.id == bookingId }
            ?: _uiState.value.assignedJobs.firstOrNull { it.id == bookingId }
        if (active != null && !TechnicianWorkflowValidator.canWorkOnAssignment(active)) {
            _uiState.update { it.copy(errorMessage = "Chỉ có thể cập nhật tiến độ sau khi đã xác nhận nhận việc.") }
            return
        }
        val currentStatus = active?.status ?: "ASSIGNED"

        if (kind.equals("COMPLETED", ignoreCase = true)) {
            if (active?.hasPendingExtraCostApproval == true) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Khách hàng chưa phê duyệt chi phí phát sinh — chưa thể hoàn tất."
                    )
                }
                return
            }
            val validation = if (active != null) {
                TechnicianWorkflowValidator.validateCompleteWork(active, note)
            } else {
                TechnicianWorkflowValidator.validateCompleteWork(currentStatus, note)
            }
            if (!validation.isValid) {
                _uiState.update { it.copy(errorMessage = validation.errorMessage) }
                return
            }
        }

        _uiState.update { it.copy(isLoading = true, isSubmittingAction = true, errorMessage = null) }
        viewModelScope.launch {
            val result = when (kind.uppercase()) {
                "COMPLETED" -> repository.submitCompletionForAcceptance(
                    bookingId = bookingId,
                    workSummary = note.orEmpty(),
                    evidenceIds = effectiveEvidenceIds
                )
                "WAITING_FOR_PARTS" -> repository.markWaitingForParts(
                    bookingId = bookingId,
                    reason = note.orEmpty().ifBlank { "Đang chờ linh kiện thay thế" }
                )
                "CUSTOMER_NO_SHOW" -> {
                    val evId = effectiveEvidenceIds.firstOrNull()
                    if (evId.isNullOrBlank()) {
                        Result.failure(Exception("Bắt buộc đính kèm ảnh hiện trường khi báo khách vắng mặt."))
                    } else {
                        repository.reportCustomerNoShow(
                            bookingId = bookingId,
                            evidenceId = evId,
                            callLogNote = note.orEmpty().ifBlank { "Đã chờ tối thiểu 30 phút và gọi điện xác nhận" }
                        )
                    }
                }
                else -> repository.updateWorkProgress(
                    bookingId, kind, note, extraCost, effectiveEvidenceIds, partSource, partOrderLineId
                )
            }
            result.onSuccess { updatedJob ->
                clearUnattachedEvidenceUploads(cancelRemote = false)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSubmittingAction = false,
                        activeJob = if (it.activeJob == null || it.activeJob.id == bookingId) updatedJob else it.activeJob,
                        actionSuccessMessage = when (kind.uppercase()) {
                            "ARRIVED" -> "Đã xác nhận đến nơi"
                            "DIAGNOSED" -> "Đã lưu kết quả khảo sát / chẩn đoán"
                            "IN_PROGRESS", "STARTED" -> "Đã bắt đầu sửa chữa"
                            "WAITING_FOR_PARTS" -> "Đã chuyển trạng thái chờ linh kiện"
                            "CUSTOMER_NO_SHOW" -> "Đã ghi nhận khách vắng mặt"
                            "COMPLETED" -> "Đã gửi nghiệm thu cho khách hàng"
                            else -> "Đã lưu ghi chú kỹ thuật"
                        }
                    )
                }
                loadJobs()
                loadTimeline(bookingId)
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSubmittingAction = false,
                        errorMessage = ErrorCodeMapper.toUserMessage(
                            err,
                            "Cập nhật tiến độ thất bại."
                        )
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, actionSuccessMessage = null)
    }

    fun acceptJobOffer(bookingId: String, generation: Long?) {
        if (_uiState.value.isSubmittingAction) return
        _uiState.value = _uiState.value.copy(isSubmittingAction = true, errorMessage = null)
        viewModelScope.launch {
            repository.acceptJobOffer(bookingId, generation).onSuccess { updated ->
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeJob = it.activeJob?.takeUnless { current -> current.id == bookingId } ?: updated,
                        actionSuccessMessage = "Đã xác nhận nhận việc"
                    )
                }
                loadJobs()
                loadTimeline(bookingId)
            }.onFailure { err ->
                refreshAfterOfferFailure(
                    bookingId,
                    ErrorCodeMapper.toUserMessage(err, "Không thể nhận việc.")
                )
            }
        }
    }

    fun declineJobOffer(
        bookingId: String,
        generation: Long?,
        reason: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingAction) return
        _uiState.value = _uiState.value.copy(isSubmittingAction = true, errorMessage = null)
        viewModelScope.launch {
            repository.declineJobOffer(bookingId, generation, reason).onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeJob = it.activeJob?.takeUnless { current -> current.id == bookingId },
                        actionSuccessMessage = "Đã từ chối ca và chuyển điều phối người khác"
                    )
                }
                loadJobs()
                onSuccess()
            }.onFailure { err ->
                refreshAfterOfferFailure(
                    bookingId,
                    ErrorCodeMapper.toUserMessage(err, "Không thể từ chối việc.")
                )
            }
        }
    }

    private suspend fun refreshAfterOfferFailure(bookingId: String, message: String) {
        val refreshed = repository.getJobDetail(bookingId).getOrNull()
        _uiState.update {
            it.copy(
                isSubmittingAction = false,
                activeJob = if (it.activeJob?.id == bookingId) refreshed else it.activeJob,
                errorMessage = message
            )
        }
        jobsRefresh?.cancel()
        loadJobs(clearError = false)
    }

    fun createPartsRequest(
        bookingId: String,
        partName: String,
        quantity: Int,
        partSource: String,
        unitPrice: Long? = null,
        compatibilityNote: String? = null,
        evidenceRef: String? = null
    ) {
        viewModelScope.launch {
            repository.createPartsRequest(
                bookingId,
                CreatePartsRequestInput(
                    partName = partName.trim(),
                    quantity = quantity.coerceAtLeast(1),
                    partSource = partSource,
                    unitPrice = unitPrice,
                    compatibilityNote = compatibilityNote?.trim()?.takeIf { it.isNotBlank() },
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã ghi nhận yêu cầu linh kiện: ${it.partName}")
                loadPartsForJob(bookingId)
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = ErrorCodeMapper.toUserMessage(err)) }
            }
        }
    }

    fun refuseCustomerPartByName(
        bookingId: String,
        partName: String,
        refusalReason: String,
        evidenceRef: String? = null
    ) {
        viewModelScope.launch {
            val cleanReason = refusalReason.trim().ifBlank {
                _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập lý do từ chối linh kiện khách.")
                return@launch
            }
            val listResult = repository.listPartsRequests(bookingId)
            val existing = listResult.getOrDefault(emptyList()).firstOrNull {
                it.partSource == "CUSTOMER_SUPPLIED" &&
                    it.status != "USED" &&
                    it.status != "CANCELLED" &&
                    (partName.isBlank() || it.partName.equals(partName.trim(), ignoreCase = true))
            }
            val target = existing ?: repository.createPartsRequest(
                bookingId,
                CreatePartsRequestInput(
                    partName = partName.trim().ifBlank { "Linh kiện khách cung cấp" },
                    quantity = 1,
                    partSource = "CUSTOMER_SUPPLIED",
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).getOrElse { err ->
                _uiState.update { it.copy(errorMessage = ErrorCodeMapper.toUserMessage(err)) }
                return@launch
            }
            repository.refuseCustomerPart(bookingId, target.id, target.version, cleanReason, evidenceRef)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã từ chối linh kiện khách & chuyển chờ linh kiện.")
                    loadJobDetail(bookingId)
                    loadJobs()
                    loadPartsForJob(bookingId)
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = ErrorCodeMapper.toUserMessage(err)) }
                }
        }
    }

    fun recordPartsUsage(
        bookingId: String,
        partName: String,
        quantity: Int,
        partSource: String,
        unitPrice: Long? = null,
        partsWarrantyStatus: String = "UNVERIFIED",
        warrantyIssuer: String? = null,
        warrantyDurationDays: Int = 0,
        evidenceRef: String? = null,
        partsRequestId: String? = null,
        orderLineId: String? = null
    ) {
        viewModelScope.launch {
            repository.recordPartsUsage(
                bookingId,
                RecordPartsUsageRequest(
                    partsRequestId = partsRequestId?.trim()?.takeIf { it.isNotBlank() },
                    orderLineId = orderLineId?.trim()?.takeIf { it.isNotBlank() },
                    partName = partName.trim(),
                    quantity = quantity.coerceAtLeast(1),
                    partSource = partSource,
                    unitPrice = unitPrice,
                    partsWarrantyStatus = partsWarrantyStatus,
                    warrantyIssuer = warrantyIssuer?.takeIf { it.isNotBlank() },
                    warrantyDurationDays = warrantyDurationDays.coerceAtLeast(0),
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã ghi nhận sử dụng linh kiện: ${it.partName}")
                loadPartsForJob(bookingId)
                loadJobDetail(bookingId)
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = ErrorCodeMapper.toUserMessage(err)) }
            }
        }
    }
}
