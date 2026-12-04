package com.example.crocanti_chiken_s5.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Selector de dirección sobre Google Maps. El cliente toca el mapa y el
 * punto elegido se usa para calcular si está dentro de los 5 km de reparto.
 */
@Composable
fun SelectorUbicacionMapa(
    centroLat: Double,
    centroLng: Double,
    seleccion: Pair<Double, Double>?,
    onSeleccion: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
    altura: Dp = 230.dp
) {
    val context = LocalContext.current
    if (!apiKeyDisponible(context)) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Mapa no disponible",
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    "Configura MAPS_API_KEY en local.properties o el meta-data del " +
                        "manifiesto para marcar la dirección en el mapa.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val centro = LatLng(centroLat, centroLng)
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            seleccion?.let { LatLng(it.first, it.second) } ?: centro,
            14f
        )
    }
    val marcador = remember(seleccion) {
        seleccion?.let { MarkerState(position = LatLng(it.first, it.second)) }
    }

    GoogleMap(
        modifier = modifier
            .fillMaxWidth()
            .height(altura),
        cameraPositionState = camera,
        properties = MapProperties(),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = false
        ),
        onMapClick = { punto ->
            onSeleccion(punto.latitude, punto.longitude)
        }
    ) {
        if (marcador != null) {
            Marker(
                state = marcador,
                title = "Punto de entrega",
                snippet = "Toca otro lugar del mapa para moverlo",
                icon = BitmapDescriptorFactory.defaultMarker(
                    BitmapDescriptorFactory.HUE_RED
                )
            )
        }
    }
}
