package com.tanh.homecare_mobile.feature.customer.household

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale

@Serializable
data class MapSearchResult(
    @SerialName("display_name") val displayName: String,
    val lat: String,
    val lon: String
)

private object NominatimGeocoder {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchVietnam(query: String): List<MapSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=json&countrycodes=vn&limit=5&q=$encoded"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "HomeCare-Mobile/1.0 (contact@homecare.vn)")
            .header("Accept-Language", "vi")
            .build()
        try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                json.decodeFromString<List<MapSearchResult>>(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

private class HomeCareMapJsBridge(
    private val onCoordinatesChanged: (lat: Double, lng: Double) -> Unit
) {
    @JavascriptInterface
    fun onLocationSelected(lat: Double, lng: Double) {
        onCoordinatesChanged(lat, lng)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerDialog(
    initialQuery: String = "",
    initialLat: Double? = null,
    initialLng: Double? = null,
    onDismiss: () -> Unit,
    onConfirm: (lat: Double, lng: Double) -> Unit
) {
    val defaultLat = initialLat ?: 10.776889 // Ho Chi Minh City center default
    val defaultLng = initialLng ?: 106.700806

    var searchQuery by remember { mutableStateOf(initialQuery) }
    var searchResults by remember { mutableStateOf<List<MapSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var selectedLat by remember { mutableDoubleStateOf(defaultLat) }
    var selectedLng by remember { mutableDoubleStateOf(defaultLng) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val scope = rememberCoroutineScope()

    fun performSearch() {
        if (searchQuery.isBlank()) return
        scope.launch {
            isSearching = true
            searchResults = NominatimGeocoder.searchVietnam(searchQuery)
            isSearching = false
        }
    }

    LaunchedEffect(initialQuery) {
        if (initialLat == null && initialLng == null && initialQuery.isNotBlank()) {
            val found = NominatimGeocoder.searchVietnam(initialQuery)
            val first = found.firstOrNull()
            val lat = first?.lat?.toDoubleOrNull()
            val lng = first?.lon?.toDoubleOrNull()
            if (lat != null && lng != null) {
                selectedLat = lat
                selectedLng = lng
                webViewRef?.evaluateJavascript("window.movePin($lat, $lng, 16);", null)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Chọn vị trí trên bản đồ", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Đóng")
                        }
                    },
                    colors = hcPrimaryTopAppBarColors()
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Tọa độ đã ghim: %.6f, %.6f",
                                    selectedLat,
                                    selectedLng
                                ),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Chạm lên bản đồ hoặc kéo ghim xanh để chỉnh chính xác vị trí nhà bạn.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onConfirm(selectedLat, selectedLng) },
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HcTouchTarget.buttonHeight)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Xác nhận vị trí này", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            addJavascriptInterface(
                                HomeCareMapJsBridge { lat, lng ->
                                    post {
                                        selectedLat = lat
                                        selectedLng = lng
                                    }
                                },
                                "HomeCareMapBridge"
                            )
                            loadDataWithBaseURL(
                                "https://homecare.local/",
                                buildLeafletHtml(defaultLat, defaultLng),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    }
                )

                // Floating Search Bar + Suggestions Overlay
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HcSpacing.md)
                        .align(Alignment.TopCenter)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HcRadius.md),
                        shadowElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { HcSingleLineText("Tìm địa chỉ, tên đường, chung cư...", fontSize = 13.sp) },
                            singleLine = true,
                            trailingIcon = {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    IconButton(onClick = { performSearch() }) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = "Tìm trên bản đồ",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (searchResults.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Card(
                            shape = RoundedCornerShape(HcRadius.md),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                        ) {
                            LazyColumn {
                                items(searchResults) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val lat = item.lat.toDoubleOrNull()
                                                val lng = item.lon.toDoubleOrNull()
                                                if (lat != null && lng != null) {
                                                    selectedLat = lat
                                                    selectedLng = lng
                                                    searchQuery = item.displayName
                                                    searchResults = emptyList()
                                                    webViewRef?.evaluateJavascript(
                                                        "window.movePin($lat, $lng, 17);",
                                                        null
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item.displayName,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildLeafletHtml(initialLat: Double, initialLng: Double): String = """
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <style>
    html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #F6F8F7; }
    .hc-pin {
      width: 24px; height: 24px; border-radius: 50% 50% 50% 0;
      background: #0F7A3A; border: 3px solid #FFFFFF;
      transform: rotate(-45deg); box-shadow: 0 3px 8px rgba(12, 23, 19, 0.35);
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    var map = L.map('map', { zoomControl: true }).setView([$initialLat, $initialLng], 15);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap'
    }).addTo(map);
    var icon = L.divIcon({ className: '', html: '<div class="hc-pin"></div>', iconSize: [24, 24], iconAnchor: [12, 24] });
    var marker = L.marker([$initialLat, $initialLng], { draggable: true, icon: icon }).addTo(map);
    function emitPos(latlng) {
      if (window.HomeCareMapBridge) {
        window.HomeCareMapBridge.onLocationSelected(latlng.lat, latlng.lng);
      }
    }
    marker.on('dragend', function(e) { emitPos(e.target.getLatLng()); });
    map.on('click', function(e) {
      marker.setLatLng(e.latlng);
      emitPos(e.latlng);
    });
    window.movePin = function(lat, lng, zoom) {
      var pos = L.latLng(lat, lng);
      marker.setLatLng(pos);
      map.setView(pos, zoom || 16);
      emitPos(pos);
    };
  </script>
</body>
</html>
""".trimIndent()
