package cl.duoc.escuelacarabineros.model

/**
 * Roles de la app con privilegios diferenciados (4 roles).
 *
 * POO aplicada:
 * - ABSTRACCIÓN: RolDocente es una clase base abstracta (sealed) que define QUÉ permisos existen.
 * - HERENCIA: cada rol (Administrador, Coordinador, Docente, Instructor) hereda de RolDocente.
 * - POLIMORFISMO: cada rol sobrescribe (override) los permisos y la descripción a su manera;
 *   el resto de la app pregunta "rol.puedeEvaluar" sin saber qué rol concreto es.
 */
sealed class RolDocente(val etiqueta: String) {

    /** Crear, editar, activar/desactivar y eliminar cuentas. */
    abstract val puedeGestionarCuentas: Boolean

    /** Crear y editar rúbricas. */
    abstract val puedeCrearRubricas: Boolean

    /** Eliminar rúbricas (y sus evaluaciones asociadas). */
    abstract val puedeEliminarRubricas: Boolean

    /** Aplicar evaluaciones en terreno. */
    abstract val puedeEvaluar: Boolean

    /** Ver en el historial las evaluaciones de todos (si no, solo las propias). */
    abstract val puedeVerTodasLasEvaluaciones: Boolean

    /** Usar la pestaña Servidor (CRUD en los microservicios). */
    abstract val puedeUsarServidor: Boolean

    /** Si el rol se puede pedir en el registro público (los demás los asigna el Administrador). */
    open val seRegistraLibremente: Boolean = false

    /** Texto que explica qué puede hacer el rol (cada subclase lo redacta distinto). */
    abstract fun descripcionPermisos(): String

    /** Lista de permisos activos, común a todos los roles (usa las propiedades sobrescritas). */
    fun permisosActivos(): List<String> = buildList {
        if (puedeGestionarCuentas) add("Gestionar cuentas")
        if (puedeCrearRubricas) add("Crear y editar rúbricas")
        if (puedeEliminarRubricas) add("Eliminar rúbricas")
        if (puedeEvaluar) add("Evaluar en terreno")
        if (puedeVerTodasLasEvaluaciones) add("Ver evaluaciones de todos")
        if (puedeUsarServidor) add("Usar el servidor (microservicios)")
    }

    data object ADMINISTRADOR : RolDocente("Administrador") {
        override val puedeGestionarCuentas = true
        override val puedeCrearRubricas = true
        override val puedeEliminarRubricas = true
        override val puedeEvaluar = true
        override val puedeVerTodasLasEvaluaciones = true
        override val puedeUsarServidor = true
        override fun descripcionPermisos() =
            "Acceso total: administra cuentas y roles, rúbricas, evaluaciones y el servidor."
    }

    data object COORDINADOR : RolDocente("Coordinador") {
        override val puedeGestionarCuentas = false
        override val puedeCrearRubricas = true
        override val puedeEliminarRubricas = true
        override val puedeEvaluar = false
        override val puedeVerTodasLasEvaluaciones = true
        override val puedeUsarServidor = true
        override fun descripcionPermisos() =
            "Supervisa: diseña las rúbricas y revisa las evaluaciones de todos, pero no evalúa."
    }

    data object DOCENTE : RolDocente("Docente") {
        override val puedeGestionarCuentas = false
        override val puedeCrearRubricas = true
        override val puedeEliminarRubricas = false
        override val puedeEvaluar = true
        override val puedeVerTodasLasEvaluaciones = false
        override val puedeUsarServidor = true
        override val seRegistraLibremente = true
        override fun descripcionPermisos() =
            "Crea y edita rúbricas, evalúa en terreno y ve sus propias evaluaciones."
    }

    data object INSTRUCTOR : RolDocente("Instructor") {
        override val puedeGestionarCuentas = false
        override val puedeCrearRubricas = false
        override val puedeEliminarRubricas = false
        override val puedeEvaluar = true
        override val puedeVerTodasLasEvaluaciones = false
        override val puedeUsarServidor = false
        override val seRegistraLibremente = true
        override fun descripcionPermisos() =
            "Evalúa en terreno con las rúbricas existentes y ve sus propias evaluaciones."
    }

    companion object {
        /** Todos los roles, del más básico al de más privilegios. */
        val entries: List<RolDocente>
            get() = listOf(INSTRUCTOR, DOCENTE, COORDINADOR, ADMINISTRADOR)

        /** Roles que se pueden solicitar al registrarse. */
        val registrables: List<RolDocente>
            get() = entries.filter { it.seRegistraLibremente }

        fun desdeEtiqueta(etiqueta: String): RolDocente =
            entries.firstOrNull { it.etiqueta == etiqueta } ?: DOCENTE
    }
}

/** Preguntas de seguridad para recuperar la contraseña sin servidor de correo. */
object PreguntasSeguridad {
    val opciones = listOf(
        "¿Cuál es el nombre de tu primera unidad?",
        "¿En qué ciudad naciste?",
        "¿Cuál es el nombre de tu primera mascota?",
        "¿Cuál es tu número de placa favorito?"
    )
}
