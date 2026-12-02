package com.example.tarea31_firebase

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.MarkerState
import androidx.compose.runtime.key
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
internal fun EmployeeMapScreen(
    onBack: () -> Unit,
    employee: Employee?,
    employees: List<Employee>,
    onOpenEmployee: (Employee) -> Unit,
) {
    val visibleEmployees = if (employee == null) employees else listOf(employee)
    var selectedId by remember(employee?.id) { mutableStateOf(employee?.id) }
    var deviceLocation by remember { mutableStateOf<Location?>(null) }
    var preciseLocation by remember { mutableStateOf(false) }
    val selected = visibleEmployees.firstOrNull { it.id == selectedId }
    val distance = remember(deviceLocation, selected?.latitud, selected?.longitud) {
        formatDistance(deviceLocation, selected?.latitud, selected?.longitud)
    }
    val latitude = employee?.latitud
    val longitude = employee?.longitud
    val workLocation = if (latitude != null && longitude != null) {
        LatLng(latitude, longitude)
    } else {
        null
    }
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            workLocation ?: LatLng(15.5042, -88.0250),
            if (workLocation != null) 16f else 12f,
        )
    }

    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScreenActionButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = if (employee != null) "Volver a la ficha" else "Volver al directorio",
                onClick = onBack,
            )
            Text(
                text = employee?.fullName ?: "Mapa de empleados",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CurrentLocationButton(
            label = "Calcular Distancia",
            showLabel = true,
            explanation = "Centra el mapa y calcula la distancia al empleado seleccionado.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            onLocation = { location, precise ->
                deviceLocation = location
                preciseLocation = precise
                camera.position = CameraPosition.fromLatLngZoom(
                    LatLng(location.latitude, location.longitude),
                    if (precise) 16f else 13f,
                )
            },
        )
        if (selected != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(selected.fullName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when {
                            distance == null -> "Pulsa Calcular Distancia para obtener el resultado."
                            preciseLocation -> "$distance en línea recta"
                            else -> "$distance en línea recta · ubicación aproximada"
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        GoogleMap(
            modifier = Modifier.fillMaxWidth().weight(1f),
            cameraPositionState = camera,
        ) {
            for (item in visibleEmployees) {
                val lat = item.latitud ?: continue
                val lng = item.longitud ?: continue
                if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue
                val position = LatLng(lat, lng)

                key(item.id) {
                    Marker(
                        state = remember(position) { MarkerState(position = position) },
                        title = item.fullName,
                        snippet = item[EmployeeField.ROLE],
                        onClick = {
                            selectedId = item.id
                            false
                        },
                        onInfoWindowClick = { onOpenEmployee(item) },
                    )
                }
            }
        }
    }
}

private fun formatDistance(origin: Location?, latitude: Double?, longitude: Double?): String? {
    if (origin == null || latitude == null || longitude == null) return null
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null

    val result = FloatArray(1)
    Location.distanceBetween(origin.latitude, origin.longitude, latitude, longitude, result)
    val meters = result[0].roundToInt()
    if (meters < 1_000) return "${NumberFormat.getIntegerInstance().format(meters)} m"

    val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
    return "${formatter.format(result[0] / 1_000.0)} km"
}

@Composable
internal fun CurrentLocationButton(
    label: String,
    explanation: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = false,
    onLocation: (Location, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val client = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
    var request by remember { mutableStateOf<CancellationTokenSource?>(null) }
    var status by remember { mutableStateOf(explanation) }

    DisposableEffect(Unit) {
        onDispose { request?.cancel() }
    }

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun requestLocation() {
        val precise = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!precise && !hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            status = "Permiso denegado. Puedes habilitarlo en Ajustes."
            return
        }
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
            status = "Activa la ubicación del dispositivo y vuelve a intentarlo."
            return
        }

        val source = CancellationTokenSource()
        request = source
        status = "Buscando ubicación…"
        val options = CurrentLocationRequest.Builder()
            .setPriority(if (precise) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setDurationMillis(10_000)
            .build()

        try {
            client.getCurrentLocation(options, source.token).addOnCompleteListener { result ->
                if (source.token.isCancellationRequested) return@addOnCompleteListener
                request = null
                val location = if (result.isSuccessful) result.result else null
                if (location == null) {
                    status = "No se pudo obtener tu ubicación. Vuelve a intentarlo."
                    return@addOnCompleteListener
                }
                onLocation(location, precise)
                status = if (precise) "Ubicación obtenida." else "Ubicación aproximada obtenida."
            }
        } catch (_: SecurityException) {
            request = null
            status = "El permiso de ubicación ya no está disponible."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { requestLocation() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val canRequest = enabled && request == null
        val onClick = {
            if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
            ) {
                requestLocation()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }
        }
        if (showLabel) {
            Button(onClick = onClick, enabled = canRequest) {
                Text(label)
            }
        } else {
            ScreenActionButton(
                icon = Icons.Filled.LocationOn,
                description = label,
                primary = true,
                enabled = canRequest,
                onClick = onClick,
            )
        }
        Text(
            text = status,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
