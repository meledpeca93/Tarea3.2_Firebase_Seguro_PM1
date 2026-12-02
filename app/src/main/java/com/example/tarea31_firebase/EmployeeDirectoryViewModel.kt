package com.example.tarea31_firebase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.google.firebase.messaging.FirebaseMessaging


internal enum class ConnectionStatus { CONNECTING, ONLINE, OFFLINE, UNAVAILABLE }

internal data class EditorState(
    val employee: Employee,
    val errors: Map<EmployeeField, String> = emptyMap(),
)

internal class EmployeeDirectoryViewModel : ViewModel() {
    var employees by mutableStateOf(emptyList<Employee>())
        private set
    var connection by mutableStateOf(ConnectionStatus.CONNECTING)
        private set
    var hasLoaded by mutableStateOf(false)
        private set
    var readError by mutableStateOf<String?>(null)
        private set
    var editor by mutableStateOf<EditorState?>(null)
        private set
    var writing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    private val auth = FirebaseAuth.getInstance()
    var uid by mutableStateOf<String?>(null)
        private set
    var authenticating by mutableStateOf(false)
        private set
    var authError by mutableStateOf<String?>(null)
        private set
    private var sessionGeneration = 0
    private var connectionTimeout: kotlinx.coroutines.Job? = null
    private val authListener = FirebaseAuth.AuthStateListener { syncSession(it.currentUser?.uid) }

    private val database = try {
        val options = FirebaseApp.getInstance().options
        val url = options.databaseUrl
            ?: "https://${requireNotNull(options.projectId)}-default-rtdb.firebaseio.com"
        FirebaseDatabase.getInstance(url)
    } catch (_: DatabaseException) {
        null
    } catch (_: IllegalStateException) {
        null
    }
    private val employeeRef = database?.getReference("empleados")
    private val connectionRef = database?.getReference(".info/connected")

    private val employeesListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            employees = snapshot.children.mapNotNull { it.toEmployee() }
                .sortedBy { it.fullName.searchable() }
            readError = null
            hasLoaded = true
        }

        override fun onCancelled(error: DatabaseError) {
            if (error.code == DatabaseError.PERMISSION_DENIED) employees = emptyList()
            readError = error.messageForUser("No se pudo cargar el directorio.")
        }
    }

    private val connectionListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (snapshot.value == true) {
                connection = ConnectionStatus.ONLINE
            } else if (connection != ConnectionStatus.CONNECTING) {
                connection = ConnectionStatus.OFFLINE
            }
        }

        override fun onCancelled(error: DatabaseError) {
            connection = ConnectionStatus.OFFLINE
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        syncSession(auth.currentUser?.uid)
    }

    private fun syncSession(nextUid: String?) {
        if (uid == nextUid) return
        sessionGeneration++
        employeeRef?.removeEventListener(employeesListener)
        connectionRef?.removeEventListener(connectionListener)
        connectionTimeout?.cancel()
        employees = emptyList()
        editor = null
        writing = false
        hasLoaded = false
        readError = null
        message = null
        connection = ConnectionStatus.CONNECTING
        uid = nextUid
        FirebaseCrashlytics.getInstance().setUserId(nextUid.orEmpty())
        if (nextUid == null) return

        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (auth.currentUser?.uid == nextUid) {
                database?.getReference("usuarios")
                    ?.child(nextUid)
                    ?.child("fcmToken")
                    ?.setValue(token)
            }
        }

        if (database == null) {
            connection = ConnectionStatus.UNAVAILABLE
            readError = "Revisa la configuración de Realtime Database en google-services.json."
        } else {
            connectionRef?.addValueEventListener(connectionListener)
            employeeRef?.addValueEventListener(employeesListener)
            connectionTimeout = viewModelScope.launch {
                delay(4_000)
                if (connection == ConnectionStatus.CONNECTING) connection = ConnectionStatus.OFFLINE
            }
        }
    }

    fun authenticate(email: String, password: String, register: Boolean) {
        if (authenticating || auth.currentUser != null) return
        authError = null
        authenticating = true
        val task = if (register) auth.createUserWithEmailAndPassword(email, password)
        else auth.signInWithEmailAndPassword(email, password)
        task.addOnCompleteListener {
            authenticating = false
            if (!it.isSuccessful) {
                authError = if (register) "No se pudo crear la cuenta. Revisa los datos y la conexión."
                else "No se pudo iniciar sesión. Revisa tus credenciales y la conexión."
            }
        }
    }

    fun clearAuthError() {
        authError = null
    }

    fun signOut() {
        auth.signOut()
        syncSession(null)
    }

    fun retryRead() {
        if (uid == null) return
        val ref = employeeRef ?: return
        readError = null
        ref.removeEventListener(employeesListener)
        ref.addValueEventListener(employeesListener)
    }

    fun openEditor(employee: Employee = Employee()) {
        if (uid != null && !writing) editor = EditorState(employee)
    }

    fun closeEditor() {
        editor = null
    }

    fun edit(field: EmployeeField, text: String) {
        val state = editor ?: return
        if (writing) return
        val errors = state.errors - field
        val error = if (field in state.errors) field.error(text) else null
        editor = state.copy(
            employee = state.employee.copy(fields = state.employee.fields + (field to text)),
            errors = if (error == null) errors else errors + (field to error),
        )
    }

    fun setWorkLocation(latitude: Double, longitude: Double) {
        val state = editor ?: return
        if (writing) return
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return

        editor = state.copy(
            employee = state.employee.copy(
                latitud = latitude,
                longitud = longitude,
            ),
        )
    }

    fun save() {
        val state = editor ?: return
        if (writing) return
        val employee = state.employee
        val errors = EmployeeField.entries.mapNotNull { field ->
            field.error(employee[field])?.let { field to it }
        }.toMap()
        editor = state.copy(errors = errors)
        if (errors.isNotEmpty()) {
            message = "Revisa los campos marcados antes de guardar."
            return
        }
        val ref = writableReference() ?: return
        val owner = uid ?: return
        val creating = employee.id.isEmpty()
        if (!creating && hasLoaded && employees.none { it.id == employee.id }) {
            message = "Este empleado ya no está en el directorio."
            return
        }

        if (creating) {
            val child = ref.push()
            val values = employee.copy(id = requireNotNull(child.key)).toDatabaseValues() + ("uid" to owner)
            child.setValue(values, writeResult("Empleado registrado.", "No se pudo registrar al empleado."))
        } else {
            val values = employee.toDatabaseValues()
            ref.child(employee.id).updateChildren(
                values,
                writeResult("Cambios guardados.", "No se pudieron guardar los cambios."),
            )
        }
    }

    fun delete() {
        val id = editor?.employee?.id?.takeIf { it.isNotEmpty() } ?: return
        if (writing) return
        val ref = writableReference() ?: return
        ref.child(id).removeValue(writeResult("Empleado eliminado.", "No se pudo eliminar al empleado."))
    }

    fun clearMessage(shown: String) {
        if (message == shown) message = null
    }

    private fun writableReference(): DatabaseReference? {
        if (uid == null || auth.currentUser?.uid != uid) return null
        if (connection == ConnectionStatus.ONLINE) return employeeRef
        message = when (connection) {
            ConnectionStatus.UNAVAILABLE -> "Configura Realtime Database para guardar cambios."
            ConnectionStatus.CONNECTING -> "Espera a que se establezca la conexión con Firebase."
            else -> "Sin conexión con Firebase. Comprueba tu conexión e inténtalo de nuevo."
        }
        return null
    }

    private fun writeResult(success: String, failure: String): DatabaseReference.CompletionListener {
        writing = true
        val generation = sessionGeneration
        return DatabaseReference.CompletionListener { error, _ ->
            if (generation != sessionGeneration) return@CompletionListener
            writing = false
            if (error == null) closeEditor()
            message = error?.messageForUser(failure) ?: success
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        employeeRef?.removeEventListener(employeesListener)
        connectionRef?.removeEventListener(connectionListener)
        super.onCleared()
    }
}

private fun DatabaseError.messageForUser(fallback: String): String = when (code) {
    DatabaseError.PERMISSION_DENIED -> "Firebase denegó la operación. Solo el dueño puede modificar o eliminar su registro."
    DatabaseError.DISCONNECTED, DatabaseError.NETWORK_ERROR, DatabaseError.UNAVAILABLE ->
        "Sin conexión con Firebase. Comprueba tu conexión e inténtalo de nuevo."
    else -> fallback
}
