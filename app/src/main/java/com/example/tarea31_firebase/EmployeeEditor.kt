package com.example.tarea31_firebase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.tarea31_firebase.ui.theme.Tarea31_FirebaseTheme
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EmployeeEditor(
    state: EditorState,
    connection: ConnectionStatus,
    writing: Boolean,
    onChange: (EmployeeField, String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onWorkLocation: ((Double, Double) -> Unit)? = null,
    onViewWorkLocation: (() -> Unit)? = null,
) {
    val employee = state.employee
    val creating = employee.id.isEmpty()
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    val fieldLocations = remember { EmployeeField.entries.associateWith { BringIntoViewRequester() } }
    val firstError = state.errors.keys.firstOrNull()

    BackHandler(onBack = onBack)
    LaunchedEffect(firstError) {
        if (firstError != null) fieldLocations.getValue(firstError).bringIntoView()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(if (creating) "Nuevo empleado" else "Editar ficha") },
                navigationIcon = {
                    IconButton(onClick = onBack) { DirectoryIcon(DirectorySymbol.BACK, "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
            )
        },
        bottomBar = {
            Surface(color = colors.surface) {
                Column(
                    Modifier.fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HorizontalDivider(color = colors.outlineVariant)
                    Button(
                        onClick = {
                            focus.clearFocus()
                            onSave()
                        },
                        enabled = !writing,
                        modifier = Modifier.widthIn(max = 704.dp).fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 12.dp)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(when {
                            writing -> "Procesando…"
                            creating -> "Registrar empleado"
                            else -> "Guardar cambios"
                        })
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 704.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
            ) {
                if (!creating) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EmployeeAvatar(employee, 56.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    employee.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    modifier = Modifier.semantics { heading() },
                                )
                                val role = employee[EmployeeField.ROLE]
                                if (role.isNotBlank()) {
                                    Text(
                                        role,
                                        color = colors.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                    ) {
                        Text(
                            "Completa los datos del empleado. Puedes agregar una ubicación de trabajo antes de guardar.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                val status = when {
                    writing && connection != ConnectionStatus.ONLINE ->
                        "Cambio pendiente. Se enviará cuando vuelva la conexión con Firebase."
                    writing -> "Esperando confirmación de Firebase…"
                    connection == ConnectionStatus.OFFLINE ->
                        "Sin conexión con Firebase. Puedes seguir editando la ficha."
                    connection == ConnectionStatus.UNAVAILABLE ->
                        "Configura Realtime Database para guardar esta ficha."
                    else -> null
                }
                if (status != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(12.dp),
                        color = if (connection == ConnectionStatus.ONLINE) colors.primaryContainer
                        else colors.secondaryContainer,
                        contentColor = if (connection == ConnectionStatus.ONLINE) colors.onPrimaryContainer
                        else colors.onSecondaryContainer,
                    ) {
                        Text(status, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                for ((title, fields) in editorSections) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        title,
                        modifier = Modifier.semantics { heading() },
                        color = colors.primary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (field in fields) {
                            EmployeeInput(
                                field = field,
                                text = employee[field],
                                error = state.errors[field],
                                enabled = !writing,
                                onChange = { onChange(field, it) },
                                onCalendar = {
                                    focus.clearFocus()
                                    showCalendar = true
                                },
                                modifier = Modifier.bringIntoViewRequester(fieldLocations.getValue(field)),
                            )
                        }
                    }
                }

                onWorkLocation?.let { applyLocation ->
                    Spacer(Modifier.height(24.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHigh,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "Ubicación de trabajo",
                                    modifier = Modifier.weight(1f).semantics { heading() },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (!creating && onViewWorkLocation != null &&
                                    employee.latitud != null && employee.longitud != null
                                ) {
                                    ScreenActionButton(
                                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                                        description = "Ver ubicación en el mapa",
                                        onClick = onViewWorkLocation,
                                        enabled = !writing,
                                    )
                                }
                            }
                            CurrentLocationButton(
                                label = "Usar ubicación actual",
                                explanation = "Puedes usar tu ubicación como lugar de trabajo.",
                                enabled = !writing,
                                onLocation = { location, _ ->
                                    applyLocation(location.latitude, location.longitude)
                                },
                            )
                            if (employee.latitud != null && employee.longitud != null) {
                                Text(
                                    String.format(java.util.Locale.ROOT, "%.5f, %.5f", employee.latitud, employee.longitud),
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                if (!creating) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = colors.outlineVariant)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "ID de empleado",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    SelectionContainer {
                        Text(employee.id, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        enabled = !writing,
                        onClick = {
                            focus.clearFocus()
                            showDeleteDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (writing) colors.outlineVariant else colors.error),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Text("Eliminar empleado", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("¿Eliminar empleado?") },
            text = { Text("La ficha de ${employee.fullName} se eliminará del directorio de forma permanente.") },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError,
                    ),
                ) {
                    Text("Eliminar")
                }
            },
        )
    }

    if (showCalendar) {
        val selected = parseStartDate(employee[EmployeeField.START_DATE].trim())
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = selected?.time?.takeIf {
                it in pickerMinDate..pickerMaxDate
            },
        )
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) { Text("Cancelar") }
            },
            confirmButton = {
                TextButton(
                    enabled = picker.selectedDateMillis != null,
                    onClick = {
                        picker.selectedDateMillis?.let {
                            onChange(EmployeeField.START_DATE, formatStartDate(Date(it)))
                        }
                        showCalendar = false
                    },
                ) { Text("Aceptar") }
            },
        ) {
            DatePicker(
                state = picker,
                title = {
                    Text("Fecha de ingreso", Modifier.padding(start = 24.dp, top = 20.dp))
                },
                showModeToggle = false,
            )
        }
    }
}

private val pickerMinDate = requireNotNull(parseStartDate("1900-01-01")).time
private val pickerMaxDate = requireNotNull(parseStartDate("2100-12-31")).time

private val editorSections = listOf(
    "Identidad" to listOf(EmployeeField.NAME, EmployeeField.LAST_NAME),
    "Información laboral" to listOf(
        EmployeeField.ROLE, EmployeeField.DEPARTMENT, EmployeeField.SALARY, EmployeeField.START_DATE,
    ),
    "Contacto" to listOf(EmployeeField.EMAIL, EmployeeField.PHONE),
)

@Composable
private fun EmployeeInput(
    field: EmployeeField,
    text: String,
    error: String?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = when (field) {
        EmployeeField.EMAIL -> KeyboardType.Email
        EmployeeField.PHONE -> KeyboardType.Phone
        EmployeeField.SALARY -> KeyboardType.Decimal
        else -> KeyboardType.Text
    }
    val hint = when (field) {
        EmployeeField.START_DATE -> "DD/MM/AAAA"
        EmployeeField.SALARY -> "Ej. 15000,50"
        else -> null
    }

    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(field.label) },
        placeholder = hint?.let { { Text(it) } },
        supportingText = error?.let { { Text(it) } },
        trailingIcon = if (field == EmployeeField.START_DATE) {
            {
                IconButton(onClick = onCalendar, enabled = enabled) {
                    DirectoryIcon(DirectorySymbol.CALENDAR, "Abrir calendario")
                }
            }
        } else null,
        singleLine = true,
        isError = error != null,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Words
            else KeyboardCapitalization.None,
            keyboardType = keyboard,
            imeAction = if (field == EmployeeField.PHONE) ImeAction.Done else ImeAction.Next,
        ),
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 790)
@Composable
private fun EditorPreview() {
    Tarea31_FirebaseTheme {
        EmployeeEditor(
            state = EditorState(Employee()),
            connection = ConnectionStatus.ONLINE,
            writing = false,
            onChange = { _, _ -> },
            onBack = {},
            onSave = {},
            onDelete = {},
        )
    }
}
