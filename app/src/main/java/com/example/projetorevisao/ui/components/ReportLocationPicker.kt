package com.example.projetorevisao.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.projetorevisao.ui.theme.RcTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Mini-mapa do Relatar: o pino fica fixo no centro e a pessoa arrasta o mapa até o ponto certo
 * (mesmo efeito de arrastar o pino, mas sem precisar acertar um alvo pequeno com o dedo).
 * A cada parada, [onCenterChanged] recebe a coordenada escolhida.
 *
 * Usa OpenStreetMap (Leaflet) como o mapa alternativo do Início.
 * INTEGRAR: trocar pelo Google Maps quando a chave do app estiver liberada para todos os SHA-1.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ReportLocationPicker(
    startLatitude: Double,
    startLongitude: Double,
    onCenterChanged: (latitude: Double, longitude: Double) -> Unit,
    modifier: Modifier = Modifier,
    /** Muda quando a pessoa toca em "Usar minha localização": o mapa volta para [startLatitude]/[startLongitude]. */
    recenterKey: Int = 0
) {
    val currentOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tileFilter = MapStyle.leafletTileFilter(isDark)
    val loadingBg = String.format("#%06X", MaterialTheme.colorScheme.surfaceContainerHigh.toArgb() and 0xFFFFFF)
    var appliedRecenter by remember { mutableStateOf(recenterKey) }

    Box(modifier.semantics { contentDescription = "Mapa para marcar onde aconteceu. Arraste o mapa para mover o ponto." }) {
        if (!LocalInspectionMode.current) {
            // O HTML só depende do ponto inicial e do tema: não recarrega a cada movimento.
            val html = remember(isDark) {
                """
                <!DOCTYPE html><html><head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                  html, body { margin: 0; padding: 0; background: $loadingBg; }
                  #map { position: absolute; top: 0; right: 0; bottom: 0; left: 0; background: $loadingBg; }
                  .leaflet-tile-pane { filter: $tileFilter; }
                  .leaflet-control-attribution { font-size: 10px; }
                </style></head><body><div id="map"></div><script>
                  function fit() { var el = document.getElementById('map'); el.style.height = window.innerHeight + 'px'; el.style.width = window.innerWidth + 'px'; }
                  fit();
                  var map = L.map('map', { zoomControl: false, attributionControl: false }).setView([$startLatitude, $startLongitude], 17);
                  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);
                  L.control.attribution({ position: 'bottomleft', prefix: false }).addAttribution('© OpenStreetMap').addTo(map);
                  function report() { var c = map.getCenter(); RcPicker.onCenter(c.lat, c.lng); }
                  map.on('moveend', report);
                  window.rcRecenter = function (lat, lng) { map.setView([lat, lng], 17); };
                  window.addEventListener('resize', function () { fit(); map.invalidateSize(); });
                  [100, 400, 1200].forEach(function (ms) { setTimeout(function () { fit(); map.invalidateSize(); }, ms); });
                  report();
                </script></body></html>
                """.trimIndent()
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onCenter(lat: Double, lng: Double) {
                                post { currentOnCenterChanged(lat, lng) }
                            }
                        }, "RcPicker")
                        loadDataWithBaseURL("https://unpkg.com", html, "text/html", "UTF-8", null)
                        tag = html
                    }
                },
                update = { webView ->
                    if (webView.tag != html) {
                        webView.tag = html
                        webView.loadDataWithBaseURL("https://unpkg.com", html, "text/html", "UTF-8", null)
                    }
                    if (appliedRecenter != recenterKey) {
                        appliedRecenter = recenterKey
                        webView.evaluateJavascript("window.rcRecenter && window.rcRecenter($startLatitude, $startLongitude);", null)
                    }
                }
            )
        }
        // Pino fixo: a ponta fica exatamente no centro do mapa.
        Icon(
            imageVector = CitizenIcons.LocationPin,
            contentDescription = null,
            tint = RcTheme.colors.critical,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-20).dp)
                .size(40.dp)
        )
    }
}

/** Rua e bairro do ponto escolhido, sem número de casa (regra do Relatar: nada de endereço exato). */
data class PickedPlace(val street: String?, val neighborhood: String?) {
    val label: String
        get() = listOfNotNull(street?.takeIf { it.isNotBlank() }, neighborhood?.takeIf { it.isNotBlank() })
            .distinct()
            .joinToString(" · ")
}

/**
 * Endereço aproximado pelo Geocoder do aparelho. Devolve null se o aparelho não tiver o serviço,
 * estiver sem internet ou demorar mais de 4 s; a pessoa pode digitar o local.
 */
suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): PickedPlace? {
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))
    val address: Address? = withTimeoutOrNull(4_000) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) { if (cont.isActive) cont.resume(addresses.firstOrNull()) }
                        override fun onError(errorMessage: String?) { if (cont.isActive) cont.resume(null) }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }
        } catch (_: Exception) {
            null
        }
    }
    if (com.example.projetorevisao.BuildConfig.DEBUG) {
        android.util.Log.d("RcPicker", "geocoder: rua=${address?.thoroughfare} sub=${address?.subLocality} cidade=${address?.locality}")
    }
    address ?: return null
    val place = PickedPlace(
        street = address.thoroughfare,
        neighborhood = address.subLocality ?: address.locality
    )
    return place.takeIf { it.label.isNotBlank() }
}

/**
 * Coordenada de um endereço digitado (busca "Ir para endereço" do Início), limitada à Grande São Paulo.
 * Null se o aparelho não tiver Geocoder, estiver sem internet, não achar nada ou demorar mais de 5 s.
 */
suspend fun geocodeAddress(context: Context, query: String): Pair<Double, Double>? {
    if (!Geocoder.isPresent() || query.isBlank()) return null
    val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))
    // Caixa da Grande São Paulo: "Rua Augusta" não vai parar em outra cidade.
    val south = -24.01; val west = -46.83; val north = -23.35; val east = -46.36
    val address: Address? = withTimeoutOrNull(5_000) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 1, south, west, north, east, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) { if (cont.isActive) cont.resume(addresses.firstOrNull()) }
                        override fun onError(errorMessage: String?) { if (cont.isActive) cont.resume(null) }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(query, 1, south, west, north, east)?.firstOrNull()
                }
            }
        } catch (_: Exception) {
            null
        }
    }
    if (com.example.projetorevisao.BuildConfig.DEBUG) {
        android.util.Log.d("RcPicker", "geocoder endereço: ${address?.latitude},${address?.longitude}")
    }
    return address?.let { it.latitude to it.longitude }
}
