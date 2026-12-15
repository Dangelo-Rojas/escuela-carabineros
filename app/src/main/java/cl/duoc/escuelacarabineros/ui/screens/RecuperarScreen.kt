package cl.duoc.escuelacarabineros.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import cl.duoc.escuelacarabineros.ui.components.BotonPrincipal
import cl.duoc.escuelacarabineros.ui.components.CampoValidado
import cl.duoc.escuelacarabineros.ui.components.MensajeError
import cl.duoc.escuelacarabineros.viewmodel.AppViewModelProvider
import cl.duoc.escuelacarabineros.viewmodel.RecuperarViewModel

/** Recuperar contraseña: 1) correo, 2) pregunta de seguridad + nueva contraseña. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recuperar contraseña") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Animación entre los pasos del flujo
            AnimatedContent(
                targetState = if (estado.completado) 3 else estado.paso,
                label = "pasoRecuperar"
            ) { paso ->
                Column {
                    when (paso) {
                        1 -> {
                            Text(
                                "Paso 1 de 2 · Ingresa el correo de tu cuenta",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            CampoValidado(
                                valor = estado.correo,
                                onValorChange = viewModel::onCorreoChange,
                                etiqueta = "Correo",
                                placeholder = "nombre@esfocar.cl",
                                error = estado.correoError,
                                icono = Icons.Filled.Email,
                                tipoTeclado = KeyboardType.Email
                            )
                            MensajeError(estado.errorGeneral, Modifier.padding(vertical = 8.dp))
                            BotonPrincipal(
                                texto = "Continuar",
                                onClick = viewModel::buscarCuenta,
                                cargando = estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        2 -> {
                            Text(
                                "Paso 2 de 2 · Responde tu pregunta de seguridad",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Card(Modifier.fillMaxWidth()) {
                                Text(estado.pregunta, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(12.dp))
                            CampoValidado(
                                valor = estado.respuesta,
                                onValorChange = viewModel::onRespuestaChange,
                                etiqueta = "Respuesta",
                                error = estado.respuestaError,
                                icono = Icons.Filled.Lock
                            )
                            CampoValidado(
                                valor = estado.nueva,
                                onValorChange = viewModel::onNuevaChange,
                                etiqueta = "Nueva contraseña",
                                error = estado.nuevaError,
                                ayuda = "Mínimo 6 caracteres, con letras y números",
                                icono = Icons.Filled.Lock,
                                esPassword = true,
                                tipoTeclado = KeyboardType.Password
                            )
                            CampoValidado(
                                valor = estado.confirmacion,
                                onValorChange = viewModel::onConfirmacionChange,
                                etiqueta = "Confirmar nueva contraseña",
                                error = estado.confirmacionError,
                                icono = Icons.Filled.Lock,
                                esPassword = true,
                                tipoTeclado = KeyboardType.Password
                            )
                            MensajeError(estado.errorGeneral, Modifier.padding(vertical = 8.dp))
                            BotonPrincipal(
                                texto = "Cambiar contraseña",
                                onClick = viewModel::cambiarPassword,
                                cargando = estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextButton(onClick = viewModel::volverAlPaso1) { Text("Usar otro correo") }
                        }
                        else -> {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 48.dp),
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
                                Text("Contraseña actualizada", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "Ya puedes iniciar sesión con tu nueva contraseña.",
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(24.dp))
                                BotonPrincipal(texto = "Ir a iniciar sesión", onClick = onVolver)
                            }
                        }
                    }
                }
            }
        }
    }
}
