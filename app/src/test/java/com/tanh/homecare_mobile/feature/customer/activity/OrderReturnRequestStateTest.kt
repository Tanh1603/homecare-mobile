package com.tanh.homecare_mobile.feature.customer.activity

import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderReturnRequestStateTest {

    private fun sampleOrder(lines: List<OrderLineResponse>) = OrderResponse(
        id = "ord-1",
        shippingAddress = "12 Le Loi",
        totalAmount = 200_000L,
        status = "DELIVERED",
        paymentStatus = "PAID",
        lines = lines
    )

    private fun sampleLine(
        id: String = "line-1",
        status: String = "DELIVERED",
        qty: Int = 2,
        deliveredQty: Int = 2,
        unitKeys: List<String> = listOf("line-1:1", "line-1:2")
    ) = OrderLineResponse(
        id = id,
        productId = "prd-1",
        productName = "Bo mach dieu hoa",
        quantity = qty,
        unitPrice = 100_000L,
        lineTotal = 200_000L,
        fulfillmentStatus = status,
        deliveredQuantity = deliveredQty,
        deliveredUnitKeys = unitKeys
    )

    @Test
    fun failsWhenOrderLoadFails() {
        val result = resolveOrderReturnData(
            orderResult = Result.failure(RuntimeException("Timeout 504")),
            returnsResult = Result.success(emptyList()),
            lineId = "line-1"
        )
        assertTrue(result.isFailure)
        assertEquals("Timeout 504", result.exceptionOrNull()?.message)
    }

    @Test
    fun failsWhenReturnsHistoryLoadFails() {
        val result = resolveOrderReturnData(
            orderResult = Result.success(sampleOrder(listOf(sampleLine()))),
            returnsResult = Result.failure(RuntimeException("Network offline")),
            lineId = "line-1"
        )
        assertTrue(result.isFailure)
        assertEquals("Network offline", result.exceptionOrNull()?.message)
    }

    @Test
    fun failsWhenTargetLineNotFoundInLoadedOrder() {
        val result = resolveOrderReturnData(
            orderResult = Result.success(sampleOrder(listOf(sampleLine(id = "other-line")))),
            returnsResult = Result.success(emptyList()),
            lineId = "line-1"
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun disablesSubmitWhenAllDeliveredUnitsAlreadyClaimed() {
        val existing = listOf(
            OrderReturnResponse(
                id = "ret-1",
                orderId = "ord-1",
                orderLineId = "line-1",
                buyerProfileId = "cust-1",
                returnType = "REFUND",
                quantity = 2,
                reason = "Broken",
                status = "REQUESTED",
                unitKeys = listOf("line-1:1", "line-1:2")
            )
        )
        val result = resolveOrderReturnData(
            orderResult = Result.success(sampleOrder(listOf(sampleLine()))),
            returnsResult = Result.success(existing),
            lineId = "line-1"
        )
        assertTrue(result.isSuccess)
        val data = result.getOrThrow()
        assertFalse(data.canSubmit)
        assertEquals(0, data.remainingQuantity)
        assertTrue(data.availableUnitKeys.isEmpty())
    }

    @Test
    fun ignoresRejectedReturnsAndAllowsRemainingUnit() {
        val existing = listOf(
            OrderReturnResponse(
                id = "ret-rejected",
                orderId = "ord-1",
                orderLineId = "line-1",
                buyerProfileId = "cust-1",
                returnType = "REFUND",
                quantity = 1,
                reason = "Wrong",
                status = "REJECTED",
                unitKeys = listOf("line-1:1")
            )
        )
        val result = resolveOrderReturnData(
            orderResult = Result.success(sampleOrder(listOf(sampleLine(qty = 1, deliveredQty = 1, unitKeys = listOf("line-1:1"))))),
            returnsResult = Result.success(existing),
            lineId = "line-1"
        )
        assertTrue(result.isSuccess)
        val data = result.getOrThrow()
        assertTrue(data.canSubmit)
        assertEquals(1, data.remainingQuantity)
        assertEquals(listOf("line-1:1"), data.availableUnitKeys)
    }

    @Test
    fun capsUnitSelectionAndRejectsOverSelectionAgainstLegacyPartialReturnRemainingQuantity() {
        val legacyPartialReturnWithoutUnitKeys = listOf(
            OrderReturnResponse(
                id = "ret-legacy",
                orderId = "ord-1",
                orderLineId = "line-1",
                buyerProfileId = "cust-1",
                returnType = "REFUND",
                quantity = 1,
                reason = "Old partial return",
                status = "REQUESTED",
                unitKeys = emptyList()
            )
        )
        val data = resolveOrderReturnData(
            orderResult = Result.success(sampleOrder(listOf(sampleLine(qty = 2, deliveredQty = 2)))),
            returnsResult = Result.success(legacyPartialReturnWithoutUnitKeys),
            lineId = "line-1"
        ).getOrThrow()

        assertTrue(data.canSubmit)
        assertEquals(1, data.remainingQuantity)
        assertEquals(listOf("line-1:1", "line-1:2"), data.availableUnitKeys)

        var selected = toggleUnitKeySelection(emptyList(), "line-1:1", data.remainingQuantity)
        assertEquals(listOf("line-1:1"), selected)

        // Second distinct unit exceeds remainingQuantity = 1 -> ignored by toggle helper
        selected = toggleUnitKeySelection(selected, "line-1:2", data.remainingQuantity)
        assertEquals(listOf("line-1:1"), selected)

        // Even if over-selection reached submission validator, reject mismatch cleanly instead of clamping qty
        val invalidSubmit = validateAndBuildReturnSubmission(
            data = data,
            selectedUnitKeys = listOf("line-1:1", "line-1:2"),
            quantity = 1,
            reason = "Broken"
        )
        assertTrue(invalidSubmit.isFailure)

        val validSubmit = validateAndBuildReturnSubmission(
            data = data,
            selectedUnitKeys = selected,
            quantity = 1,
            reason = "Broken"
        )
        assertTrue(validSubmit.isSuccess)
        assertEquals(1 to listOf("line-1:1"), validSubmit.getOrThrow())
    }
}
