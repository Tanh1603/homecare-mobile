package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewRepository
import com.tanh.homecare_mobile.feature.customer.review.ServiceReviewEligibilityDto
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSubmitScreen(
    bookingId: String,
    onBackClick: () -> Unit,
    onReviewSubmitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val reviewRepo = remember { ReviewRepository() }

    var eligibility by remember { mutableStateOf<ServiceReviewEligibilityDto?>(null) }
    var existingReview by remember { mutableStateOf<ReviewDto?>(null) }
    var isLoadingExisting by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val tags = listOf("Đúng giờ", "Thợ chuyên nghiệp", "Nhiệt tình", "Giá rõ ràng", "Vệ sinh sạch sẽ")
    var selectedTags by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(bookingId) {
        isLoadingExisting = true
        reviewRepo.getServiceReviewEligibility(bookingId)
            .onSuccess { dto ->
                eligibility = dto
                val found = dto.existingReview
                if (found != null && found.status == "PUBLISHED") {
                    existingReview = found
                    rating = found.rating.coerceIn(1, 5)
                    comment = found.comment
                }
            }
            .onFailure {
                // Fallback to legacy by-booking lookup if gateway returns transient error
                reviewRepo.getServiceReviewByBooking(bookingId).onSuccess { found ->
                    if (found != null && found.status == "PUBLISHED") {
                        existingReview = found
                        rating = found.rating.coerceIn(1, 5)
                        comment = found.comment
                    }
                }
            }
        isLoadingExisting = false
    }

    val editWindowExpired = existingReview?.editableUntil?.let { raw ->
        parseIsoUtcMillis(raw)?.let { System.currentTimeMillis() > it } ?: false
    } ?: false
    val editLimitReached = (existingReview?.editCount ?: 0) >= 1
    val canEditExisting = existingReview != null && !editLimitReached && !editWindowExpired
    val blockedReason = when {
        existingReview != null -> null
        eligibility != null && !eligibility!!.eligible -> eligibility!!.reasonCode
        else -> null
    }

    if (showDeleteConfirm && existingReview != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Xóa đánh giá vĩnh viễn?") },
            text = {
                Text("Đánh giá đã xóa sẽ bị gỡ vĩnh viễn và bạn sẽ không thể gửi đánh giá mới cho lịch hẹn này (chính sách D-31).")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targetId = existingReview?.id ?: return@TextButton
                        showDeleteConfirm = false
                        scope.launch {
                            isSubmitting = true
                            reviewRepo.deleteServiceReview(targetId, existingReview?.version)
                                .onSuccess {
                                    isSubmitting = false
                                    existingReview = null
                                    eligibility = ServiceReviewEligibilityDto(
                                        eligible = false,
                                        reasonCode = "PERMANENTLY_DELETED"
                                    )
                                    comment = ""
                                    rating = 5
                                    selectedTags = emptySet()
                                    snackbarHostState.showSnackbar("Đã xóa vĩnh viễn đánh giá")
                                    onReviewSubmitted()
                                }
                                .onFailure { err ->
                                    isSubmitting = false
                                    snackbarHostState.showSnackbar(err.message ?: "Không thể xóa đánh giá")
                                }
                        }
                    }
                ) {
                    Text("Xóa vĩnh viễn", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (existingReview != null) "Đánh giá của bạn" else "Đánh giá dịch vụ")
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (isLoadingExisting) {
            Column(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else if (blockedReason != null) {
            val blockedMessage = when (blockedReason) {
                "PERMANENTLY_DELETED" -> "Bạn đã xóa đánh giá cho lịch hẹn này. Theo quy định D-31, không thể gửi lại đánh giá mới."
                "HIDDEN_BY_ADMIN" -> "Đánh giá cho lịch hẹn này đã bị ẩn do vi phạm quy định cộng đồng."
                "WARRANTY_REWORK_INELIGIBLE" -> "Lịch hẹn bảo hành 0đ không áp dụng gửi đánh giá mới."
                "WINDOW_EXPIRED" -> "Đã quá hạn 30 ngày kể từ khi nghiệm thu nên không thể gửi đánh giá."
                else -> "Chỉ các lịch hẹn đã nghiệm thu (ACCEPTED) trong vòng 30 ngày mới được đánh giá."
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Không thể gửi đánh giá",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = blockedMessage,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Quay lại")
                }
            }
        } else {
            val inputsEnabled = (existingReview == null || canEditExisting) && !isSubmitting
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (existingReview != null) {
                    val statusHint = when {
                        editLimitReached -> "Đã sử dụng hết 1 lượt chỉnh sửa cho phép (D-31)."
                        editWindowExpired -> "Đã quá hạn 7 ngày chỉnh sửa kể từ lúc gửi."
                        else -> "Bạn còn 1 lần chỉnh sửa trong vòng 7 ngày kể từ khi gửi."
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusHint,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Text(
                    text = "Trải nghiệm dịch vụ của bạn như thế nào?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.selectableGroup()
                ) {
                    for (i in 1..5) {
                        IconButton(
                            enabled = inputsEnabled,
                            onClick = { rating = i },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    selected = i == rating
                                    if (i == rating) stateDescription = "Đã chọn $i trên 5"
                                }
                        ) {
                            Icon(
                                imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = "Chọn $i trên 5 sao",
                                tint = if (i <= rating) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Text(
                    text = when (rating) {
                        5 -> "Tuyệt vời! Rất hài lòng"
                        4 -> "Tốt, hài lòng"
                        3 -> "Bình thường"
                        2 -> "Chưa hài lòng"
                        else -> "Rất tệ"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.take(3).forEach { tag ->
                        val isSelected = selectedTags.contains(tag)
                        FilterChip(
                            enabled = inputsEnabled,
                            selected = isSelected,
                            onClick = {
                                selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    enabled = inputsEnabled,
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Nhận xét chi tiết") },
                    placeholder = { Text("Chia sẻ đánh giá chân thực để giúp thợ nâng cao chất lượng phục vụ...") },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(Modifier.height(8.dp))

                if (existingReview == null || canEditExisting) {
                    Button(
                        enabled = inputsEnabled,
                        onClick = {
                            val fullComment = if (selectedTags.isNotEmpty()) {
                                "${selectedTags.joinToString(", ")}. $comment".trim()
                            } else {
                                comment.trim()
                            }

                            if (fullComment.isBlank()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Vui lòng để lại nhận xét")
                                }
                                return@Button
                            }

                            scope.launch {
                                isSubmitting = true
                                val current = existingReview
                                val result = if (current != null) {
                                    reviewRepo.updateServiceReview(
                                        current.id, rating, fullComment, current.version
                                    )
                                } else {
                                    reviewRepo.createServiceReview(bookingId, rating, fullComment)
                                }
                                isSubmitting = false
                                result
                                    .onSuccess { saved ->
                                        existingReview = saved
                                        snackbarHostState.showSnackbar(
                                            if (current != null) "Đã cập nhật đánh giá!" else "Cảm ơn bạn đã gửi đánh giá!"
                                        )
                                        onReviewSubmitted()
                                    }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(err.message ?: "Không thể gửi đánh giá")
                                    }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                if (existingReview != null) "Cập nhật đánh giá (1 lần)" else "Gửi đánh giá",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (existingReview != null) {
                    OutlinedButton(
                        enabled = !isSubmitting,
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Xóa đánh giá vĩnh viễn", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun parseIsoUtcMillis(raw: String): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}
