package com.tanh.homecare_mobile.feature.technician.profile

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStarGold
import com.tanh.homecare_mobile.ui.theme.HcStatusDanger
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechProfileScreen(
    onLogout: () -> Unit
) {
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
                    text = "Nguyễn Văn Hùng",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Kỹ thuật viên Trưởng • Mã NV: #TECH-8821",
                    style = MaterialTheme.typography.bodySmall,
                    color = HcLightTextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Đơn vị: Trung tâm Điện lạnh & Gia dụng Sài Gòn",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HcBrandSecondary
                )

                Spacer(modifier = Modifier.height(HcSpacing.md))

                // Shift Status Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HcStatusSuccessContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(HcStatusSuccess)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ĐANG TRONG CA TRỰC • SẴN SÀNG NHẬN VIỆC",
                            color = HcStatusSuccess,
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
                        Icon(Icons.Default.Star, contentDescription = null, tint = HcStarGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("4.9", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                    Text("Đánh giá sao", fontSize = 11.sp, color = HcLightTextSecondary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("142", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = HcBrandSecondary)
                    Text("Ca hoàn thành", fontSize = 11.sp, color = HcLightTextSecondary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("5 năm", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Kinh nghiệm", fontSize = 11.sp, color = HcLightTextSecondary)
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
                    text = "Chuyên môn & Chứng chỉ kỹ thuật",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HcLightTextSecondary
                )
                Spacer(modifier = Modifier.height(HcSpacing.sm))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Máy lạnh Inverter", "Tủ lạnh Side-by-Side", "Máy giặt cửa trước", "Máy lọc nước RO", "Điện gia dụng").forEach { spec ->
                        SuggestionChip(
                            onClick = {},
                            label = { Text(spec, style = MaterialTheme.typography.bodySmall) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = HcBrandSecondary.copy(alpha = 0.08f),
                                labelColor = HcBrandSecondary
                            )
                        )
                    }
                }
            }
        }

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
                    onClick = {},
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
