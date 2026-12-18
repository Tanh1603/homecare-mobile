package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun Modifier.VnpayPaymentResultScreen(
    orderId: String,
    isSuccess: Boolean,
    onFetchPaymentStatus: (suspend (String) -> String?)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToAppliances: () -> Unit,
    onNavigateToOrders: () -> Unit = {},
    verifyKey: Int = 0,
    onRetryPayment: () -> Unit
) {
    val canVerifyWithServer = onFetchPaymentStatus != null && orderId.isNotBlank() && orderId != "ord-current"
    var manualVerifyTick by remember(orderId, verifyKey) { mutableStateOf(0) }
    var isVerifying by remember(orderId, verifyKey, manualVerifyTick) {
        mutableStateOf(canVerifyWithServer)
    }
    var serverPaymentStatus by remember(orderId, verifyKey, manualVerifyTick) { mutableStateOf<String?>(null) }

    LaunchedEffect(orderId, onFetchPaymentStatus, verifyKey, manualVerifyTick) {
        if (canVerifyWithServer) {
            isVerifying = true
            serverPaymentStatus = null
            val maxAttempts = if (isSuccess) 3 else 1
            repeat(maxAttempts) { attempt ->
                val status = runCatching { onFetchPaymentStatus.invoke(orderId) }.getOrNull()
                if (status != null) {
                    serverPaymentStatus = status
                    if (isTerminalVerificationStatus(status)) {
                        isVerifying = false
                        return@LaunchedEffect
                    }
                }
                if (attempt < maxAttempts - 1) delay(1500L.milliseconds)
            }
            isVerifying = false
        }
    }

    val resultState = resolveVnpayPaymentResultState(
        serverPaymentStatus = serverPaymentStatus,
        canVerifyWithServer = canVerifyWithServer,
        clientReportedSuccess = isSuccess
    )

    Scaffold(modifier = this) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(HcSpacing.xl),
            contentAlignment = Alignment.Center
        ) {
            if (isVerifying) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(HcSpacing.base))
                    Text(
                        text = stringResource(R.string.vnpay_verifying_transaction),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (resultState) {
                        VnpayPaymentResultState.PAID -> {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.hcSemanticColors.successContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(R.string.vnpay_status_success_desc),
                                tint = MaterialTheme.hcSemanticColors.success,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.xl))

                        Text(
                            text = stringResource(R.string.vnpay_payment_success_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.hcSemanticColors.success
                        )

                        Spacer(Modifier.height(HcSpacing.sm))

                        Text(
                            text = stringResource(R.string.vnpay_order_code_label, orderId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(HcSpacing.xl))

                        // Card thông báo kích hoạt bảo hành tự động
                        Card(
                            shape = RoundedCornerShape(HcRadius.md),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.successContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.hcSemanticColors.success,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.vnpay_warranty_auto_title),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.hcSemanticColors.success
                                    )
                                    Spacer(Modifier.height(HcSpacing.xs))
                                    Text(
                                        text = stringResource(R.string.vnpay_warranty_auto_desc),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.hcSemanticColors.success,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(HcSpacing.xxl))

                        Button(
                            onClick = onNavigateToOrders,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.buttonHeight)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(HcSpacing.sm))
                            Text(
                                text = stringResource(R.string.vnpay_action_view_orders),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.md))

                        OutlinedButton(
                            onClick = onNavigateToAppliances,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.buttonHeight)
                        ) {
                            Icon(Icons.Default.Devices, contentDescription = null)
                            Spacer(Modifier.width(HcSpacing.sm))
                            Text(
                                text = stringResource(R.string.vnpay_action_view_appliances),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.md))

                        TextButton(
                            onClick = onNavigateToHome,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null)
                            Spacer(Modifier.width(HcSpacing.sm))
                            Text(
                                text = stringResource(R.string.vnpay_action_go_home),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        }
                        VnpayPaymentResultState.FAILED -> {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.vnpay_status_failed_desc),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.xl))

                        Text(
                            text = stringResource(R.string.vnpay_payment_failed_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(HcSpacing.sm))

                        Text(
                            text = stringResource(R.string.vnpay_payment_failed_desc, orderId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(HcSpacing.xxl))

                        Button(
                            onClick = onRetryPayment,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.buttonHeight)
                        ) {
                            Text(
                                text = stringResource(R.string.vnpay_action_retry_payment),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.md))

                        OutlinedButton(
                            onClick = onNavigateToOrders,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.buttonHeight)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(HcSpacing.sm))
                            Text(
                                text = stringResource(R.string.vnpay_action_view_orders),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }

                        Spacer(Modifier.height(HcSpacing.md))

                        TextButton(
                            onClick = onNavigateToHome,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.minSize)
                        ) {
                            Text(
                                text = stringResource(R.string.vnpay_action_go_home),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        }
                        VnpayPaymentResultState.EXPIRED -> {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = stringResource(R.string.vnpay_status_expired_desc),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            Spacer(Modifier.height(HcSpacing.xl))

                            Text(
                                text = stringResource(R.string.vnpay_payment_expired_title),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(HcSpacing.sm))

                            Text(
                                text = stringResource(R.string.vnpay_payment_expired_desc, orderId),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(HcSpacing.xxl))

                            Button(
                                onClick = onNavigateToOrders,
                                shape = RoundedCornerShape(HcRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = HcTouchTarget.buttonHeight)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                                Spacer(Modifier.width(HcSpacing.sm))
                                Text(
                                    text = stringResource(R.string.vnpay_action_view_orders),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }

                            Spacer(Modifier.height(HcSpacing.md))

                            TextButton(
                                onClick = onNavigateToHome,
                                shape = RoundedCornerShape(HcRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = HcTouchTarget.minSize)
                            ) {
                                Text(
                                    text = stringResource(R.string.vnpay_action_go_home),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                        VnpayPaymentResultState.PENDING,
                        VnpayPaymentResultState.UNKNOWN -> {
                            val isPending = resultState == VnpayPaymentResultState.PENDING
                            val containerColor = MaterialTheme.hcSemanticColors.warningContainer
                            val contentColor = MaterialTheme.hcSemanticColors.warning

                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(containerColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPending) Icons.Default.Schedule else Icons.Outlined.ErrorOutline,
                                    contentDescription = stringResource(
                                        if (isPending) R.string.vnpay_status_pending_desc else R.string.vnpay_status_unknown_desc
                                    ),
                                    tint = contentColor,
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            Spacer(Modifier.height(HcSpacing.xl))

                            Text(
                                text = stringResource(
                                    if (isPending) R.string.vnpay_payment_pending_title else R.string.vnpay_payment_unknown_title
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(HcSpacing.sm))

                            Text(
                                text = stringResource(
                                    if (isPending) R.string.vnpay_payment_pending_desc else R.string.vnpay_payment_unknown_desc,
                                    orderId
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(HcSpacing.xxl))

                            if (canVerifyWithServer) {
                                Button(
                                    onClick = { manualVerifyTick++ },
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.buttonHeight)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    Text(
                                        text = stringResource(R.string.vnpay_action_recheck_status),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee()
                                    )
                                }

                                Spacer(Modifier.height(HcSpacing.md))

                                OutlinedButton(
                                    onClick = onNavigateToOrders,
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.buttonHeight)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    Text(
                                        text = stringResource(R.string.vnpay_action_view_orders),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee()
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onNavigateToOrders,
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.buttonHeight)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    Text(
                                        text = stringResource(R.string.vnpay_action_view_orders),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee()
                                    )
                                }
                            }

                            Spacer(Modifier.height(HcSpacing.md))

                            TextButton(
                                onClick = onNavigateToHome,
                                shape = RoundedCornerShape(HcRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = HcTouchTarget.minSize)
                            ) {
                                Text(
                                    text = stringResource(R.string.vnpay_action_go_home),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
