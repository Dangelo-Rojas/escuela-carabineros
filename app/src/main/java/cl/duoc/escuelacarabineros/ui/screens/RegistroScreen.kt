package cl.duoc.escuelacarabineros.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.escuelacarabineros.model.PreguntasSeguridad
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.ui.components.BotonPrincipal
import cl.duoc.escuelacarabineros.ui.components.CampoValidado
import cl.duoc.escuelacarabineros.ui.components.MensajeError
import cl.duoc.escuelacarabineros.ui.components.SelectorOpciones
import cl.duoc.escuelacarabineros.viewmodel.AppViewModelProvider
import cl.duoc.escuelacarabineros.viewmodel.RegistroViewModel

/** Registro público: la cuenta queda pendiente hasta que el Administrador la apruebe. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear cuenta") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        // Animación: el formulario cambia a la pantalla de confirmación al registrarse
        AnimatedContent(targetState = estado.registrado, label = "registro") { registrado ->
            if (registrado) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Solicitud enviada", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tu cuenta quedó pendiente de aprobación. El Administrador de la Escuela debe activarla antes de que puedas iniciar sesión.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(24.dp))
                    BotonPrincipal(texto = "Volver al inicio de sesión", onClick = onVolver)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Completa tus datos. El Administrador revisará y activará tu cuenta.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    CampoValidado(
                        valor = estado.nombre,
                        onValorChange = viewModel::onNombreChange,
                        etiqueta = "Nombre completo",
                        error = estado.nombreError,
                        icono = Icons.Filled.Person
                    )
                    CampoValidado(
                        valor = estado.correo,
                        onValorChange = viewModel::onCorreoChange,
                        etiqueta = "Correo institucional",
                        placeholder = "nombre@esfocar.cl",
                        error = estado.correoError,
                        icono = Icons.Filled.Email,
                        tipoTeclado = KeyboardType.Email
                    )
                    CampoValidado(
                        valor = estado.password,
                        onValorChange = viewModel::onPasswordChange,
                        etiqueta = "Contraseña",
                        error = estado.passwordError,
                        ayuda = "Mínimo 6 caracteres, con letras y números",
                        icono = Icons.Filled.Lock,
                        esPassword = true,
                        tipoTeclado = KeyboardType.Password
                    )
                    CampoValidado(
                        valor = estado.confirmacion,
                        onValorChange = viewModel::onConfirmacionChange,
                        etiqueta = "Confirmar contraseña",
                        error = estado.confirmacionError,
                        icono = Icons.Filled.Lock,
                        esPassword = true,
                        tipoTeclado = KeyboardType.Password
                    )

                    Text("Rol solicitado", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RolDocente.registrables.forEach { rol ->
                            FilterChip(
                                selected = estado.rol == rol,
                                onClick = { viewModel.onRolChange(rol) },
                                label = { Text(rol.etiqueta) },
                                leadingIcon = if (estado.rol == rol) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else null
                            )
                        }
                    }
                    Text(
                        estado.rol.descripcionPermisos(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    Text("Recuperación de contraseña", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    SelectorOpciones(
                        valor = estado.pregunta,
                        opciones = PreguntasSeguridad.opciones,
                        onSeleccion = viewModel::onPreguntaChange,
                        etiqueta = "Pregunta de seguridad",
                        error = estado.preguntaError,
                        icono = Icons.Filled.Info
                    )
                    CampoValidado(
                        valor = estado.respuesta,
                        onValorChange = viewModel::onRespuestaChange,
                        etiqueta = "Respuesta",
                        error = estado.respuestaError,
                        ayuda = "La usarás si olvidas tu contraseña",
                        icono = Icons.Filled.Lock
                    )

                    MensajeError(estado.errorGeneral, Modifier.padding(vertical = 8.dp))
                    Spacer(Modifier.height(8.dp))
                    BotonPrincipal(
                        texto = "Enviar solicitud",
                        onClick = viewModel::registrar,
                        cargando = estado.guardando,
                        icono = Icons.Filled.Check,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
