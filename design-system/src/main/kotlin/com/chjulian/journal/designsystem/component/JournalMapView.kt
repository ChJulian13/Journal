package com.chjulian.journal.designsystem.component

import android.content.Context
import android.view.MotionEvent
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * [MapView] subclass that requests parent Compose containers (LazyColumn, verticalScroll,
 * ModalBottomSheet) not to intercept touch streams while the user interacts with the map,
 * enabling smooth pan, pinch-zoom, double-tap zoom, and rotate gestures.
 */
internal class JournalMapView(
    context: Context,
    options: MapLibreMapOptions,
) : MapView(context, options) {
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_MOVE,
            -> parent?.requestDisallowInterceptTouchEvent(true)

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * Creates a [JournalMapView] backed by a `TextureView` (`textureMode(true)`) so it renders
 * inside the hardware `RenderNode` tree. This enables Compose `RenderEffect` top blur,
 * rounded-corner clipping, and eliminates `SurfaceView` blanking during stretch overscroll.
 */
internal fun createJournalMapView(
    context: Context,
    foregroundLoadColor: Int,
): JournalMapView {
    MapLibre.getInstance(context.applicationContext)
    val options = MapLibreMapOptions.createFromAttributes(context)
        .textureMode(true)
        .foregroundLoadColor(foregroundLoadColor)
        .scrollGesturesEnabled(true)
        .horizontalScrollGesturesEnabled(true)
        .zoomGesturesEnabled(true)
        .doubleTapGesturesEnabled(true)
        .quickZoomGesturesEnabled(true)
        .rotateGesturesEnabled(true)
        .tiltGesturesEnabled(false)
        .attributionEnabled(true)
        .logoEnabled(true)
    return JournalMapView(context, options).apply {
        onCreate(null)
    }
}

internal fun MapLibreMap.configureInteractiveUiSettings() {
    uiSettings.apply {
        isAttributionEnabled = true
        isLogoEnabled = true
        isScrollGesturesEnabled = true
        isHorizontalScrollGesturesEnabled = true
        isZoomGesturesEnabled = true
        isDoubleTapGesturesEnabled = true
        isQuickZoomGesturesEnabled = true
        isRotateGesturesEnabled = true
        isTiltGesturesEnabled = false
    }
}
