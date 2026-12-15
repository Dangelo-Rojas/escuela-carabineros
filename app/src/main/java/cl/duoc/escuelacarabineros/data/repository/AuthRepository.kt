package cl.duoc.escuelacarabineros.data.repository

import cl.duoc.escuelacarabineros.data.local.dao.DocenteDao
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.utils.Seguridad
import kotlinx.coroutines.flow.Flow

sealed interface ResultadoAuth {
    data class Exito(val docente: DocenteEntity) : ResultadoAuth
    data class Error(val mensaje: String) : ResultadoAuth
}

/**
 * Autenticación y gestión de cuentas.
 * Las cuentas NO se registran libremente: solo el Administrador las crea,
 * asigna su rol y puede desactivarlas o eliminarlas.
 */
class AuthRepository(
    private val docenteDao: DocenteDao,
    private val session: SessionManager
) {

    suspend fun login(correo: String, password: String): ResultadoAuth {
        val docente = docenteDao.buscarPorCorreo(correo.trim().lowercase())
            ?: return ResultadoAuth.Error("No existe una cuenta con ese correo")
        if (docente.passwordHash != Seguridad.hash(password)) {
            return ResultadoAuth.Error("Contraseña incorrecta")
        }
        if (!docente.activo) {
            return ResultadoAuth.Error("Tu cuenta está desactivada o pendiente de aprobación. Contacta al administrador.")
        }
        session.iniciar(docente.id, docente.nombre, docente.rol, docente.correo)
        return ResultadoAuth.Exito(docente)
    }

    fun cerrarSesion() = session.cerrar()

    // ---------------- Registro público ----------------

    /**
     * Registro desde el login. La cuenta queda INACTIVA hasta que el Administrador la apruebe
     * (regla de la Escuela: todo docente debe estar autorizado). Solo roles registrables.
     */
    suspend fun registrar(
        nombre: String,
        correo: String,
        password: String,
        rol: RolDocente,
        pregunta: String,
        respuesta: String
    ): ResultadoAuth {
        if (!rol.seRegistraLibremente) {
            return ResultadoAuth.Error("El rol ${rol.etiqueta} solo lo asigna el Administrador")
        }
        val correoNormalizado = correo.trim().lowercase()
        if (docenteDao.buscarPorCorreo(correoNormalizado) != null) {
            return ResultadoAuth.Error("Ya existe una cuenta con ese correo")
        }
        val nueva = DocenteEntity(
            nombre = nombre.trim(),
            correo = correoNormalizado,
            passwordHash = Seguridad.hash(password),
            rol = rol.etiqueta,
            activo = false,
            preguntaSeguridad = pregunta,
            respuestaHash = hashRespuesta(respuesta)
        )
        val id = docenteDao.insertar(nueva)
        return ResultadoAuth.Exito(nueva.copy(id = id))
    }

    // ---------------- Recuperación de contraseña ----------------

    /** Devuelve la pregunta de seguridad de la cuenta, o null si el correo no existe o no tiene pregunta. */
    suspend fun preguntaDeRecuperacion(correo: String): String? =
        docenteDao.buscarPorCorreo(correo.trim().lowercase())
            ?.preguntaSeguridad
            ?.takeIf { it.isNotBlank() }

    /** Cambia la contraseña si la respuesta de seguridad es correcta. */
    suspend fun recuperarPassword(correo: String, respuesta: String, nuevaPassword: String): ResultadoAuth {
        val cuenta = docenteDao.buscarPorCorreo(correo.trim().lowercase())
            ?: return ResultadoAuth.Error("No existe una cuenta con ese correo")
        if (cuenta.respuestaHash.isBlank() || cuenta.respuestaHash != hashRespuesta(respuesta)) {
            return ResultadoAuth.Error("La respuesta de seguridad no es correcta")
        }
        val actualizada = cuenta.copy(passwordHash = Seguridad.hash(nuevaPassword))
        docenteDao.actualizar(actualizada)
        return ResultadoAuth.Exito(actualizada)
    }

    // ---------------- Mi perfil ----------------

    suspend fun obtenerCuentaActual(): DocenteEntity? = docenteDao.buscarPorId(session.docenteId.value)

    /**
     * El usuario conectado edita su propio perfil. Para cambiar la contraseña debe
     * ingresar la actual. Pregunta/respuesta vacías = se mantienen las actuales.
     */
    suspend fun actualizarPerfil(
        nombre: String,
        correo: String,
        passwordActual: String,
        nuevaPassword: String,
        pregunta: String,
        respuesta: String
    ): ResultadoAuth {
        val cuenta = obtenerCuentaActual()
            ?: return ResultadoAuth.Error("No hay una sesión activa")
        val correoNormalizado = correo.trim().lowercase()
        val otro = docenteDao.buscarPorCorreo(correoNormalizado)
        if (otro != null && otro.id != cuenta.id) {
            return ResultadoAuth.Error("Ya existe otra cuenta con ese correo")
        }
        val nuevoHash = if (nuevaPassword.isBlank()) {
            cuenta.passwordHash
        } else {
            if (Seguridad.hash(passwordActual) != cuenta.passwordHash) {
                return ResultadoAuth.Error("La contraseña actual no es correcta")
            }
            Seguridad.hash(nuevaPassword)
        }
        val actualizada = cuenta.copy(
            nombre = nombre.trim(),
            correo = correoNormalizado,
            passwordHash = nuevoHash,
            preguntaSeguridad = pregunta.ifBlank { cuenta.preguntaSeguridad },
            respuestaHash = if (respuesta.isBlank()) cuenta.respuestaHash else hashRespuesta(respuesta)
        )
        docenteDao.actualizar(actualizada)
        session.iniciar(actualizada.id, actualizada.nombre, actualizada.rol, actualizada.correo)
        return ResultadoAuth.Exito(actualizada)
    }

    // ---------------- Gestión de cuentas (solo Administrador) ----------------

    fun observarCuentas(): Flow<List<DocenteEntity>> = docenteDao.observarTodos()

    suspend fun obtenerCuenta(id: Long): DocenteEntity? = docenteDao.buscarPorId(id)

    suspend fun crearCuenta(nombre: String, correo: String, password: String, rol: RolDocente): ResultadoAuth {
        val correoNormalizado = correo.trim().lowercase()
        if (docenteDao.buscarPorCorreo(correoNormalizado) != null) {
            return ResultadoAuth.Error("Ya existe una cuenta con ese correo")
        }
        val nueva = DocenteEntity(
            nombre = nombre.trim(),
            correo = correoNormalizado,
            passwordHash = Seguridad.hash(password),
            rol = rol.etiqueta
        )
        val id = docenteDao.insertar(nueva)
        return ResultadoAuth.Exito(nueva.copy(id = id))
    }

    /**
     * Edita nombre, correo y rol. Si [nuevaPassword] viene vacía se mantiene la actual.
     */
    suspend fun actualizarCuenta(
        original: DocenteEntity,
        nombre: String,
        correo: String,
        rol: RolDocente,
        nuevaPassword: String
    ): ResultadoAuth {
        val correoNormalizado = correo.trim().lowercase()
        val otro = docenteDao.buscarPorCorreo(correoNormalizado)
        if (otro != null && otro.id != original.id) {
            return ResultadoAuth.Error("Ya existe otra cuenta con ese correo")
        }
        quitarAdministradorPermitido(original, rol, original.activo)?.let { return ResultadoAuth.Error(it) }

        val actualizada = original.copy(
            nombre = nombre.trim(),
            correo = correoNormalizado,
            rol = rol.etiqueta,
            passwordHash = if (nuevaPassword.isBlank()) original.passwordHash else Seguridad.hash(nuevaPassword)
        )
        docenteDao.actualizar(actualizada)
        // Si el admin se editó a sí mismo, se refresca su nombre en la sesión
        if (original.id == session.docenteId.value) {
            session.iniciar(actualizada.id, actualizada.nombre, actualizada.rol, actualizada.correo)
        }
        return ResultadoAuth.Exito(actualizada)
    }

    /** Activa o desactiva el acceso de una cuenta (quitar acceso sin borrar su historial). */
    suspend fun cambiarActivo(cuenta: DocenteEntity, activo: Boolean): String? {
        if (cuenta.id == session.docenteId.value && !activo) return "No puedes desactivar tu propia cuenta"
        quitarAdministradorPermitido(cuenta, RolDocente.desdeEtiqueta(cuenta.rol), activo)?.let { return it }
        docenteDao.actualizar(cuenta.copy(activo = activo))
        return null
    }

    suspend fun eliminarCuenta(cuenta: DocenteEntity): String? {
        if (cuenta.id == session.docenteId.value) return "No puedes eliminar tu propia cuenta"
        quitarAdministradorPermitido(cuenta, RolDocente.DOCENTE, false)?.let { return it }
        docenteDao.eliminar(cuenta)
        return null
    }

    /**
     * Regla de negocio: siempre debe quedar al menos un administrador activo.
     * Devuelve un mensaje de error si el cambio dejaría la app sin administradores.
     */
    private suspend fun quitarAdministradorPermitido(
        cuenta: DocenteEntity,
        nuevoRol: RolDocente,
        nuevoActivo: Boolean
    ): String? {
        val eraAdminActivo = cuenta.rol == RolDocente.ADMINISTRADOR.etiqueta && cuenta.activo
        val seguiraAdminActivo = nuevoRol == RolDocente.ADMINISTRADOR && nuevoActivo
        if (eraAdminActivo && !seguiraAdminActivo && docenteDao.contarAdministradoresActivos() <= 1) {
            return "Debe quedar al menos un administrador activo"
        }
        return null
    }

    // ---------------- Datos ficticios iniciales ----------------

    /**
     * Crea las cuentas de prueba (una por rol) la primera vez que se abre la app.
     * Devuelve el id del docente demo (dueño de la rúbrica de ejemplo).
     */
    suspend fun crearCuentasDemoSiNoExisten(): Long {
        var idDocente = 0L
        for ((correo, nombre, password, rol) in CUENTAS_DEMO) {
            val existente = docenteDao.buscarPorCorreo(correo)
            val id = existente?.id ?: docenteDao.insertar(
                DocenteEntity(
                    nombre = nombre,
                    correo = correo,
                    passwordHash = Seguridad.hash(password),
                    rol = rol.etiqueta,
                    preguntaSeguridad = PREGUNTA_DEMO,
                    respuestaHash = hashRespuesta(RESPUESTA_DEMO)
                )
            )
            if (rol == RolDocente.DOCENTE) idDocente = id
        }
        return idDocente
    }

    /** La respuesta se compara sin mayúsculas ni espacios extra y se guarda como hash. */
    private fun hashRespuesta(respuesta: String) = Seguridad.hash(respuesta.trim().lowercase())

    /** Cuenta demo: correo, nombre, contraseña y rol. */
    data class CuentaDemo(val correo: String, val nombre: String, val password: String, val rol: RolDocente)

    companion object {
        const val CORREO_DEMO = "docente@esfocar.cl"
        const val PASSWORD_DEMO = "demo123"
        const val CORREO_ADMIN = "admin@esfocar.cl"
        const val PASSWORD_ADMIN = "admin123"
        const val CORREO_COORDINADOR = "coordinador@esfocar.cl"
        const val PASSWORD_COORDINADOR = "coord123"
        const val CORREO_INSTRUCTOR = "instructor@esfocar.cl"
        const val PASSWORD_INSTRUCTOR = "instr123"
        const val PREGUNTA_DEMO = "¿Cuál es el nombre de tu primera unidad?"
        const val RESPUESTA_DEMO = "esfocar"

        val CUENTAS_DEMO: List<CuentaDemo>
            get() = listOf(
                CuentaDemo(CORREO_ADMIN, "Administrador ESFOCAR", PASSWORD_ADMIN, RolDocente.ADMINISTRADOR),
                CuentaDemo(CORREO_COORDINADOR, "Coordinadora Académica", PASSWORD_COORDINADOR, RolDocente.COORDINADOR),
                CuentaDemo(CORREO_DEMO, "Docente Demo", PASSWORD_DEMO, RolDocente.DOCENTE),
                CuentaDemo(CORREO_INSTRUCTOR, "Instructor Demo", PASSWORD_INSTRUCTOR, RolDocente.INSTRUCTOR)
            )
    }
}
