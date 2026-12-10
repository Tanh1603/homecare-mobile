package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HouseholdDatePickerField(
    label: String,
    isoDate: String,
    placeholder: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowClear: Boolean = false,
    supportingText: String? = null,
    errorText: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val displayText = formatIsoDateVi(isoDate) ?: isoDate.takeIf { it.isNotBlank() } ?: placeholder
    val hasDate = isoDate.isNotBlank()

    if (showPicker) {
        val initialMillis = remember(isoDate) { parseStrictIsoDateUtcMillis(isoDate) }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(utcMillisToIsoDate(millis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Chọn")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (errorText != null) scheme.error else scheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(HcRadius.md),
            color = scheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (errorText != null) scheme.error else scheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HcRadius.md))
                .clickable(enabled = enabled) { showPicker = true }
                .semantics(mergeDescendants = false) {
                    contentDescription = "$label: $displayText"
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HcTouchTarget.buttonHeight)
                    .padding(start = HcSpacing.md, end = if (allowClear && hasDate) HcSpacing.xs else HcSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = if (enabled) scheme.secondary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(HcSpacing.sm))
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasDate) scheme.onSurface else scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (allowClear && hasDate && enabled) {
                    IconButton(
                        onClick = { onDateSelected("") },
                        modifier = Modifier.size(HcTouchTarget.iconButton)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Xóa ngày",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.error
            )
        } else if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}
