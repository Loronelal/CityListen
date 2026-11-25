package com.citylisten.presentation.components

import android.preference.PreferenceManager
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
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
 * Real OpenStreetMap surface with a single marker.
 *
 * The map is intentionally read-mostly: the walk screen follows the user, while
 * pinch-zoom and panning remain available for a closer look.
 */
@Composable
fun PlaceMap(
    point: GeoPoint?,
    placeName: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp)
) {
    val inspection = LocalInspectionMode.current
    if (point == null || inspection) {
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
    var lastName by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.clip(shape)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                val pointChanged = lastPoint != point
                if (pointChanged) {
                    lastPoint = point
                    view.controller.setZoom(16.0)
                    view.controller.setCenter(OsmPoint(point.latitude, point.longitude))
                }
                if (pointChanged || lastName != placeName) {
                    lastName = placeName
                    view.overlays.removeAll { it is Marker }
                    val marker = Marker(view).apply {
                        position = OsmPoint(point.latitude, point.longitude)
                        title = placeName.orEmpty()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { clicked, _ ->
                            clicked.showInfoWindow()
                            true
                        }
                    }
                    view.overlays.add(marker)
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
