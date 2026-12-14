package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.data.model.PokemonDto
import com.example.kaijugrupomen.data.model.PokemonTypeDto
import com.example.kaijugrupomen.data.model.SpritesDto
import com.example.kaijugrupomen.data.model.TypeDto
import com.example.kaijugrupomen.data.remote.PokeApi
import com.example.kaijugrupomen.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException

class PokemonRepositoryTest {

    private val api = mockk<PokeApi>()
    private val repositorio = PokemonRepository(api)

    private val pikachu = PokemonDto(
        id = 25, name = "pikachu", height = 4, weight = 60,
        sprites = SpritesDto(null, null),
        types = listOf(PokemonTypeDto(1, TypeDto("electric")))
    )
    private val mew = PokemonDto(
        id = 151, name = "mew", height = 4, weight = 40,
        sprites = SpritesDto(null, null),
        types = listOf(PokemonTypeDto(1, TypeDto("psychic")))
    )

    @Test
    fun buscar_primeraConsulta_llamaALaApi() = runTest {
        coEvery { api.obtenerPokemon("pikachu") } returns pikachu

        val resultado = repositorio.buscar("pikachu")

        assertEquals(pikachu, resultado)
        coVerify(exactly = 1) { api.obtenerPokemon("pikachu") }
    }

    @Test
    fun buscar_segundaConsultaIgual_saleDeLaCache() = runTest {
        coEvery { api.obtenerPokemon("pikachu") } returns pikachu

        repositorio.buscar("pikachu")
        val segunda = repositorio.buscar("pikachu")

        assertEquals(pikachu, segunda)
        coVerify(exactly = 1) { api.obtenerPokemon("pikachu") }
    }

    @Test
    fun buscar_normalizaMayusculasYEspacios() = runTest {
        coEvery { api.obtenerPokemon("pikachu") } returns pikachu

        val resultado = repositorio.buscar("  PIKACHU ")

        assertEquals(pikachu, resultado)
        coVerify(exactly = 1) { api.obtenerPokemon("pikachu") }
    }

    @Test
    fun buscar_porNumero_tambienQuedaGuardadoPorNombre() = runTest {
        coEvery { api.obtenerPokemon("25") } returns pikachu

        repositorio.buscar("25")
        val porNombre = repositorio.buscar("pikachu")
        val porNumeroOtraVez = repositorio.buscar("25")

        assertEquals(pikachu, porNombre)
        assertEquals(pikachu, porNumeroOtraVez)
        coVerify(exactly = 1) { api.obtenerPokemon(any()) }
    }

    @Test
    fun buscar_pokemonDistinto_llamaALaApiOtraVez() = runTest {
        coEvery { api.obtenerPokemon("pikachu") } returns pikachu
        coEvery { api.obtenerPokemon("mew") } returns mew

        repositorio.buscar("pikachu")
        val resultado = repositorio.buscar("mew")

        assertEquals(mew, resultado)
        coVerify(exactly = 2) { api.obtenerPokemon(any()) }
    }

    @Test
    fun buscar_siLaApiFalla_propagaElErrorYNoLoGuardaEnCache() = runTest {
        coEvery { api.obtenerPokemon("mew") } throws errorHttp(404) andThen mew

        val error = runCatching { repositorio.buscar("mew") }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(404, (error as HttpException).code())

        // El error no se guardó: la segunda consulta vuelve a la API y ahora sí funciona
        val resultado = repositorio.buscar("mew")
        assertEquals(mew, resultado)
        coVerify(exactly = 2) { api.obtenerPokemon("mew") }
    }
}
