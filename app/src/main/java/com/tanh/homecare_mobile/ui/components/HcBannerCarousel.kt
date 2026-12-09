package com.tanh.homecare_mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimaryDark
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcDarkSurfaceVariant

data class HcBannerItem(
    val id: String,
    val badge: String,
    val headline: String,
    val subtext: String,
    val ctaText: String,
    val targetRoute: String,
    val startColor: Color,
    val endColor: Color
)

object DefaultCustomerBanners {
    val items = listOf(
        HcBannerItem(
            id = "BNR-CUS-01",
            badge = "CHĂM SÓC THIẾT BỊ TẠI NHÀ",
            headline = "Đặt Lịch Sửa Chữa & Bảo Dưỡng Minh Bạch Giá",
            subtext = "Báo giá rõ ràng trước khi sửa — KTV xác thực tận nhà",
            ctaText = "Đặt dịch vụ ngay",
            targetRoute = "customer_services",
            startColor = HcBrandPrimary,
            endColor = HcDarkSurfaceVariant
        ),
        HcBannerItem(
            id = "BNR-CUS-02",
            badge = "SỔ TAY THIẾT BỊ GIA ĐÌNH",
            headline = "Lưu Nhật Ký Sửa Chữa & Nhắc Lịch Định Kỳ",
            subtext = "Theo dõi máy lạnh, máy giặt, máy lọc nước dễ dàng",
            ctaText = "Quản lý thiết bị",
            targetRoute = "customer_devices",
            startColor = HcBrandSecondary,
            endColor = HcDarkSurfaceVariant
        ),
        HcBannerItem(
            id = "BNR-CUS-03",
            badge = "PHỤ TÙNG & VẬT TƯ CHÍNH HÃNG",
            headline = "Lõi Lọc Nước & Vật Tư Máy Lạnh Tương Thích",
            subtext = "Giao nhanh tận nhà — Minh bạch nguồn gốc sản phẩm",
            ctaText = "Khám phá ngay",
            targetRoute = "customer_marketplace",
            startColor = HcBrandPrimaryDark,
            endColor = HcBrandSecondary
        )
    )
}

@Composable
fun HcBannerCarousel(
    modifier: Modifier = Modifier,
    banners: List<HcBannerItem> = DefaultCustomerBanners.items,
    onBannerClick: (HcBannerItem) -> Unit = {}
) {
    if (banners.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { banners.size })

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7.5f)
        ) { page ->
            val banner = banners[page]
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
                    .clickable { onBannerClick(banner) },
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(banner.startColor, banner.endColor)
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .align(Alignment.CenterStart)
                    ) {
                        // Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = banner.badge,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Headline
                        Text(
                            text = banner.headline,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Subtext
                        Text(
                            text = banner.subtext,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // CTA Button
                        Button(
                            onClick = { onBannerClick(banner) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = banner.startColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(30.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 0.dp
                            )
                        ) {
                            Text(
                                text = banner.ctaText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Pager indicator
        if (banners.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { iteration ->
                    val isSelected = pagerState.currentPage == iteration
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }
        }
    }
}
