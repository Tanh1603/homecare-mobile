package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CheckoutUiState {
    data object Idle : CheckoutUiState
    data object CreatingOrder : CheckoutUiState
    data class OrderCreated(val order: OrderResponse) : CheckoutUiState
    data class CodOrderConfirmed(val order: OrderResponse) : CheckoutUiState
    data class LaunchingPayment(val orderId: String, val paymentUrl: String) : CheckoutUiState
    data class PaymentSuccess(val orderId: String) : CheckoutUiState
    data class PaymentFailed(val orderId: String, val responseCode: String) : CheckoutUiState
    data class Error(val message: String) : CheckoutUiState
}

class CommerceCheckoutViewModel(
    val cartManager: CartManager,
    private val repository: CommerceRepository,
    private val pendingStore: PendingCheckoutStore = InMemoryPendingCheckoutStore(),
    private val accountScopeProvider: () -> String = { "default" }
) : ViewModel() {

    private val _uiState = MutableStateFlow<CheckoutUiState>(CheckoutUiState.Idle)
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()
    private val _codEnabled = MutableStateFlow(false)
    val codEnabled: StateFlow<Boolean> = _codEnabled.asStateFlow()
    private var lastInstallationRequest: InstallationRequest? = null

    fun loadCapabilities() {
        viewModelScope.launch {
            repository.getCapabilities().onSuccess { caps ->
                _codEnabled.value = caps.codEnabled
            }
        }
    }

    fun checkout(
        shippingAddress: String,
        shippingAddressId: String? = null,
        installOfferingId: String? = null,
        serviceAddressId: String? = null,
        installProviderId: String? = null,
        installConsentAccepted: Boolean? = null,
        acknowledgeUnknownCompatibility: Boolean = false,
        acknowledgeUnknownCompatibilityMap: Map<String, Boolean> = emptyMap(),
        paymentMethod: String = "VNPAY"
    ) {
        val currentItems = cartManager.items.value
        if (currentItems.isEmpty()) {
            _uiState.value = CheckoutUiState.Error("Giỏ hàng đang trống")
            return
        }

        if (shippingAddressId.isNullOrBlank() && shippingAddress.isBlank()) {
            _uiState.value = CheckoutUiState.Error("Vui lòng nhập địa chỉ nhận hàng")
            return
        }

        val normalizedPaymentMethod = paymentMethod.trim().uppercase().ifBlank { "VNPAY" }
        if (normalizedPaymentMethod == "COD") {
            if (!installOfferingId.isNullOrBlank()) {
                _uiState.value = CheckoutUiState.Error("Không hỗ trợ thanh toán khi nhận hàng (COD) cho đơn kèm lắp đặt.")
                return
            }
            if (!_codEnabled.value) {
                _uiState.value = CheckoutUiState.Error("Thanh toán khi nhận hàng (COD) hiện tạm tắt.")
                return
            }
        }

        val orderLines = currentItems.map {
            val itemAck = if (it.targetDeviceId != null && it.compatibilityStatus != "VERIFIED_COMPATIBLE") {
                acknowledgeUnknownCompatibilityMap[it.selectionKey] ?: acknowledgeUnknownCompatibility
            } else {
                null
            }
            OrderLineRequest(
                productId = it.product.id,
                quantity = it.quantity,
                targetDeviceId = it.targetDeviceId,
                acknowledgeUnknownCompatibility = itemAck
            )
        }

        val fingerprint =
            "$orderLines|${shippingAddress.trim()}|$shippingAddressId|$installOfferingId|$serviceAddressId|$installProviderId|$installConsentAccepted|$normalizedPaymentMethod"

        _uiState.value = CheckoutUiState.CreatingOrder
        lastInstallationRequest = InstallationRequest(installOfferingId, serviceAddressId)

        viewModelScope.launch {
            val accountScope = accountScopeProvider()
            val orderIdempotencyKey = try {
                pendingStore.getOrCreateOrderKey(accountScope, fingerprint)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = CheckoutUiState.Error(
                    "Không thể lưu trạng thái đơn hàng tạm thời. Vui lòng thử lại."
                )
                return@launch
            }
            val orderRes = repository.createOrderWithAddress(
                items = orderLines,
                shippingAddress = shippingAddress.trim().ifBlank { null },
                shippingAddressId = shippingAddressId?.takeIf { it.isNotBlank() },
                installOfferingId = installOfferingId?.takeIf { it.isNotBlank() },
                serviceAddressId = serviceAddressId?.takeIf { it.isNotBlank() },
                installProviderId = installProviderId?.takeIf { it.isNotBlank() },
                installConsentAccepted = installConsentAccepted,
                installConsentVersion = if (installOfferingId != null) "v0.2-d01" else null,
                idempotencyKey = orderIdempotencyKey,
                paymentMethod = normalizedPaymentMethod
            )
            orderRes.fold(
                onSuccess = { order ->
                    // Order is already persisted and stock reserved; clear cart & persisted draft key so retries cannot duplicate orders.
                    try {
                        pendingStore.clearPendingOrder(accountScope)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Order already succeeded on server; ignore best-effort cleanup error.
                    }
                    cartManager.clearCart()
                    if (order.isCod) {
                        _uiState.value = CheckoutUiState.CodOrderConfirmed(order)
                    } else {
                        _uiState.value = CheckoutUiState.OrderCreated(order)
                        launchPaymentForOrder(order.id, orderTotalAmount = order.totalAmount)
                    }
                },
                onFailure = { error ->
                    _uiState.value = CheckoutUiState.Error("Tạo đơn hàng thất bại: ${error.message}")
                }
            )
        }
    }

    fun continueWithoutInstallation(shippingAddress: String, shippingAddressId: String? = null) {
        checkout(shippingAddress, shippingAddressId, null, null)
    }

    fun hasInstallationRequest(): Boolean = lastInstallationRequest?.offeringId != null

    fun payExistingOrder(orderId: String, forceNewAttempt: Boolean = false) {
        if (_uiState.value is CheckoutUiState.CreatingOrder || _uiState.value is CheckoutUiState.LaunchingPayment) {
            return
        }
        _uiState.value = CheckoutUiState.CreatingOrder
        viewModelScope.launch {
            launchPaymentForOrder(orderId, forceNewAttempt = forceNewAttempt)
        }
    }

    fun clearPendingPaymentAttempt(orderId: String) {
        viewModelScope.launch {
            val accountScope = accountScopeProvider()
            try {
                pendingStore.clearPendingPayment(accountScope, orderId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort cleanup after payment result.
            }
        }
    }

    private suspend fun launchPaymentForOrder(
        orderId: String,
        orderTotalAmount: Long? = null,
        forceNewAttempt: Boolean = false
    ) {
        val accountScope = accountScopeProvider()
        val paymentKey = try {
            pendingStore.getOrCreatePaymentKey(accountScope, orderId, forceNewAttempt = forceNewAttempt)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.value = CheckoutUiState.Error(
                "Không thể lưu mã thanh toán tạm thời. Vui lòng thử lại."
            )
            return
        }
        val paymentRes = repository.createPaymentAttempt(
            orderId = orderId,
            returnUrl = "homecare://payment-result",
            idempotencyKey = paymentKey
        )
        paymentRes.fold(
            onSuccess = { attempt ->
                if (!attempt.paymentUrl.isNullOrBlank()) {
                    _uiState.value = CheckoutUiState.LaunchingPayment(
                        orderId = orderId,
                        paymentUrl = attempt.paymentUrl
                    )
                } else if (orderTotalAmount == 0L) {
                    try {
                        pendingStore.clearPendingPayment(accountScope, orderId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Payment already succeeded.
                    }
                    _uiState.value = CheckoutUiState.PaymentSuccess(orderId)
                } else {
                    _uiState.value = CheckoutUiState.Error("Không nhận được liên kết thanh toán")
                }
            },
            onFailure = { error ->
                _uiState.value = CheckoutUiState.Error("Tạo thanh toán thất bại: ${error.message}")
            }
        )
    }

    fun handlePaymentResult(isSuccess: Boolean, orderId: String?, responseCode: String = "00") {
        if (!orderId.isNullOrBlank()) {
            clearPendingPaymentAttempt(orderId)
        }
        if (isSuccess && !orderId.isNullOrBlank()) {
            cartManager.clearCart()
            _uiState.value = CheckoutUiState.PaymentSuccess(orderId)
        } else if (!isSuccess && !orderId.isNullOrBlank()) {
            _uiState.value = CheckoutUiState.PaymentFailed(orderId, responseCode)
        } else {
            _uiState.value = CheckoutUiState.Error("Thanh toán chưa hoàn tất hoặc đã bị hủy")
        }
    }

    fun resetState() {
        _uiState.value = CheckoutUiState.Idle
    }

    private data class InstallationRequest(val offeringId: String?, val serviceAddressId: String?)
}
