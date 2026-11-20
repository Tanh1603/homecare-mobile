package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun QuotationReviewScreen(
    quotation: QuotationDto,
    onAccept: (requestId: String, quoteId: String, version: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Báo giá sửa chữa (Phiên bản v${quotation.version})",
                style = MaterialTheme.typography.titleMedium
            )
            quotation.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "${item.description} x${item.quantity}")
                    Text(text = String.format(Locale.GERMANY, "%,d ₫", item.lineTotal))
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Tổng hạng mục")
                Text(text = String.format(Locale.GERMANY, "%,d ₫", quotation.itemsTotal))
            }
            if (quotation.inspectionFeeCredit > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Khấu trừ phí khảo sát đã thu")
                    Text(text = "-" + String.format(Locale.GERMANY, "%,d ₫", quotation.inspectionFeeCredit))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Còn phải thanh toán",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = String.format(Locale.GERMANY, "%,d ₫", quotation.totalDueAfterCredit),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (quotation.status == "SENT") {
                Button(
                    onClick = { onAccept(quotation.serviceRequestId, quotation.id, quotation.version) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Chấp nhận báo giá & Tạo lịch sửa chữa")
                }
            }
        }
    }
}
