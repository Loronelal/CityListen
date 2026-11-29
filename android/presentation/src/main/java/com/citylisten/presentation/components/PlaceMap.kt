package com.citylisten.presentation.components

import android.preference.PreferenceManager
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.citylisten.domain.model.GeoPoint
import com.citylisten.presentation.R
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

/**
 * Один подписанный маркер, отображаемый на [PlaceMap].
 */
data class PlaceMapMarker(
    val point: GeoPoint,
    val label: String
)

/**
 * Настоящая карта OpenStreetMap с маркером текущего места или
 * сохранённых историй, показанных на экране карты.
 *
 * Карта в основном предназначена для просмотра: экран прогулки следует за пользователем, а
 * масштабирование жестами и панорамирование остаются доступны для подробного просмотра.
 */
@Composable
fun PlaceMap(
    point: GeoPoint?,
    placeName: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    markers: List<PlaceMapMarker> = emptyList(),
    showRecenterButton: Boolean = false
) {
    val inspection = LocalInspectionMode.current
    if ((point == null && markers.isEmpty()) || inspection) {
        MapPlaceholder(
            placeName = placeName,
            modifier = modifier,
            shape = shape
        )
        return
    }

    val context = LocalContext.current
    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            load(context, PreferenceManager.getDefaultSharedPreferences(context))
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            zoomController.setVisibility(
                org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER
            )
            controller.setZoom(16.0)
            overlays.add(CopyrightOverlay(context).apply { setTextSize(10) })
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            // Only pause here. onDetach() shuts down osmdroid's shared tile
            // cache; when the layout switches between compact and wide on
            // rotation the old map is disposed after the new one is created,
            // which left the new map on a grey tile grid.
            mapView.onPause()
        }
    }

    var lastPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var lastAnchor by remember { mutableStateOf<GeoPoint?>(null) }
    var lastName by remember { mutableStateOf<String?>(null) }
    var lastMarkers by remember { mutableStateOf<List<PlaceMapMarker>>(emptyList()) }

    Box(modifier = modifier.clip(shape)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                val center = point ?: markers.firstOrNull()?.point
                if (center != null && center != lastPoint) {
                    lastPoint = center
                    view.controller.setZoom(16.0)
                    view.controller.setCenter(OsmPoint(center.latitude, center.longitude))
                }
                if (markers != lastMarkers || placeName != lastName ||
                    (markers.isEmpty() && center != lastAnchor)
                ) {
                    lastAnchor = center
                    lastMarkers = markers
                    lastName = placeName
                    view.overlays.removeAll { it is Marker }
                    markers.forEach { marker ->
                        view.overlays.add(
                            buildMarker(view, marker.point, marker.label)
                        )
                    }
                    if (markers.isEmpty() && center != null && !placeName.isNullOrBlank()) {
                        view.overlays.add(
                            buildMarker(view, center, placeName)
                        )
                    }
                    view.invalidate()
                }
            }
        )
        if (isSystemInDarkTheme()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.18f))
            )
        }
        if (showRecenterButton && point != null) {
            val recenterLabel = stringResource(R.string.map_center_location)
            FilledTonalIconButton(
                onClick = {
                    lastPoint = null
                    mapView.controller.setZoom(16.0)
                    mapView.controller.setCenter(
                        OsmPoint(point.latitude, point.longitude)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .semantics { contentDescription = recenterLabel }
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null
                )
            }
        }
        Text(
            text = "© OpenStreetMap",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .background(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

private fun buildMarker(
    mapView: MapView,
    point: GeoPoint,
    label: String
): Marker = Marker(mapView).apply {
    position = OsmPoint(point.latitude, point.longitude)
    title = label
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    setOnMarkerClickListener { clicked, _ ->
        clicked.showInfoWindow()
        true
    }
}

@Composable
private fun MapPlaceholder(
    placeName: String?,
    modifier: Modifier,
    shape: Shape
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = placeName ?: stringResource(R.string.map_label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 44.dp)
        )
    }
}
