package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

/**
 * Chuẩn BottomSheet cho toàn bộ form Create/Edit trong HomeCare Mobile:
 * - Khóa đóng khi đang submit ([isSubmitting] = true) + hiện Spinner Loading trong nút xác nhận.
 * - Tự động chặn vuốt xuống / bấm ra ngoài / bấm nút Đóng và hiện hộp thoại xác nhận khi có dữ liệu nhập dở ([hasUnsavedChanges] = true).
 * - Đóng ngay lập tức nếu form chưa có thay đổi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HcFormBottomSheet(
    title: String,
    subtitle: String? = null,
    isSubmitting: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    confirmLabel: String = "Lưu",
    submittingLabel: String = "Đang lưu...",
    cancelLabel: String = "Hủy",
    confirmEnabled: Boolean = true,
    confirmContainerColor: Color = Color.Unspecified,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedConfirmContainer = if (confirmContainerColor != Color.Unspecified) {
        confirmContainerColor
    } else {
        MaterialTheme.colorScheme.primary
    }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val attemptDismiss: () -> Unit = {
        when {
            isSubmitting -> Unit
            hasUnsavedChanges -> showDiscardDialog = true
            else -> onDismiss()
        }
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden) {
                when {
                    isSubmitting -> false
                    hasUnsavedChanges -> {
                        showDiscardDialog = true
                        false
                    }
                    else -> true
                }
            } else {
                true
            }
        }
    )

    ModalBottomSheet(
        onDismissRequest = attemptDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = HcRadius.xl, topEnd = HcRadius.xl),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.lg)
                    .padding(bottom = HcSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    enabled = !isSubmitting,
                    onClick = attemptDismiss,
                    modifier = Modifier.size(HcTouchTarget.iconButton)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = HcSpacing.lg, vertical = HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.md),
                content = content
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Sticky Action Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.lg, vertical = HcSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                OutlinedButton(
                    enabled = !isSubmitting,
                    onClick = attemptDismiss,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .weight(1f)
                        .height(HcTouchTarget.buttonHeight)
                ) {
                    Text(cancelLabel)
                }
                Button(
                    enabled = confirmEnabled && !isSubmitting,
                    onClick = onConfirm,
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = resolvedConfirmContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(HcTouchTarget.buttonHeight)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(submittingLabel, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        HcDiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onDismiss()
            }
        )
    }
}

@Composable
fun HcDiscardChangesDialog(
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
    title: String = "Hủy thay đổi chưa lưu?",
    message: String = "Thông tin bạn vừa nhập sẽ không được lưu lại nếu bạn thoát bây giờ."
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, fontSize = 14.sp) },
        confirmButton = {
            Button(
                onClick = onDiscard,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Hủy thay đổi")
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepEditing) {
                Text("Tiếp tục nhập")
            }
        }
    )
}
