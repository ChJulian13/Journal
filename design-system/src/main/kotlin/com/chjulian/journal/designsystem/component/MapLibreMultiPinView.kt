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
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.resources.R as StringsR
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val OPENFREEMAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val OPENFREEMAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val PINS_SOURCE_ID = "journal-multi-pin-source"
private const val UNSELECTED_LAYER_ID = "journal-multi-pin-unselected-layer"
private const val SELECTED_LAYER_ID = "journal-multi-pin-selected-layer"
private const val PROP_ID = "id"
private const val PROP_SELECTED = "selected"
private const val SINGLE_PIN_ZOOM = 13.0
private const val UNSELECTED_PIN_RADIUS = 9f
private const val UNSELECTED_PIN_STROKE_WIDTH = 2.5f
private const val SELECTED_PIN_RADIUS = 13f
private const val SELECTED_PIN_STROKE_WIDTH = 3.5f

private val MultiPinMapContainerShape = RoundedCornerShape(24.dp)
private val MultiPinMapOverlayShape = RoundedCornerShape(14.dp)

data class MapPinUi(
    val id: String,
    val title: String,
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
)

private class MultiPinMapViewState {
    var map: MapLibreMap? = null
    var requestedStyleUri: String? = null
    var lastPins: List<MapPinUi> = emptyList()
    var lastPinCount: Int = -1
    var lastSelectedPinId: String? = null
    var hasFittedCamera: Boolean = false
}

@Composable
fun MapLibreMultiPinView(
    pins: List<MapPinUi>,
    selectedPinId: String?,
    onSelectPin: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraPaddingPx = with(LocalDensity.current) { 64.dp.roundToPx() }

    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val styleUri = if (isDarkTheme) OPENFREEMAP_STYLE_DARK else OPENFREEMAP_STYLE_LIGHT

    val mapSurfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()
    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toArgb()
    val surfaceLowestArgb = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()

    val latestOnSelectPin by rememberUpdatedState(onSelectPin)
    val latestPins by rememberUpdatedState(pins)
    val latestSelectedPinId by rememberUpdatedState(selectedPinId)
    val latestStyleUri by rememberUpdatedState(styleUri)
    val latestPrimaryArgb by rememberUpdatedState(primaryArgb)
    val latestTertiaryArgb by rememberUpdatedState(tertiaryArgb)
    val latestSurfaceLowestArgb by rememberUpdatedState(surfaceLowestArgb)
    val latestCameraPaddingPx by rememberUpdatedState(cameraPaddingPx)

    val mapState = remember { MultiPinMapViewState() }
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

    val accessibilityLabel = if (pins.isEmpty()) {
        stringResource(StringsR.string.ds_map_memories_empty)
    } else {
        pluralStringResource(StringsR.plurals.ds_map_memories_count, pins.size, pins.size)
    }

    Box(
        modifier = modifier
            .clip(MultiPinMapContainerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics {
                contentDescription = accessibilityLabel
            },
    ) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapState.map = map
                        map.configureInteractiveUiSettings()
                        map.addOnMapClickListener { latLng ->
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val features = map.queryRenderedFeatures(
                                screenPoint,
                                UNSELECTED_LAYER_ID,
                                SELECTED_LAYER_ID,
                            )
                            val clickedPinId = features
                                .firstOrNull { it.hasNonNullValueForProperty(PROP_ID) }
                                ?.getStringProperty(PROP_ID)
                            if (!clickedPinId.isNullOrEmpty()) {
                                latestOnSelectPin(clickedPinId)
                                true
                            } else {
                                false
                            }
                        }

                        val currentPins = latestPins
                        val currentSelectedPinId = latestSelectedPinId
                        val currentStyleUri = latestStyleUri
                        mapState.requestedStyleUri = currentStyleUri
                        mapState.lastPins = currentPins
                        mapState.lastPinCount = currentPins.size
                        mapState.lastSelectedPinId = currentSelectedPinId
                        mapState.hasFittedCamera = currentPins.isNotEmpty()

                        applyStyleAndPins(
                            map = map,
                            styleUri = currentStyleUri,
                            pins = currentPins,
                            selectedPinId = currentSelectedPinId,
                            primaryArgb = latestPrimaryArgb,
                            tertiaryArgb = latestTertiaryArgb,
                            surfaceLowestArgb = latestSurfaceLowestArgb,
                            paddingPx = latestCameraPaddingPx,
                        )
                    }
                }
            },
            update = {
                val map = mapState.map ?: return@AndroidView
                if (mapState.requestedStyleUri != styleUri) {
                    hasLoadError = false
                    mapState.requestedStyleUri = styleUri
                    mapState.lastPins = pins
                    mapState.lastPinCount = pins.size
                    mapState.lastSelectedPinId = selectedPinId
                    mapState.hasFittedCamera = pins.isNotEmpty()
                    applyStyleAndPins(
                        map = map,
                        styleUri = styleUri,
                        pins = pins,
                        selectedPinId = selectedPinId,
                        primaryArgb = primaryArgb,
                        tertiaryArgb = tertiaryArgb,
                        surfaceLowestArgb = surfaceLowestArgb,
                        paddingPx = cameraPaddingPx,
                    )
                } else {
                    val pinsChanged = mapState.lastPins != pins
                    val selectionChanged = mapState.lastSelectedPinId != selectedPinId
                    val pinCountChanged = mapState.lastPinCount != pins.size || !mapState.hasFittedCamera

                    if (pinsChanged || selectionChanged) {
                        mapState.lastPins = pins
                        mapState.lastSelectedPinId = selectedPinId
                        updatePinsAndSelection(
                            map = map,
                            pins = pins,
                            selectedPinId = selectedPinId,
                            updateFilter = selectionChanged,
                        )
                    }

                    if (pinCountChanged && pins.isNotEmpty()) {
                        mapState.lastPinCount = pins.size
                        mapState.hasFittedCamera = true
                        fitCameraToPins(
                            map = map,
                            pins = pins,
                            paddingPx = cameraPaddingPx,
                            animate = true,
                        )
                    } else if (pins.isEmpty()) {
                        mapState.lastPinCount = 0
                        mapState.hasFittedCamera = false
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (hasLoadError) {
            MultiPinMapOfflineBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
            )
        }
    }
}

private fun applyStyleAndPins(
    map: MapLibreMap,
    styleUri: String,
    pins: List<MapPinUi>,
    selectedPinId: String?,
    primaryArgb: Int,
    tertiaryArgb: Int,
    surfaceLowestArgb: Int,
    paddingPx: Int,
) {
    val source = GeoJsonSource(PINS_SOURCE_ID, buildFeatureCollection(pins, selectedPinId))
    val unselectedLayer = CircleLayer(UNSELECTED_LAYER_ID, PINS_SOURCE_ID).withProperties(
        circleRadius(UNSELECTED_PIN_RADIUS),
        circleColor(primaryArgb),
        circleStrokeWidth(UNSELECTED_PIN_STROKE_WIDTH),
        circleStrokeColor(surfaceLowestArgb),
    )
    val selectedLayer = CircleLayer(SELECTED_LAYER_ID, PINS_SOURCE_ID)
        .withFilter(buildSelectedFilter(selectedPinId))
        .withProperties(
            circleRadius(SELECTED_PIN_RADIUS),
            circleColor(tertiaryArgb),
            circleStrokeWidth(SELECTED_PIN_STROKE_WIDTH),
            circleStrokeColor(surfaceLowestArgb),
        )

    map.setStyle(
        Style.Builder()
            .fromUri(styleUri)
            .withSource(source)
            .withLayer(unselectedLayer)
            .withLayer(selectedLayer),
    ) {
        fitCameraToPins(
            map = map,
            pins = pins,
            paddingPx = paddingPx,
            animate = false,
        )
    }
}

private fun updatePinsAndSelection(
    map: MapLibreMap,
    pins: List<MapPinUi>,
    selectedPinId: String?,
    updateFilter: Boolean,
) {
    map.getStyle { style ->
        val source = style.getSourceAs<GeoJsonSource>(PINS_SOURCE_ID)
        source?.setGeoJson(buildFeatureCollection(pins, selectedPinId))
        if (updateFilter) {
            val selectedLayer = style.getLayerAs<CircleLayer>(SELECTED_LAYER_ID)
            selectedLayer?.setFilter(buildSelectedFilter(selectedPinId))
        }
    }
}

private fun buildFeatureCollection(
    pins: List<MapPinUi>,
    selectedPinId: String?,
): FeatureCollection {
    val features = pins.map { pin ->
        Feature.fromGeometry(Point.fromLngLat(pin.longitude, pin.latitude)).apply {
            addStringProperty(PROP_ID, pin.id)
            addBooleanProperty(PROP_SELECTED, pin.id == selectedPinId)
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildSelectedFilter(selectedPinId: String?): Expression {
    return if (selectedPinId != null) {
        Expression.eq(Expression.get(PROP_ID), Expression.literal(selectedPinId))
    } else {
        Expression.literal(false)
    }
}

private fun fitCameraToPins(
    map: MapLibreMap,
    pins: List<MapPinUi>,
    paddingPx: Int,
    animate: Boolean,
) {
    if (pins.isEmpty()) return

    val fallbackUpdate = CameraUpdateFactory.newLatLngZoom(
        LatLng(pins.first().latitude, pins.first().longitude),
        SINGLE_PIN_ZOOM,
    )

    val cameraUpdate = if (pins.size == 1) {
        fallbackUpdate
    } else {
        val latLngs = pins.map { LatLng(it.latitude, it.longitude) }
        runCatching {
            val bounds = LatLngBounds.Builder()
                .includes(latLngs)
                .build()
            CameraUpdateFactory.newLatLngBounds(bounds, paddingPx)
        }.getOrElse { fallbackUpdate }
    }

    runCatching {
        if (animate) {
            map.animateCamera(cameraUpdate)
        } else {
            map.moveCamera(cameraUpdate)
        }
    }.onFailure {
        runCatching {
            if (animate) {
                map.animateCamera(fallbackUpdate)
            } else {
                map.moveCamera(fallbackUpdate)
            }
        }
    }
}

@Composable
private fun MultiPinMapOfflineBanner(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MultiPinMapOverlayShape,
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
