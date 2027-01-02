package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.resources.R as StringsR
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

private const val OPENFREEMAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val OPENFREEMAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val PIN_SOURCE_ID = "journal-location-pin-source"
private const val PIN_LAYER_ID = "journal-location-pin-layer"
private const val DEFAULT_MAP_ZOOM = 14.0

private val MapContainerShape = RoundedCornerShape(24.dp)
private val MapOverlayShape = RoundedCornerShape(14.dp)

private class MapViewState {
    var map: MapLibreMap? = null
    var requestedStyleUri: String? = null
    var lastLat: Double = Double.NaN
    var lastLon: Double = Double.NaN
}

@Composable
fun MapLibreLocationView(
    latitude: Double,
    longitude: Double,
    placeName: String,
    modifier: Modifier = Modifier,
    onMapTap: ((Double, Double) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val styleUri = if (isDarkTheme) OPENFREEMAP_STYLE_DARK else OPENFREEMAP_STYLE_LIGHT

    val mapSurfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()
    val pinColor = MaterialTheme.colorScheme.primary.toArgb()
    val pinStrokeColor = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()

    val latestOnMapTap by rememberUpdatedState(onMapTap)
    val latestLat by rememberUpdatedState(latitude)
    val latestLon by rememberUpdatedState(longitude)

    val mapState = remember { MapViewState() }
    var hasLoadError by remember { mutableStateOf(false) }

    val mapView = remember(context) {
        createJournalMapView(
            context = context,
            foregroundLoadColor = mapSurfaceColor,
        )
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var isDestroyed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!isDestroyed) mapView.onStart()
                Lifecycle.Event.ON_RESUME -> if (!isDestroyed) mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> if (!isDestroyed) mapView.onPause()
                Lifecycle.Event.ON_STOP -> if (!isDestroyed) mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!isDestroyed) {
                        mapView.onDestroy()
                        isDestroyed = true
                    }
                }
                else -> Unit
            }
        }
        val failListener = MapView.OnDidFailLoadingMapListener {
            hasLoadError = true
        }
        val finishListener = MapView.OnDidFinishLoadingMapListener {
            hasLoadError = false
        }

        mapView.addOnDidFailLoadingMapListener(failListener)
        mapView.addOnDidFinishLoadingMapListener(finishListener)
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeOnDidFailLoadingMapListener(failListener)
            mapView.removeOnDidFinishLoadingMapListener(finishListener)
            if (!isDestroyed) {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
                isDestroyed = true
            }
        }
    }

    val mapAccessibilityLabel = if (placeName.isNotBlank()) {
        stringResource(StringsR.string.ds_map_location_named, placeName)
    } else {
        stringResource(StringsR.string.ds_map_location)
    }

    Box(
        modifier = modifier
            .clip(MapContainerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics {
                contentDescription = mapAccessibilityLabel
            },
    ) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapState.map = map
                        map.configureInteractiveUiSettings()
                        map.addOnMapClickListener { latLng ->
                            val callback = latestOnMapTap ?: return@addOnMapClickListener false
                            callback(latLng.latitude, latLng.longitude)
                            true
                        }
                        mapState.requestedStyleUri = styleUri
                        mapState.lastLat = latestLat
                        mapState.lastLon = latestLon
                        applyStyleAndPin(
                            map = map,
                            styleUri = styleUri,
                            latitude = latestLat,
                            longitude = latestLon,
                            pinColor = pinColor,
                            pinStrokeColor = pinStrokeColor,
                        )
                    }
                }
            },
            update = {
                val map = mapState.map ?: return@AndroidView
                if (mapState.requestedStyleUri != styleUri) {
                    hasLoadError = false
                    mapState.requestedStyleUri = styleUri
                    mapState.lastLat = latitude
                    mapState.lastLon = longitude
                    applyStyleAndPin(
                        map = map,
                        styleUri = styleUri,
                        latitude = latitude,
                        longitude = longitude,
                        pinColor = pinColor,
                        pinStrokeColor = pinStrokeColor,
                    )
                } else if (mapState.lastLat != latitude || mapState.lastLon != longitude) {
                    mapState.lastLat = latitude
                    mapState.lastLon = longitude
                    updatePinAndCamera(
                        map = map,
                        latitude = latitude,
                        longitude = longitude,
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (placeName.isNotBlank() && !hasLoadError) {
            MapPlaceChip(
                placeName = placeName,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
            )
        }

        if (hasLoadError) {
            MapOfflineBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
            )
        }
    }
}

private fun applyStyleAndPin(
    map: MapLibreMap,
    styleUri: String,
    latitude: Double,
    longitude: Double,
    pinColor: Int,
    pinStrokeColor: Int,
) {
    val point = Point.fromLngLat(longitude, latitude)
    val source = GeoJsonSource(PIN_SOURCE_ID, point)
    val layer = CircleLayer(PIN_LAYER_ID, PIN_SOURCE_ID).withProperties(
        circleRadius(9f),
        circleColor(pinColor),
        circleStrokeWidth(3f),
        circleStrokeColor(pinStrokeColor),
    )

    map.setStyle(
        Style.Builder()
            .fromUri(styleUri)
            .withSource(source)
            .withLayer(layer),
    ) {
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), DEFAULT_MAP_ZOOM))
    }
}

private fun updatePinAndCamera(
    map: MapLibreMap,
    latitude: Double,
    longitude: Double,
) {
    map.getStyle { style ->
        val source = style.getSourceAs<GeoJsonSource>(PIN_SOURCE_ID)
        source?.setGeoJson(Point.fromLngLat(longitude, latitude))
    }
    val targetZoom = maxOf(map.cameraPosition.zoom, DEFAULT_MAP_ZOOM)
    map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), targetZoom))
}

@Composable
private fun MapPlaceChip(
    placeName: String,
    modifier: Modifier = Modifier,
) {
    ElevatedAssistChip(
        onClick = {},
        label = {
            Text(
                text = placeName,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        colors = AssistChipDefaults.elevatedAssistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
            labelColor = MaterialTheme.colorScheme.onSurface,
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = modifier,
    )
}

@Composable
private fun MapOfflineBanner(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MapOverlayShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(StringsR.string.ds_map_offline_banner),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}
