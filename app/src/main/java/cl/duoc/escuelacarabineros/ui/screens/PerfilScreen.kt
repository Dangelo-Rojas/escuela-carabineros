package cl.duoc.escuelacarabineros.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.escuelacarabineros.model.PreguntasSeguridad
import cl.duoc.escuelacarabineros.ui.components.BotonPrincipal
import cl.duoc.escuelacarabineros.ui.components.CampoValidado
import cl.duoc.escuelacarabineros.ui.components.MensajeError
import cl.duoc.escuelacarabineros.ui.components.SelectorOpciones
import cl.duoc.escuelacarabineros.viewmodel.AppViewModelProvider
import cl.duoc.escuelacarabineros.viewmodel.PerfilViewModel

/** Mi perfil: datos personales, rol con sus permisos, contraseña y pregunta de seguridad. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PerfilScreen(
    onVolver: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Rol y permisos (solo lectura: el rol lo asigna el Administrador)
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Rol: ${estado.rol.etiqueta}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        estado.rol.descripcionPermisos(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        estado.rol.permisosActivos().forEach { permiso ->
                            AssistChip(onClick = {}, label = { Text(permiso) })
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Text("Datos personales", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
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
                etiqueta = "Correo",
                error = estado.correoError,
                icono = Icons.Filled.Email,
                tipoTeclado = KeyboardType.Email
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            CampoValidado(
                valor = estado.nueva,
                onValorChange = viewModel::onNuevaChange,
                etiqueta = "Nueva contraseña",
                error = estado.nuevaError,
                ayuda = "Déjala vacía para mantener la actual",
                icono = Icons.Filled.Lock,
                esPassword = true,
                tipoTeclado = KeyboardType.Password
            )
            // Solo se piden la actual y la confirmación si se va a cambiar
            AnimatedVisibility(visible = estado.cambiaPassword) {
                Column {
                    CampoValidado(
                        valor = estado.confirmacion,
                        onValorChange = viewModel::onConfirmacionChange,
                        etiqueta = "Confirmar nueva contraseña",
                        error = estado.confirmacionError,
                        icono = Icons.Filled.Lock,
                        esPassword = true,
                        tipoTeclado = KeyboardType.Password
                    )
                    CampoValidado(
                        valor = estado.passwordActual,
                        onValorChange = viewModel::onPasswordActualChange,
                        etiqueta = "Contraseña actual",
                        error = estado.passwordActualError,
                        icono = Icons.Filled.Lock,
                        esPassword = true,
                        tipoTeclado = KeyboardType.Password
                    )
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Pregunta de seguridad", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            SelectorOpciones(
                valor = estado.pregunta,
                opciones = PreguntasSeguridad.opciones,
                onSeleccion = viewModel::onPreguntaChange,
                etiqueta = "Pregunta",
                error = null,
                icono = Icons.Filled.Info
            )
            CampoValidado(
                valor = estado.respuesta,
                onValorChange = viewModel::onRespuestaChange,
                etiqueta = "Nueva respuesta (opcional)",
                error = estado.respuestaError,
                ayuda = "Déjala vacía para mantener la actual",
                icono = Icons.Filled.Lock
            )

            MensajeError(estado.errorGeneral, Modifier.padding(vertical = 8.dp))
            Spacer(Modifier.height(8.dp))
            BotonPrincipal(
                texto = "Guardar cambios",
                onClick = viewModel::guardar,
                cargando = estado.guardando,
                icono = Icons.Filled.Check,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
