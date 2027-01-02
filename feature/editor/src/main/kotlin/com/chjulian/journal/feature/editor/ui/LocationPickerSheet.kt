package com.chjulian.journal.feature.editor.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.designsystem.component.MapLibreLocationView
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.resources.R as StringsR
import java.util.Locale

private const val DEFAULT_LAT = 19.4326
private const val DEFAULT_LON = -99.1332

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LocationPickerSheet(
    initialLocation: LocationSnapshot?,
    isLoadingLocation: Boolean,
    onFetchCurrentLocation: () -> Unit,
    onSaveLocation: (LocationSnapshot) -> Unit,
    onClearLocation: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedLat by remember { mutableDoubleStateOf(initialLocation?.latitude ?: DEFAULT_LAT) }
    var selectedLon by remember { mutableDoubleStateOf(initialLocation?.longitude ?: DEFAULT_LON) }
    var placeName by remember { mutableStateOf(initialLocation?.placeName.orEmpty()) }
    var hasPinned by remember { mutableStateOf(initialLocation != null) }
    var hasRequestedOnce by remember { mutableStateOf(false) }
    var showDeniedHint by remember { mutableStateOf(false) }
    var hasAnyLocationPermission by remember {
        mutableStateOf(
            context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION),
        )
    }

    LaunchedEffect(initialLocation) {
        if (initialLocation != null) {
            selectedLat = initialLocation.latitude
            selectedLon = initialLocation.longitude
            placeName = initialLocation.placeName
            hasPinned = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                    context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                hasAnyLocationPermission = grantedNow
                if (grantedNow) showDeniedHint = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissions = remember {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasRequestedOnce = true
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasAnyLocationPermission = granted
        if (granted) {
            showDeniedHint = false
            onFetchCurrentLocation()
        } else {
            showDeniedHint = true
        }
    }

    val isPermanentlyDenied = showDeniedHint &&
        hasRequestedOnce &&
        !hasAnyLocationPermission &&
        !context.shouldShowRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
        !context.shouldShowRationale(Manifest.permission.ACCESS_COARSE_LOCATION)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.editor_location_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            MapLibreLocationView(
                latitude = selectedLat,
                longitude = selectedLon,
                placeName = placeName,
                onMapTap = { lat, lon ->
                    selectedLat = lat
                    selectedLon = lon
                    hasPinned = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            )
            LocationStatusRow(
                hasPinned = hasPinned,
                latitude = selectedLat,
                longitude = selectedLon,
                isLoading = isLoadingLocation,
                onUseCurrentLocation = {
                    if (hasAnyLocationPermission) {
                        showDeniedHint = false
                        onFetchCurrentLocation()
                    } else {
                        permissionLauncher.launch(locationPermissions)
                    }
                },
            )
            if (showDeniedHint && !hasAnyLocationPermission) {
                LocationPermissionHint(
                    isPermanentlyDenied = isPermanentlyDenied,
                    onRequestAgain = { permissionLauncher.launch(locationPermissions) },
                    onOpenSettings = context::openAppSettings,
                )
            }
            OutlinedTextField(
                value = placeName,
                onValueChange = { placeName = it },
                singleLine = true,
                label = { Text(stringResource(StringsR.string.editor_location_place_label)) },
                placeholder = { Text(stringResource(StringsR.string.editor_location_place_placeholder)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Place, contentDescription = null)
                },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
            LocationActionsRow(
                hasExistingLocation = initialLocation != null,
                onRemove = onClearLocation,
                onSave = {
                    val resolvedLabel = placeName.trim().ifBlank {
                        formatCoordinates(selectedLat, selectedLon)
                    }
                    onSaveLocation(
                        LocationSnapshot(
                            latitude = selectedLat,
                            longitude = selectedLon,
                            placeName = resolvedLabel,
                        ),
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LocationStatusRow(
    hasPinned: Boolean,
    latitude: Double,
    longitude: Double,
    isLoading: Boolean,
    onUseCurrentLocation: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (hasPinned) {
                formatCoordinates(latitude, longitude)
            } else {
                stringResource(StringsR.string.editor_location_tap_hint)
            },
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onUseCurrentLocation,
            enabled = !isLoading,
        ) {
            if (isLoading) {
                LoadingIndicator(modifier = Modifier.size(18.dp))
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(StringsR.string.editor_location_use_current))
        }
    }
}

@Composable
private fun LocationPermissionHint(
    isPermanentlyDenied: Boolean,
    onRequestAgain: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (isPermanentlyDenied) {
                stringResource(StringsR.string.editor_location_permission_denied_permanent)
            } else {
                stringResource(StringsR.string.editor_location_permission_denied_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = if (isPermanentlyDenied) onOpenSettings else onRequestAgain) {
            Text(
                if (isPermanentlyDenied) {
                    stringResource(StringsR.string.editor_permission_settings_short)
                } else {
                    stringResource(StringsR.string.editor_permission_allow)
                },
            )
        }
    }
}

@Composable
private fun LocationActionsRow(
    hasExistingLocation: Boolean,
    onRemove: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasExistingLocation) {
            TextButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(StringsR.string.editor_action_remove))
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }
        Button(onClick = onSave) {
            Text(stringResource(StringsR.string.editor_location_save))
        }
    }
}

private fun formatCoordinates(lat: Double, lon: Double): String =
    String.format(Locale.US, "%.4f, %.4f", lat, lon)
