package com.tanh.homecare_mobile.feature.customer.commerce

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VnpayReturnUrlParserTest {

    @Test
    fun ignoresRegularSandboxGatewayUrls() {
        val result = parseVnpayReturnUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_Amount=18500000")
        assertNull(result)
    }

    @Test
    fun parsesSuccessfulVnpayReturnUrl() {
        val url = "homecare://payment-result?vnp_Amount=18500000&vnp_ResponseCode=00&vnp_TransactionStatus=00&vnp_TxnRef=HC-12345"
        val result = parseVnpayReturnUrl(url)
        assertNotNull(result)
        assertTrue(result!!.isSuccess)
        assertEquals("00", result.responseCode)
    }

    @Test
    fun parsesCancelledOrFailedVnpayReturnUrl() {
        val url = "homecare://payment-result?vnp_ResponseCode=24&vnp_TransactionStatus=02&vnp_TxnRef=HC-12345"
        val result = parseVnpayReturnUrl(url)
        assertNotNull(result)
        assertFalse(result!!.isSuccess)
        assertEquals("24", result.responseCode)
    }

    @Test
    fun parsesCustomStatusFallbackWhenVnpResponseCodeAbsent() {
        val url = "homecare://payment-result?status=00"
        val result = parseVnpayReturnUrl(url)
        assertNotNull(result)
        assertTrue(result!!.isSuccess)
        assertEquals("00", result.responseCode)
    }

    @Test
    fun parsesHttpOrdersPaymentResultReturnUrls() {
        val successUrl = "http://localhost:3000/orders/payment-result?vnp_ResponseCode=00&vnp_TransactionStatus=00"
        val successResult = parseVnpayReturnUrl(successUrl)
        assertNotNull(successResult)
        assertTrue(successResult!!.isSuccess)
        assertEquals("00", successResult.responseCode)

        val cancelledUrl = "https://homecare.local/orders/payment-result?vnp_ResponseCode=24&vnp_TransactionStatus=02"
        val cancelledResult = parseVnpayReturnUrl(cancelledUrl)
        assertNotNull(cancelledResult)
        assertFalse(cancelledResult!!.isSuccess)
        assertEquals("24", cancelledResult.responseCode)
    }
}
