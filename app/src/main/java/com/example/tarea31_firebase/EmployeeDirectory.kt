package com.example.tarea31_firebase

import android.content.pm.ApplicationInfo
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tarea31_firebase.ui.theme.HeaderCream
import com.example.tarea31_firebase.ui.theme.HeaderMint
import com.example.tarea31_firebase.ui.theme.HeaderPine
import com.example.tarea31_firebase.ui.theme.Tarea31_FirebaseTheme
import com.google.firebase.crashlytics.FirebaseCrashlytics

@Composable
private fun CrashlyticsTestDialog(onDismiss: () -> Unit) {
    var recorded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Probar Crashlytics") },
        text = {
            Column {
                Text("El fallo de prueba cerrará la app. Vuelve a abrirla para enviar el reporte.")
                TextButton(
                    onClick = {
                        val crashlytics = FirebaseCrashlytics.getInstance()
                        crashlytics.log("Prueba manual de error no fatal")
                        crashlytics.recordException(IllegalStateException("Error no fatal de prueba"))
                        recorded = true
                    },
                    enabled = !recorded,
                ) {
                    Text(if (recorded) "Error no fatal registrado" else "Registrar error no fatal")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                FirebaseCrashlytics.getInstance().log("Prueba manual de fallo fatal")
                throw IllegalStateException("Fallo fatal de prueba")
            }) {
                Text("Provocar fallo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
    )
}

@Composable
internal fun EmployeeDirectory(
    employees: List<Employee>,
    connection: ConnectionStatus,
    hasLoaded: Boolean,
    readError: String?,
    writing: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onNew: () -> Unit,
    onOpen: (Employee) -> Unit,
    onRetry: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
) {
    val visible = remember(employees, query) { employees.matching(query) }
    val focus = LocalFocusManager.current
    val appFlags = LocalContext.current.applicationInfo.flags
    val showCrashlyticsTest = onSignOut != null && (appFlags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    var showCrashlyticsDialog by remember { mutableStateOf(false) }

    if (showCrashlyticsTest && showCrashlyticsDialog) {
        CrashlyticsTestDialog(onDismiss = { showCrashlyticsDialog = false })
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
        floatingActionButton = {
            if (!writing) {
                ExtendedFloatingActionButton(
                    onClick = {
                        focus.clearFocus()
                        onNew()
                    },
                    icon = { DirectoryIcon(DirectorySymbol.PLUS) },
                    text = { Text("Nuevo empleado") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val compact = maxHeight < 470.dp
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DirectoryHeader(connection, compact)
                if (onOpenMap != null || onSignOut != null || showCrashlyticsTest) {
                    Row(
                        modifier = Modifier.widthIn(max = 704.dp).fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    ) {
                        if (onOpenMap != null) {
                            ScreenActionButton(
                                icon = Icons.Filled.Place,
                                description = "Mapa de empleados",
                                onClick = onOpenMap,
                                enabled = !writing,
                                primary = true,
                            )
                        }
                        if (showCrashlyticsTest) {
                            ScreenActionButton(
                                icon = Icons.Filled.Warning,
                                description = "Probar Crashlytics",
                                onClick = { showCrashlyticsDialog = true },
                                enabled = !writing,
                            )
                        }
                        if (onSignOut != null) {
                            ScreenActionButton(
                                icon = Icons.AutoMirrored.Filled.ExitToApp,
                                description = "Cerrar sesión",
                                onClick = onSignOut,
                                enabled = !writing,
                            )
                        }
                    }
                }

                Column(
                    Modifier
                        .widthIn(max = 704.dp)
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 16.dp else 22.dp)
                        .padding(top = if (compact) 8.dp else 16.dp)
                        .weight(1f),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar por nombre o departamento") },
                        leadingIcon = { DirectoryIcon(DirectorySymbol.SEARCH) },
                        trailingIcon = if (query.isEmpty()) null else {
                            {
                                IconButton(onClick = { onQueryChange("") }) {
                                    DirectoryIcon(DirectorySymbol.CLOSE, "Borrar búsqueda")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )

                    Spacer(Modifier.height(if (compact) 8.dp else 18.dp))
                    if (writing) {
                        Text(
                            if (connection == ConnectionStatus.ONLINE) "Guardando cambios…"
                            else "Cambio pendiente de conexión con Firebase.",
                            modifier = Modifier.padding(bottom = 6.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (visible.isNotEmpty() || (hasLoaded && readError == null)) {
                        Text(
                            text = if (query.isNotBlank()) {
                                if (visible.size == 1) "1 resultado" else "${visible.size} resultados"
                            } else {
                                if (employees.size == 1) "1 empleado" else "${employees.size} empleados"
                            },
                            modifier = Modifier.padding(bottom = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    when {
                        visible.isNotEmpty() -> {
                            if (readError != null) {
                                Text(
                                    readError,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            EmployeeRecyclerView(visible, !writing) { employee ->
                                focus.clearFocus()
                                onOpen(employee)
                            }
                        }
                        readError != null -> DirectoryState(
                            title = "No se pudo cargar el directorio",
                            description = readError,
                            compact = compact,
                            action = if (connection == ConnectionStatus.UNAVAILABLE) null
                            else "Reintentar" to onRetry,
                        )
                        !hasLoaded && connection == ConnectionStatus.OFFLINE -> DirectoryState(
                            title = "Sin conexión con Firebase",
                            description = "Comprueba tu conexión a internet y la configuración de Realtime Database.",
                            compact = compact,
                        )
                        !hasLoaded -> DirectoryState(
                            title = "Cargando empleados…",
                            compact = compact,
                            loading = true,
                        )
                        query.isNotBlank() -> DirectoryState(
                            title = "Sin resultados",
                            description = "Prueba con otro nombre o departamento.",
                            compact = compact,
                            action = "Borrar búsqueda" to { onQueryChange("") },
                        )
                        else -> DirectoryState(
                            title = "Tu directorio está vacío",
                            description = "Crea la primera ficha con «Nuevo empleado».",
                            compact = compact,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryHeader(connection: ConnectionStatus, compact: Boolean) {
    Box(
        Modifier.fillMaxWidth().background(HeaderPine)
            .statusBarsPadding().clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (!compact) {
            Canvas(
                Modifier.matchParentSize(),
            ) {
                val width = 142.dp.toPx()
                val height = 110.dp.toPx()
                val edge = size.width - width * 0.64f
                val ink = HeaderMint.copy(alpha = 0.25f)
                rotate(-17f, Offset(edge + width / 2f, size.height / 2f)) {
                    for (index in 0..2) {
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(edge + 14.dp.toPx() * index, 22.dp.toPx() + 28.dp.toPx() * index),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(21.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }
        }

        Column(
            Modifier
                .widthIn(max = 704.dp)
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 16.dp else 22.dp,
                    vertical = if (compact) 10.dp else 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp),
        ) {
            Text(
                text = if (compact) "Directorio de empleados" else "Directorio\nde empleados",
                style = if (compact) MaterialTheme.typography.headlineSmall
                else MaterialTheme.typography.displayMedium,
                color = HeaderCream,
                modifier = Modifier.semantics { heading() },
            )
            val status = when (connection) {
                ConnectionStatus.ONLINE -> "Firebase conectado"
                ConnectionStatus.CONNECTING -> "Conectando con Firebase…"
                ConnectionStatus.OFFLINE -> "Sin conexión con Firebase"
                ConnectionStatus.UNAVAILABLE -> "Firebase sin configurar"
            }
            val dot = when (connection) {
                ConnectionStatus.ONLINE -> Color(0xFFA0E8BB)
                ConnectionStatus.CONNECTING -> HeaderMint
                else -> Color(0xFFFFCB8E)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Box(Modifier.size(7.dp).background(dot, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(status, style = MaterialTheme.typography.labelMedium, color = HeaderMint)
            }
        }
    }
}

@Composable
private fun DirectoryState(
    title: String,
    compact: Boolean,
    description: String? = null,
    action: Pair<String, () -> Unit>? = null,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = if (compact) 12.dp else 24.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else if (!compact) {
                EmployeeAvatar(null, 44.dp)
                Spacer(Modifier.height(2.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            if (action != null) TextButton(onClick = action.second) { Text(action.first) }
        }
    }
}

@Composable
private fun EmployeeRecyclerView(
    employees: List<Employee>,
    enabled: Boolean,
    onOpen: (Employee) -> Unit,
) {
    val parent = rememberCompositionContext()
    val currentOpen = rememberUpdatedState(onOpen)
    val currentEnabled = rememberUpdatedState(enabled)
    val list = remember(parent) {
        EmployeeListAdapter(parent, { currentEnabled.value }) { currentOpen.value(it) }
    }
    val bottomPadding = with(LocalDensity.current) { 88.dp.roundToPx() }

    AndroidView(
        factory = { context ->
            RecyclerView(context).apply {
                layoutManager = LinearLayoutManager(context)
                adapter = list
                clipToPadding = false
            }
        },
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        onReset = null,
        onRelease = { it.adapter = null },
        update = { view ->
            view.setPadding(0, 0, 0, bottomPadding)
            list.submitList(employees)
        },
    )
}

private class EmployeeListAdapter(
    private val rowComposition: CompositionContext,
    private val enabled: () -> Boolean,
    private val onOpen: (Employee) -> Unit,
) : ListAdapter<Employee, EmployeeListAdapter.Holder>(EmployeeDiff) {
    override fun onCreateViewHolder(parentView: ViewGroup, viewType: Int): Holder {
        val view = ComposeView(parentView.context).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setParentCompositionContext(rowComposition)
        }
        return Holder(view, enabled, onOpen)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.employee = getItem(position)
    }

    class Holder(
        view: ComposeView,
        enabled: () -> Boolean,
        onOpen: (Employee) -> Unit,
    ) : RecyclerView.ViewHolder(view) {
        var employee by mutableStateOf<Employee?>(null)

        init {
            view.setContent {
                employee?.let { record ->
                    EmployeeRow(record, enabled()) { onOpen(record) }
                }
            }
        }
    }

    private object EmployeeDiff : DiffUtil.ItemCallback<Employee>() {
        override fun areItemsTheSame(oldItem: Employee, newItem: Employee): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Employee, newItem: Employee): Boolean =
            oldItem == newItem
    }
}

@Composable
private fun EmployeeRow(employee: Employee, enabled: Boolean, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EmployeeAvatar(employee)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    employee.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    employee[EmployeeField.ROLE].ifBlank { "Puesto sin registrar" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val department = employee[EmployeeField.DEPARTMENT]
                if (department.isNotBlank()) {
                    Text(
                        department,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            DirectoryIcon(DirectorySymbol.NEXT, tint = colors.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 790)
@Composable
private fun DirectoryPreview() {
    val samples = listOf(
        Employee("1", mapOf(
            EmployeeField.NAME to "Lucía", EmployeeField.LAST_NAME to "Méndez",
            EmployeeField.ROLE to "Analista financiera", EmployeeField.DEPARTMENT to "Finanzas",
        )),
        Employee("2", mapOf(
            EmployeeField.NAME to "Mateo", EmployeeField.LAST_NAME to "Ortiz",
            EmployeeField.ROLE to "Coordinador de operaciones", EmployeeField.DEPARTMENT to "Operaciones",
        )),
        Employee("3", mapOf(
            EmployeeField.NAME to "Valeria", EmployeeField.LAST_NAME to "Reyes",
            EmployeeField.ROLE to "Diseñadora de producto", EmployeeField.DEPARTMENT to "Diseño",
        )),
    )
    Tarea31_FirebaseTheme {
        EmployeeDirectory(
            samples, ConnectionStatus.ONLINE, true, null, false, "",
            onQueryChange = {}, onNew = {}, onOpen = {}, onRetry = {},
        )
    }
}
