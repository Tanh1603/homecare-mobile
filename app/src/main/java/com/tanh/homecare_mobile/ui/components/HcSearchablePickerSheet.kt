package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import java.text.Normalizer

private val DIACRITICS_REGEX = Regex("\\p{Mn}+")

internal fun normalizeSearchText(input: String): String {
    val decomposed = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "")
        .replace('đ', 'd')
}

/**
 * Ô chọn dạng combobox mở [HcSearchablePickerSheet] (LazyColumn + thanh tìm kiếm không dấu),
 * tránh hiện tượng lag/đơ khi danh sách có 100–300+ mục như Tỉnh/TP hoặc Phường/Xã.
 */
@Composable
fun <T> HcSearchableDropdownField(
    label: String,
    selectedText: String,
    placeholder: String = "Chọn $label",
    sheetTitle: String = "Chọn $label",
    searchPlaceholder: String = "Tìm kiếm...",
    items: List<T>,
    itemKey: (T) -> Any,
    itemLabel: (T) -> String,
    itemSubtitle: ((T) -> String?)? = null,
    selectedKey: Any? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { HcSingleLineText(label) },
            placeholder = { HcSingleLineText(placeholder) },
            trailingIcon = {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Mở danh sách"
                    )
                }
            },
            supportingText = if (!errorMessage.isNullOrBlank()) {
                { Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            } else {
                null
            },
            shape = RoundedCornerShape(HcRadius.md),
            modifier = Modifier.fillMaxWidth()
        )
        // Overlay clickable layer so taps work reliably on readOnly OutlinedTextField
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { showSheet = true }
            )
        }
    }

    if (showSheet) {
        HcSearchablePickerSheet(
            title = sheetTitle,
            searchPlaceholder = searchPlaceholder,
            items = items,
            itemKey = itemKey,
            itemLabel = itemLabel,
            itemSubtitle = itemSubtitle,
            selectedKey = selectedKey,
            isLoading = isLoading,
            errorMessage = errorMessage,
            onRetry = onRetry,
            onDismiss = { showSheet = false },
            onSelect = { item ->
                onSelect(item)
                showSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> HcSearchablePickerSheet(
    title: String,
    searchPlaceholder: String = "Tìm kiếm...",
    items: List<T>,
    itemKey: (T) -> Any,
    itemLabel: (T) -> String,
    itemSubtitle: ((T) -> String?)? = null,
    selectedKey: Any? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredItems = remember(items, query) {
        if (query.isBlank()) {
            items
        } else {
            val normalizedQuery = normalizeSearchText(query)
            items.filter { item ->
                normalizeSearchText(itemLabel(item)).contains(normalizedQuery) ||
                    (itemSubtitle?.invoke(item)?.let { normalizeSearchText(it).contains(normalizedQuery) } == true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = HcRadius.xl, topEnd = HcRadius.xl),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.lg)
                    .padding(bottom = HcSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Đóng")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { HcSingleLineText(searchPlaceholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa từ khóa", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.lg, vertical = HcSpacing.xs)
            )

            Spacer(Modifier.height(HcSpacing.sm))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        repeat(5) {
                            HcShimmerBox(height = 44.dp, cornerRadius = HcRadius.sm)
                        }
                    }
                }
                !errorMessage.isNullOrBlank() && items.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                        if (onRetry != null) {
                            OutlinedButton(onClick = onRetry) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
                filteredItems.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (query.isBlank()) "Chưa có dữ liệu" else "Không tìm thấy \"$query\"",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(vertical = HcSpacing.xs)
                    ) {
                        items(filteredItems, key = itemKey) { item ->
                            val isSelected = selectedKey != null && itemKey(item) == selectedKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = HcSpacing.lg, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = itemLabel(item),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 15.sp
                                    )
                                    val sub = itemSubtitle?.invoke(item)
                                    if (!sub.isNullOrBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = sub,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Đã chọn",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = HcSpacing.lg)
                            )
                        }
                    }
                }
            }
        }
    }
}
