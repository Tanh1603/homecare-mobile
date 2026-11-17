package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewRepository
import com.tanh.homecare_mobile.ui.theme.HcStarGold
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
        reviewRepo.getServiceReviewByBooking(bookingId).onSuccess { found ->
            if (found != null && found.status != "DELETED") {
                existingReview = found
                rating = found.rating.coerceIn(1, 5)
                comment = found.comment
            }
        }
        isLoadingExisting = false
    }

    if (showDeleteConfirm && existingReview != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Xóa đánh giá?") },
            text = { Text("Bạn có chắc muốn xóa đánh giá này? Bạn vẫn có thể đánh giá lại sau.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targetId = existingReview?.id ?: return@TextButton
                        showDeleteConfirm = false
                        scope.launch {
                            isSubmitting = true
                            reviewRepo.deleteServiceReview(targetId)
                                .onSuccess {
                                    isSubmitting = false
                                    existingReview = null
                                    comment = ""
                                    rating = 5
                                    selectedTags = emptySet()
                                    snackbarHostState.showSnackbar("Đã xóa đánh giá")
                                    onReviewSubmitted()
                                }
                                .onFailure { err ->
                                    isSubmitting = false
                                    snackbarHostState.showSnackbar(err.message ?: "Không thể xóa đánh giá")
                                }
                        }
                    }
                ) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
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
                    Text(if (existingReview != null) "Chỉnh sửa đánh giá" else "Đánh giá dịch vụ")
                },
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Trải nghiệm dịch vụ của bạn như thế nào?",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            // 5 Sao đánh giá (48dp touch target)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 1..5) {
                    IconButton(
                        onClick = { rating = i },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = "Sao $i",
                            tint = if (i <= rating) HcStarGold else MaterialTheme.colorScheme.outlineVariant,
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

            Spacer(Modifier.height(8.dp))

            // Tags nhanh
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.take(3).forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag, fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Nhận xét chi tiết") },
                placeholder = { Text("Chia sẻ đánh giá chân thực để giúp thợ nâng cao chất lượng phục vụ...") },
                minLines = 4,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(16.dp))

            Button(
                enabled = !isSubmitting && !isLoadingExisting,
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
                            reviewRepo.updateServiceReview(current.id, rating, fullComment)
                        } else {
                            reviewRepo.createServiceReview(bookingId, rating, fullComment)
                        }
                        isSubmitting = false
                        result
                            .onSuccess {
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
                if (isSubmitting || isLoadingExisting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        if (existingReview != null) "Cập nhật đánh giá" else "Gửi đánh giá",
                        fontWeight = FontWeight.Bold
                    )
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
                    Text("Xóa đánh giá", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
