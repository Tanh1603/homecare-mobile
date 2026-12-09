package com.tanh.homecare_mobile.feature.technician.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStarGold
import com.tanh.homecare_mobile.ui.theme.HcStatusDanger
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessContainer
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcStatusWarningContainer
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechProfileScreen(
    onLogout: () -> Unit,
    isShiftOnline: Boolean = false,
    repository: TechnicianRepository? = null
) {
    val context = LocalContext.current
    var profile by remember { mutableStateOf<TechnicianProfileDto?>(null) }

    LaunchedEffect(repository) {
        repository?.listServiceCategories()
        repository?.getTechnicianProfile("me")?.onSuccess { profile = it }
    }

    val displayName = profile?.fullName ?: "Kỹ thuật viên HomeCare"
    val shortCode = (profile?.id ?: "TECH").take(8).uppercase()
    val providerName = profile?.providerName ?: "Đối tác kỹ thuật HomeCare"
    val hasRating = profile?.ratingAvg != null
    val ratingText = profile?.ratingAvg?.let { String.format(Locale.US, "%.1f", it) } ?: "Chưa có dữ liệu"
    val allocationsText = "${profile?.activeAllocations ?: 0}"
    val expText = "${profile?.experienceYears ?: 0} năm"
    val specialties = profile?.specialties.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(HcSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        // Profile Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(HcBrandSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(HcSpacing.sm))

                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Kỹ thuật viên • Mã NV: #$shortCode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Đơn vị: $providerName",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HcBrandSecondary
                )

                Spacer(modifier = Modifier.height(HcSpacing.md))

                // Real Shift Status Pill (read-only; controlled from TopBar pill)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isShiftOnline) HcStatusSuccessContainer else HcStatusWarningContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isShiftOnline) HcStatusSuccess else HcStatusWarning)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isShiftOnline) {
                                "ĐANG TRONG CA TRỰC • SẴN SÀNG NHẬN VIỆC"
                            } else {
                                "ĐANG TẠM NGHỈ • KHÔNG NHẬN ĐƠN MỚI"
                            },
                            color = if (isShiftOnline) HcStatusSuccess else HcStatusWarning,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Ratings & Stats Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.md),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = if (hasRating) HcStarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ratingText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (hasRating) 18.sp else 13.sp,
                            color = if (hasRating) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Đánh giá sao", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(allocationsText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = HcBrandSecondary)
                    Text("Ca đang nhận", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(expText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Kinh nghiệm", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Specialties Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(HcSpacing.md)) {
                Text(
                    text = "Chuyên môn kỹ thuật",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(HcSpacing.sm))

                if (specialties.isEmpty()) {
                    Text(
                        text = "Chưa cập nhật chuyên môn kỹ thuật",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        specialties.forEach { spec ->
                            SuggestionChip(
                                onClick = {},
                                label = {
                                    Text(
                                        com.tanh.homecare_mobile.core.format.formatSpecialtyLabel(spec),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = HcBrandSecondary.copy(alpha = 0.08f),
                                    labelColor = HcBrandSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Technician Credentials Card (MVP-03.03)
        TechCredentialsSection(
            repository = repository,
            modifier = Modifier.fillMaxWidth()
        )

        // Actions & Logout
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                HcOutlinedButton(
                    text = "Hỗ trợ kỹ thuật: 1900 8821",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:19008821")))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HcOutlinedButton(
                    text = "Đăng xuất ca làm việc",
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
}
