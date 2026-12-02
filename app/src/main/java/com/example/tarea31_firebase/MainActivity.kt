package com.example.tarea31_firebase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.tarea31_firebase.ui.theme.Tarea31_FirebaseTheme


import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat


class MainActivity : ComponentActivity() {
    private val directory by viewModels<EmployeeDirectoryViewModel>()
    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        EmployeeMessagingService.createNotificationChannel(this)

        setContent {
            Tarea31_FirebaseTheme {
                val uid = directory.uid
                var welcomeDismissed by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(uid, welcomeDismissed) {
                    if (
                        welcomeDismissed && uid != null &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                if (!welcomeDismissed || uid == null) {
                    val darkTheme = isSystemInDarkTheme()
                    SideEffect {
                        WindowCompat.getInsetsController(window, window.decorView)
                            .isAppearanceLightStatusBars = welcomeDismissed && !darkTheme
                    }
                }

                if (!welcomeDismissed) {
                    WelcomeScreen(onContinue = { welcomeDismissed = true })
                } else if (uid == null) {
                    AuthScreen(
                        busy = directory.authenticating,
                        error = directory.authError,
                        onSubmit = directory::authenticate,
                        onEdit = directory::clearAuthError,
                    )
                } else {
                    key(uid) {
                        DirectoryContent(onSignOut = {
                            directory.signOut()
                            welcomeDismissed = false
                        })
                    }
                }
            }
        }
    }

    @Composable
    private fun DirectoryContent(onSignOut: () -> Unit) {
        val darkTheme = isSystemInDarkTheme()
        val editor = directory.editor
        val message = directory.message
        val snackbar = remember { SnackbarHostState() }
        var query by rememberSaveable { mutableStateOf("") }
        var showMap by rememberSaveable { mutableStateOf(false) }

        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightStatusBars = (showMap || editor != null) && !darkTheme
        }
        LaunchedEffect(message) {
            if (message != null) {
                snackbar.showSnackbar(message, withDismissAction = true)
                directory.clearMessage(message)
            }
        }

        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                if (showMap) {
                    EmployeeMapScreen(
                        onBack = { showMap = false },
                        employee = editor?.employee,
                        employees = directory.employees,
                        onOpenEmployee = { selected ->
                            if (editor == null) directory.openEditor(selected)
                            showMap = false
                        },
                    )
                } else if (editor == null) {
                    EmployeeDirectory(
                        employees = directory.employees,
                        connection = directory.connection,
                        hasLoaded = directory.hasLoaded,
                        readError = directory.readError,
                        writing = directory.writing,
                        query = query,
                        onQueryChange = { query = it },
                        onNew = { directory.openEditor() },
                        onOpen = directory::openEditor,
                        onRetry = directory::retryRead,
                        onSignOut = onSignOut,
                            onOpenMap = { showMap = true },
                    )
                } else {
                    EmployeeEditor(
                        state = editor,
                        connection = directory.connection,
                        writing = directory.writing,
                        onChange = directory::edit,
                        onBack = directory::closeEditor,
                        onSave = directory::save,
                        onDelete = directory::delete,
                        onWorkLocation = directory::setWorkLocation,
                        onViewWorkLocation = { showMap = true },
                    )
                }
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 80.dp),
                )
            }
        }
    }
}
