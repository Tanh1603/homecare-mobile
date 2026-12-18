package com.tanh.homecare_mobile.feature.customer.commerce

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.net.URI
import java.net.URLDecoder

data class VnpayReturnResult(
    val isSuccess: Boolean,
    val responseCode: String
)

internal fun parseVnpayReturnUrl(url: String): VnpayReturnResult? {
    val isAppReturn = url.startsWith("homecare://payment-result", ignoreCase = true)
    val isWebReturn = url.contains("/orders/payment-result", ignoreCase = true) &&
        (url.contains("vnp_ResponseCode=", ignoreCase = true) || url.contains("status=", ignoreCase = true))
    if (!isAppReturn && !isWebReturn) return null
    val query = try {
        URI(url).rawQuery
    } catch (_: Exception) {
        url.substringAfter('?', "")
    }.orEmpty()

    val params = query.split('&')
        .mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else URLDecoder.decode(pair.substring(0, idx), "UTF-8") to
                URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
        }
        .toMap()

    val responseCode = params["vnp_ResponseCode"] ?: params["status"]
    val txnStatus = params["vnp_TransactionStatus"]
    val isSuccess = responseCode == "00" && (txnStatus == null || txnStatus == "00")
    return VnpayReturnResult(
        isSuccess = isSuccess,
        responseCode = responseCode ?: "99"
    )
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VnpayPaymentWebViewScreen(
    paymentUrl: String,
    onPaymentFinished: (isSuccess: Boolean, responseCode: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var handled by remember { mutableStateOf(false) }

    BackHandler(onBack = onCancel)

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                private fun tryHandleReturn(url: String?): Boolean {
                    val result = url?.let(::parseVnpayReturnUrl) ?: return false
                    if (!handled) {
                        handled = true
                        onPaymentFinished(result.isSuccess, result.responseCode)
                    }
                    return true
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean = tryHandleReturn(request?.url?.toString())

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (tryHandleReturn(url)) {
                        view?.stopLoading()
                        return
                    }
                    isLoading = true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                }
            }
            loadUrl(paymentUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thanh toán VNPAY") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
