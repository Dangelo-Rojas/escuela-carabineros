package cl.duoc.escuelacarabineros

import cl.duoc.escuelacarabineros.model.RolDocente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prueba la jerarquía de roles: herencia + polimorfismo (cada rol responde distinto). */
class RolesTest {

    @Test
    fun `hay cuatro roles con privilegios diferenciados`() {
        assertEquals(4, RolDocente.entries.size)
        // Ningún par de roles tiene exactamente los mismos permisos
        assertEquals(4, RolDocente.entries.map { it.permisosActivos() }.toSet().size)
    }

    @Test
    fun `cada rol sobrescribe sus permisos`() {
        assertTrue(RolDocente.ADMINISTRADOR.puedeGestionarCuentas)
        assertFalse(RolDocente.COORDINADOR.puedeGestionarCuentas)
        assertFalse(RolDocente.COORDINADOR.puedeEvaluar)
        assertTrue(RolDocente.COORDINADOR.puedeVerTodasLasEvaluaciones)
        assertTrue(RolDocente.DOCENTE.puedeCrearRubricas)
        assertFalse(RolDocente.DOCENTE.puedeEliminarRubricas)
        assertFalse(RolDocente.INSTRUCTOR.puedeCrearRubricas)
        assertFalse(RolDocente.INSTRUCTOR.puedeUsarServidor)
        assertTrue(RolDocente.INSTRUCTOR.puedeEvaluar)
    }

    @Test
    fun `polimorfismo en la descripcion`() {
        // La misma llamada da un texto distinto según el objeto concreto
        val descripciones = RolDocente.entries.map { rol: RolDocente -> rol.descripcionPermisos() }
        assertEquals(4, descripciones.toSet().size)
        assertTrue(RolDocente.ADMINISTRADOR.permisosActivos().contains("Gestionar cuentas"))
    }

    @Test
    fun `solo docente e instructor se registran libremente`() {
        assertEquals(listOf(RolDocente.INSTRUCTOR, RolDocente.DOCENTE), RolDocente.registrables)
    }

    @Test
    fun `desde etiqueta`() {
        assertEquals(RolDocente.COORDINADOR, RolDocente.desdeEtiqueta("Coordinador"))
        assertEquals(RolDocente.DOCENTE, RolDocente.desdeEtiqueta("desconocido"))
    }
}
