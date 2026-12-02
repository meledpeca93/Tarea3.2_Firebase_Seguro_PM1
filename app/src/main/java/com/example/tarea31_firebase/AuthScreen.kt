package com.example.tarea31_firebase

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
internal fun AuthScreen(
    busy: Boolean,
    error: String?,
    onSubmit: (String, String, Boolean) -> Unit,
    onEdit: () -> Unit,
) {
    var register by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val title = if (register) "Crear cuenta" else "Iniciar sesión"

    fun clearErrors() {
        formError = null
        onEdit()
    }

    fun submit() {
        if (busy) return
        val address = email.trim()
        formError = when {
            !Patterns.EMAIL_ADDRESS.matcher(address).matches() ->
                "Escribe un correo válido."
            password.isEmpty() -> "Escribe tu contraseña."
            register && password.length < 6 ->
                "La contraseña debe tener al menos seis caracteres."
            else -> null
        }
        if (formError == null) {
            focus.clearFocus()
            onSubmit(address, password, register)
        }
    }

    Surface {
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 460.dp).fillMaxSize().padding(horizontal = 24.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Column(
                            Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(if (register) Icons.Filled.Person else Icons.Filled.Lock, contentDescription = null)
                            Text(title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                if (register) "Crea tu cuenta para acceder al directorio."
                                else "Accede al directorio y al mapa de empleados.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Text("Correo electrónico", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; clearErrors() },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Correo electrónico"
                        },
                        enabled = !busy,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("usuario@ejemplo.com") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
                    )
                    Text("Contraseña", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; clearErrors() },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Contraseña"
                        },
                        enabled = !busy,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(if (register) "Mínimo 6 caracteres" else "Escribe tu contraseña") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    (formError ?: error)?.let {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(it, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                Column(
                    Modifier.padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            submit()
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(if (busy) "Conectando…" else title)
                    }
                    OutlinedButton(
                        onClick = {
                            register = !register
                            password = ""
                            clearErrors()
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(if (register) "Ya tengo una cuenta" else "Crear una cuenta")
                    }
                }
            }
        }
    }
}

@Composable
internal fun WelcomeScreen(onContinue: () -> Unit) {
    val gold = Color(0xFFFFDB84)
    val cream = Color(0xFFF8F9EF)

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF061D19), Color(0xFF124638), Color(0xFF092B24)),
            ),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val road = Color(0xFF92C3AA).copy(alpha = 0.19f)
            repeat(6) { index ->
                val offset = index * size.width * 0.13f
                val path = Path().apply {
                    moveTo(-size.width * 0.24f + offset, -size.height * 0.05f)
                    cubicTo(
                        size.width * 0.46f + offset, size.height * 0.12f,
                        -size.width * 0.42f + offset, size.height * 0.36f,
                        size.width * 0.22f + offset, size.height * 0.56f,
                    )
                    cubicTo(
                        size.width * 0.86f + offset, size.height * 0.76f,
                        -size.width * 0.11f + offset, size.height * 0.87f,
                        size.width * 0.64f + offset, size.height * 1.04f,
                    )
                }
                drawPath(path, road, style = Stroke(width = 1.dp.toPx()))
            }

            val route = Path().apply {
                moveTo(size.width * 0.79f, size.height * 0.03f)
                cubicTo(
                    size.width * 0.96f, size.height * 0.3f,
                    size.width * 0.62f, size.height * 0.56f,
                    size.width * 0.92f, size.height * 0.73f,
                )
            }
            drawPath(route, gold.copy(alpha = 0.36f), style = Stroke(width = 2.dp.toPx()))
            drawCircle(
                color = gold.copy(alpha = 0.65f),
                radius = 4.dp.toPx(),
                center = Offset(size.width * 0.92f, size.height * 0.73f),
            )
        }

        Column(
            modifier = Modifier.safeDrawingPadding().widthIn(max = 560.dp).fillMaxSize()
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                        .align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_uth),
                        contentDescription = "Universidad Tecnológica de Honduras",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.66f).padding(10.dp),
                    )
                }

                Spacer(Modifier.height(28.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Place,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = gold,
                    )
                    Text("Directorio y sucursales", color = gold, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Mapa de\nempleados",
                    color = cream,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.displayMedium,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Consulta las fichas y ubica los lugares de trabajo en el mapa.",
                    color = Color(0xFFD2E7DB),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = gold,
                    contentColor = Color(0xFF112F27),
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Continuar", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
