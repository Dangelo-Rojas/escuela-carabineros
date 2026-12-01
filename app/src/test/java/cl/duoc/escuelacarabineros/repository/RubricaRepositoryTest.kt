package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.local.dao.RubricaDao
import cl.duoc.escuelacarabineros.data.local.entity.CriterioEntity
import cl.duoc.escuelacarabineros.data.local.entity.RubricaConCriterios
import cl.duoc.escuelacarabineros.data.local.entity.RubricaEntity
import cl.duoc.escuelacarabineros.data.repository.CriterioInput
import cl.duoc.escuelacarabineros.data.repository.RubricaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class RubricaRepositoryTest {

    private lateinit var dao: RubricaDao
    private lateinit var repository: RubricaRepository

    private val rubrica = RubricaEntity(id = 3, nombre = "Tiro", asignatura = "Armamento", descripcion = "", docenteId = 1)

    @Before
    fun setUp() {
        dao = mockk(relaxed = true)
        repository = RubricaRepository(dao)
    }

    @Test
    fun `crear limpia los textos y convierte los criterios`() = runTest {
        val r = slot<RubricaEntity>()
        val c = slot<List<CriterioEntity>>()
        coEvery { dao.insertarConCriterios(capture(r), capture(c)) } returns 10
        val id = repository.crear(" Tiro ", " Armamento ", " desc ", 1, listOf(CriterioInput(" Postura ", 100, descLogrado = " Bien ")))
        assertEquals(10L, id)
        assertEquals("Tiro", r.captured.nombre)
        assertEquals("Armamento", r.captured.asignatura)
        assertEquals("Postura", c.captured.first().descripcion)
        assertEquals("Bien", c.captured.first().descLogrado)
    }

    @Test
    fun `actualizar mantiene el id de la rubrica`() = runTest {
        val r = slot<RubricaEntity>()
        val c = slot<List<CriterioEntity>>()
        coEvery { dao.actualizarConCriterios(capture(r), capture(c)) } returns Unit
        repository.actualizar(rubrica, "Tiro 2", "Armamento", "", listOf(CriterioInput("A", 100)))
        assertEquals(3L, r.captured.id)
        assertEquals("Tiro 2", r.captured.nombre)
        assertEquals(3L, c.captured.first().rubricaId)
    }

    @Test
    fun `obtener, observar y eliminar delegan en el DAO`() = runTest {
        val conCriterios = RubricaConCriterios(rubrica, emptyList())
        coEvery { dao.obtenerPorId(3) } returns conCriterios
        every { dao.observarTodas() } returns flowOf(listOf(conCriterios))
        assertEquals(conCriterios, repository.obtener(3))
        assertEquals(1, repository.observarRubricas().first().size)
        repository.eliminar(rubrica)
        coVerify { dao.eliminar(rubrica) }
    }

    @Test
    fun `crea la rubrica demo con ponderaciones que suman 100`() = runTest {
        val c = slot<List<CriterioEntity>>()
        coEvery { dao.contar() } returns 0
        coEvery { dao.insertarConCriterios(any(), capture(c)) } returns 1
        repository.crearRubricaDemoSiVacia(1)
        assertEquals(4, c.captured.size)
        assertEquals(100, c.captured.sumOf { it.ponderacion })
    }

    @Test
    fun `no crea la rubrica demo si ya hay rubricas`() = runTest {
        coEvery { dao.contar() } returns 2
        repository.crearRubricaDemoSiVacia(1)
        coVerify(exactly = 0) { dao.insertarConCriterios(any(), any()) }
    }
}
