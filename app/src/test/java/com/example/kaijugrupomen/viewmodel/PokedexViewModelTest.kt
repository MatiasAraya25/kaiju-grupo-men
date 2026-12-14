package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.data.model.PokemonDto
import com.example.kaijugrupomen.data.model.PokemonTypeDto
import com.example.kaijugrupomen.data.model.SpritesDto
import com.example.kaijugrupomen.data.model.TypeDto
import com.example.kaijugrupomen.errorHttp
import com.example.kaijugrupomen.repository.PokemonRepository
import com.google.gson.JsonParseException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PokedexViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val repositorio = mockk<PokemonRepository>()

    private val rayquaza = PokemonDto(
        id = 384, name = "rayquaza", height = 70, weight = 2065,
        sprites = SpritesDto(null, null),
        types = listOf(PokemonTypeDto(1, TypeDto("dragon")), PokemonTypeDto(2, TypeDto("flying")))
    )
    private val pikachu = PokemonDto(
        id = 25, name = "pikachu", height = 4, weight = 60,
        sprites = SpritesDto(null, null),
        types = listOf(PokemonTypeDto(1, TypeDto("electric")))
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    // El ViewModel busca "rayquaza" al crearse (init), por eso el repositorio se configura antes.
    private fun crearViewModel() = PokedexViewModel(repositorio)

    @Test
    fun alAbrir_buscaElEasterEggYMuestraElPokemon() {
        coEvery { repositorio.buscar("rayquaza") } returns rayquaza

        val viewModel = crearViewModel()

        val estado = viewModel.uiState.value
        assertEquals(rayquaza, estado.pokemon)
        assertFalse(estado.cargando)
        assertNull(estado.error)
    }

    @Test
    fun alAbrir_conCargaEnCurso_muestraElEstadoDeCarga() {
        val compuerta = CompletableDeferred<PokemonDto>()
        coEvery { repositorio.buscar("rayquaza") } coAnswers { compuerta.await() }

        val viewModel = crearViewModel()

        assertTrue(viewModel.uiState.value.cargando)
        assertNull(viewModel.uiState.value.pokemon)

        compuerta.complete(rayquaza)
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(rayquaza, viewModel.uiState.value.pokemon)
    }

    @Test
    fun mientrasCarga_ignoraCambiosDeConsultaYNuevasBusquedas() {
        val compuerta = CompletableDeferred<PokemonDto>()
        coEvery { repositorio.buscar("rayquaza") } coAnswers { compuerta.await() }
        val viewModel = crearViewModel()

        viewModel.actualizarConsulta("mew")
        viewModel.buscar()

        assertEquals("rayquaza", viewModel.uiState.value.consulta)
        coVerify(exactly = 1) { repositorio.buscar(any()) }

        compuerta.complete(rayquaza)
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun buscarNuevaConsulta_enviaElTextoSinEspaciosYMuestraElResultado() {
        coEvery { repositorio.buscar("rayquaza") } returns rayquaza
        coEvery { repositorio.buscar("pikachu") } returns pikachu
        val viewModel = crearViewModel()

        viewModel.actualizarConsulta("  pikachu ")
        viewModel.buscar()

        coVerify(exactly = 1) { repositorio.buscar("pikachu") }
        assertEquals(pikachu, viewModel.uiState.value.pokemon)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun actualizarConsulta_limpiaElErrorYElResultadoAnterior() {
        coEvery { repositorio.buscar("rayquaza") } throws errorHttp(404)
        val viewModel = crearViewModel()
        assertTrue(viewModel.uiState.value.error != null)

        viewModel.actualizarConsulta("pikachu")

        val estado = viewModel.uiState.value
        assertEquals("pikachu", estado.consulta)
        assertNull(estado.error)
        assertNull(estado.pokemon)
    }

    @Test
    fun busquedaVacia_muestraErrorYNoLlamaAlRepositorio() {
        coEvery { repositorio.buscar("rayquaza") } returns rayquaza
        val viewModel = crearViewModel()

        viewModel.actualizarConsulta("   ")
        viewModel.buscar()

        val estado = viewModel.uiState.value
        assertEquals("Escribe un nombre o número.", estado.error)
        assertNull(estado.pokemon)
        assertFalse(estado.cargando)
        // Solo la búsqueda inicial; la vacía no llegó al repositorio
        coVerify(exactly = 1) { repositorio.buscar(any()) }
    }

    @Test
    fun pokemonInexistente_error404_muestraMensajeClaro() {
        coEvery { repositorio.buscar("rayquaza") } throws errorHttp(404)

        val viewModel = crearViewModel()

        val estado = viewModel.uiState.value
        assertEquals("No encontré ese Pokémon. Revisa el nombre o número.", estado.error)
        assertNull(estado.pokemon)
        assertFalse(estado.cargando)
    }

    @Test
    fun errorDelServidor_muestraElCodigo() {
        coEvery { repositorio.buscar("rayquaza") } throws errorHttp(500)

        val viewModel = crearViewModel()

        assertEquals(
            "El servidor respondió con error 500. Intenta nuevamente.",
            viewModel.uiState.value.error
        )
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun sinInternet_muestraMensajeDeConexion() {
        coEvery { repositorio.buscar("rayquaza") } throws IOException("sin red")

        val viewModel = crearViewModel()

        assertEquals(
            "No pude conectar. Revisa internet e intenta nuevamente.",
            viewModel.uiState.value.error
        )
        assertNull(viewModel.uiState.value.pokemon)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun respuestaConFormatoInvalido_muestraMensajeDeFormato() {
        coEvery { repositorio.buscar("rayquaza") } throws JsonParseException("json roto")

        val viewModel = crearViewModel()

        assertEquals("La respuesta no tiene el formato esperado.", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun despuesDeUnError_unaNuevaBusquedaValidaFunciona() {
        coEvery { repositorio.buscar("rayquaza") } throws IOException("sin red")
        coEvery { repositorio.buscar("pikachu") } returns pikachu
        val viewModel = crearViewModel()
        assertTrue(viewModel.uiState.value.error != null)

        viewModel.actualizarConsulta("pikachu")
        viewModel.buscar()

        assertEquals(pikachu, viewModel.uiState.value.pokemon)
        assertNull(viewModel.uiState.value.error)
    }
}
