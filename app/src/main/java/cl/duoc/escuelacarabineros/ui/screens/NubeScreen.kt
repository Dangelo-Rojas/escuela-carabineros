package cl.duoc.escuelacarabineros.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.escuelacarabineros.RubricasApp
import cl.duoc.escuelacarabineros.data.remote.EvaluacionDto
import cl.duoc.escuelacarabineros.data.remote.RetrofitClient
import cl.duoc.escuelacarabineros.data.remote.UsuarioDto
import cl.duoc.escuelacarabineros.model.CalculadoraNota
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.viewmodel.AppViewModelProvider
import cl.duoc.escuelacarabineros.viewmodel.EvaluacionForm
import cl.duoc.escuelacarabineros.viewmodel.NubeViewModel
import cl.duoc.escuelacarabineros.viewmodel.PestanaNube
import cl.duoc.escuelacarabineros.viewmodel.UsuarioForm

/**
 * Pantalla "Servidor": muestra y modifica los datos guardados en los
 * microservicios Spring Boot (MySQL) a través de Retrofit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NubeScreen() {
    val session = (LocalContext.current.applicationContext as RubricasApp).container.session
    val docenteId by session.docenteId.collectAsState()
    if (!session.haySesion || !session.rolActual.puedeUsarServidor) return

    // Al volver de Perfil puede haber cambiado el correo usado para consultar evaluaciones.
    val viewModel: NubeViewModel = viewModel(
        key = "nube-$docenteId-${session.rol}-${session.correo}",
        factory = AppViewModelProvider.Factory
    )
    val estado by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var evaluacionPorEliminar by remember { mutableStateOf<EvaluacionDto?>(null) }
    var usuarioPorEliminar by remember { mutableStateOf<UsuarioDto?>(null) }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            AnimatedVisibility(visible = estado.pestana == PestanaNube.USUARIOS && estado.error == null) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::abrirNuevoUsuario,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nuevo usuario") }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = estado.pestana.ordinal) {
                val pestanas = if (viewModel.rol.puedeGestionarCuentas) PestanaNube.entries
                    else listOf(PestanaNube.EVALUACIONES)
                pestanas.forEach { pestana ->
                    Tab(
                        selected = estado.pestana == pestana,
                        onClick = { viewModel.cambiarPestana(pestana) },
                        text = {
                            val total = if (pestana == PestanaNube.EVALUACIONES) estado.evaluaciones.size else estado.usuarios.size
                            Text("${pestana.titulo} ($total)")
                        }
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (estado.pestana == PestanaNube.EVALUACIONES) "ms-evaluaciones · ${RetrofitClient.URL_EVALUACIONES}"
                    else "ms-usuarios · ${RetrofitClient.URL_USUARIOS}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::recargar, enabled = !estado.cargando) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Recargar desde el servidor")
                }
            }
            if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())

            if (estado.pestana == PestanaNube.EVALUACIONES && viewModel.rol.puedeVerTodasLasEvaluaciones) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = estado.filtroDocente,
                        onValueChange = viewModel::onFiltroDocenteChange,
                        label = { Text("Filtrar por correo del docente") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = viewModel::recargar, enabled = !estado.cargando) {
                        Text("Buscar")
                    }
                }
            }

            Box(Modifier.fillMaxSize()) {
                val error = estado.error
                if (error != null) {
                    ErrorServidor(error, onReintentar = viewModel::recargar, modifier = Modifier.align(Alignment.Center))
                } else {
                    AnimatedContent(targetState = estado.pestana, label = "pestanaNube") { pestana ->
                        when (pestana) {
                            PestanaNube.EVALUACIONES -> ListaEvaluacionesRemotas(
                                evaluaciones = estado.evaluaciones,
                                onEditar = viewModel::abrirEditarEvaluacion,
                                onEliminar = { evaluacionPorEliminar = it }
                            )
                            PestanaNube.USUARIOS -> ListaUsuariosRemotos(
                                usuarios = estado.usuarios,
                                onEditar = viewModel::abrirEditarUsuario,
                                onEliminar = { usuarioPorEliminar = it }
                            )
                        }
                    }
                }
            }
        }
    }

    // ---------- Diálogos ----------
    estado.evaluacionForm?.let { form ->
        DialogoEvaluacion(
            form = form,
            guardando = estado.guardando,
            onCambio = viewModel::onEvaluacionFormChange,
            onGuardar = viewModel::guardarEvaluacion,
            onCerrar = viewModel::cerrarFormularios
        )
    }
    estado.usuarioForm?.let { form ->
        DialogoUsuario(
            form = form,
            guardando = estado.guardando,
            onCambio = viewModel::onUsuarioFormChange,
            onGuardar = viewModel::guardarUsuario,
            onCerrar = viewModel::cerrarFormularios
        )
    }
    evaluacionPorEliminar?.let { ev ->
        ConfirmarEliminar(
            texto = "¿Eliminar del servidor la evaluación de ${ev.evaluado}?",
            onConfirmar = { viewModel.eliminarEvaluacion(ev); evaluacionPorEliminar = null },
            onCancelar = { evaluacionPorEliminar = null }
        )
    }
    usuarioPorEliminar?.let { u ->
        ConfirmarEliminar(
            texto = "¿Eliminar del servidor el usuario ${u.nombre}?",
            onConfirmar = { viewModel.eliminarUsuario(u); usuarioPorEliminar = null },
            onCancelar = { usuarioPorEliminar = null }
        )
    }
}

@Composable
private fun ErrorServidor(mensaje: String, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Text(mensaje, style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = onReintentar) { Text("Reintentar") }
    }
}

@Composable
private fun ListaEvaluacionesRemotas(
    evaluaciones: List<EvaluacionDto>,
    onEditar: (EvaluacionDto) -> Unit,
    onEliminar: (EvaluacionDto) -> Unit
) {
    if (evaluaciones.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay evaluaciones en el servidor.\nGuarda una evaluación para enviarla.")
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(evaluaciones, key = { it.id ?: it.hashCode().toLong() }) { ev ->
            ElevatedCard(Modifier.fillMaxWidth().animateItem()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ev.evaluado, style = MaterialTheme.typography.titleMedium)
                        Text(ev.rubrica, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Nota ${CalculadoraNota.formatear(ev.notaCentesimas)} · ${ev.porcentajeLogro} % · ${ev.sede}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("id ${ev.id} · ${ev.docenteCorreo}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onEditar(ev) }) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                    IconButton(onClick = { onEliminar(ev) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListaUsuariosRemotos(
    usuarios: List<UsuarioDto>,
    onEditar: (UsuarioDto) -> Unit,
    onEliminar: (UsuarioDto) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(usuarios, key = { it.id }) { u ->
            Card(
                modifier = Modifier.fillMaxWidth().animateItem(),
                colors = CardDefaults.cardColors(
                    containerColor = if (u.activo) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(u.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(u.correo, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${u.rol} · ${if (u.activo) "Activo" else "Inactivo"} · id ${u.id}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = { onEditar(u) }) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                    IconButton(onClick = { onEliminar(u) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoEvaluacion(
    form: EvaluacionForm,
    guardando: Boolean,
    onCambio: (EvaluacionForm) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Editar evaluación (PUT)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.evaluado,
                    onValueChange = { onCambio(form.copy(evaluado = it)) },
                    label = { Text("Evaluado") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = form.comentario,
                    onValueChange = { onCambio(form.copy(comentario = it)) },
                    label = { Text("Comentario") },
                    minLines = 2
                )
                form.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !guardando) {
                if (guardando) CircularProgressIndicator(strokeWidth = 2.dp) else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun DialogoUsuario(
    form: UsuarioForm,
    guardando: Boolean,
    onCambio: (UsuarioForm) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(if (form.esNuevo) "Nuevo usuario (POST)" else "Editar usuario (PUT)") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.nombre,
                    onValueChange = { onCambio(form.copy(nombre = it)) },
                    label = { Text("Nombre") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = form.correo,
                    onValueChange = { onCambio(form.copy(correo = it)) },
                    label = { Text("Correo") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = form.password,
                    onValueChange = { onCambio(form.copy(password = it)) },
                    label = { Text(if (form.esNuevo) "Contraseña" else "Nueva contraseña (opcional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RolDocente.entries.forEach { rol ->
                        FilterChip(
                            selected = form.rol == rol.etiqueta,
                            onClick = { onCambio(form.copy(rol = rol.etiqueta)) },
                            label = { Text(rol.etiqueta) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Activo", Modifier.weight(1f))
                    Switch(checked = form.activo, onCheckedChange = { onCambio(form.copy(activo = it)) })
                }
                form.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !guardando) {
                if (guardando) CircularProgressIndicator(strokeWidth = 2.dp) else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun ConfirmarEliminar(texto: String, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Eliminar (DELETE)") },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
