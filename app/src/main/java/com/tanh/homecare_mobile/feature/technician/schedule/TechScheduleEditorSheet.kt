package com.tanh.homecare_mobile.feature.technician.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.feature.technician.ScheduleWindowDto
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechScheduleEditorSheet(
    sheetState: SheetState,
    initialWindow: ScheduleWindowDto?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (window: ScheduleWindowDto) -> Unit
) {
    val initialStart = initialWindow?.startsAt ?: "08:00"
    val initialEnd = initialWindow?.endsAt ?: "12:00"
    val initialNote = initialWindow?.note ?: ""

    var startsAt by remember(initialWindow) { mutableStateOf(initialStart) }
    var endsAt by remember(initialWindow) { mutableStateOf(initialEnd) }
    var note by remember(initialWindow) { mutableStateOf(initialNote) }

    val hasUnsavedChanges = startsAt != initialStart || endsAt != initialEnd || note != initialNote

    val presets = listOf(
        Triple("Ca sáng", "08:00", "12:00"),
        Triple("Ca chiều", "13:30", "17:30"),
        Triple("Ca tối", "18:00", "21:00")
    )

    HcFormBottomSheet(
        title = if (initialWindow != null) "Chỉnh sửa ca trực" else "Đăng ký ca trực mới",
        subtitle = "Hệ thống AI Auto-Dispatch sẽ chỉ phân bổ đơn hàng trong các khung giờ bạn đã đăng ký.",
        isSubmitting = isLoading,
        hasUnsavedChanges = hasUnsavedChanges,
        confirmLabel = "Lưu ca trực",
        submittingLabel = "Đang lưu...",
        confirmContainerColor = HcBrandSecondary,
        onDismiss = onDismiss,
        onConfirm = {
            val updated = (initialWindow ?: ScheduleWindowDto(startsAt = startsAt, endsAt = endsAt)).copy(
                startsAt = startsAt,
                endsAt = endsAt,
                note = note,
                status = initialWindow?.status ?: "AVAILABLE"
            )
            onSave(updated)
        }
    ) {
        Text(
            text = "Khung giờ phổ biến:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (name, start, end) ->
                val isSelected = startsAt == start && endsAt == end
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        startsAt = start
                        endsAt = end
                        note = "$name (Sẵn sàng tiếp nhận)"
                    },
                    label = { Text(name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HcBrandSecondary.copy(alpha = 0.15f),
                        selectedLabelColor = HcBrandSecondary
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            HcTextField(
                value = startsAt,
                onValueChange = { startsAt = it },
                label = "Giờ bắt đầu",
                placeholder = "08:00",
                modifier = Modifier.weight(1f)
            )

            HcTextField(
                value = endsAt,
                onValueChange = { endsAt = it },
                label = "Giờ kết thúc",
                placeholder = "12:00",
                modifier = Modifier.weight(1f)
            )
        }

        HcTextField(
            value = note,
            onValueChange = { note = it },
            label = "Ghi chú ca trực",
            placeholder = "Ví dụ: Khu vực ưu tiên Phường Bến Nghé...",
            modifier = Modifier.fillMaxWidth()
        )
    }
}
