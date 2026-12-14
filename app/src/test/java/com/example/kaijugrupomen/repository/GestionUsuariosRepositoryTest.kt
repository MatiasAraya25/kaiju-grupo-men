package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.data.model.UsuarioDto
import com.example.kaijugrupomen.data.model.UsuarioRequest
import com.example.kaijugrupomen.data.model.UsuarioUpdateRequest
import com.example.kaijugrupomen.data.remote.BackendApi
import com.example.kaijugrupomen.errorHttp
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class GestionUsuariosRepositoryTest {

    private val api = mockk<BackendApi>()
    private val repositorio = GestionUsuariosRepository(api)

    private val dtoAdmin = UsuarioDto(1L, "Matías", "admin@kaiju.cl", "ADMIN", true)
    private val dtoVendedor = UsuarioDto(2L, "Esteban", "vendedor@kaiju.cl", "VENDEDOR", true)
    private val dtoCreado = UsuarioDto(9L, "Pedro Soto", "pedro@kaiju.cl", "VENDEDOR", true)

    @Test
    fun listar_excluyeUsuariosEliminados() = runTest {
        val eliminado = UsuarioDto(3L, "Eliminado", "borrado@kaiju.cl", "VENDEDOR", false)
        coEvery { api.listarUsuarios() } returns listOf(dtoAdmin, eliminado, dtoVendedor)

        val resultado = repositorio.listar()

        assertEquals(
            listOf(
                Usuario(1L, "Matías", "admin@kaiju.cl", Rol.ADMINISTRADOR),
                Usuario(2L, "Esteban", "vendedor@kaiju.cl", Rol.VENDEDOR)
            ),
            resultado
        )
    }

    @Test
    fun listar_ignoraRolesDesconocidos() = runTest {
        val rolRaro = UsuarioDto(4L, "Raro", "raro@kaiju.cl", "SUPERUSER", true)
        coEvery { api.listarUsuarios() } returns listOf(dtoAdmin, rolRaro)

        val resultado = repositorio.listar()

        assertEquals(1, resultado.size)
        assertEquals("admin@kaiju.cl", resultado.first().email)
    }

    @Test
    fun listar_sinUsuarios_devuelveListaVacia() = runTest {
        coEvery { api.listarUsuarios() } returns emptyList()

        assertTrue(repositorio.listar().isEmpty())
    }

    @Test
    fun listar_errorDelServidor_propagaLaExcepcion() = runTest {
        coEvery { api.listarUsuarios() } throws errorHttp(403)

        val error = runCatching { repositorio.listar() }.exceptionOrNull()

        assertTrue(error is HttpException)
        assertEquals(403, (error as HttpException).code())
    }

    @Test
    fun crear_enviaLosDatosSinEspaciosYConElCodigoDeRol() = runTest {
        coEvery { api.crearUsuario(any()) } returns dtoCreado

        repositorio.crear("  Pedro Soto ", " pedro@kaiju.cl ", "clave1234", Rol.VENDEDOR)

        coVerify(exactly = 1) {
            api.crearUsuario(UsuarioRequest("Pedro Soto", "pedro@kaiju.cl", "clave1234", "VENDEDOR"))
        }
    }

    @Test
    fun crear_encargadoUsaElCodigoDelBackend() = runTest {
        coEvery { api.crearUsuario(any()) } returns dtoCreado

        repositorio.crear("Ana Pérez", "ana@kaiju.cl", "clave1234", Rol.ENCARGADO_INVENTARIO)

        coVerify { api.crearUsuario(match { it.rol == "ENCARGADO" }) }
    }

    @Test
    fun actualizar_sinClave_enviaClaveNula() = runTest {
        coEvery { api.actualizarUsuario(any(), any()) } returns dtoCreado

        repositorio.actualizar(7L, " Ana Pérez ", " ana@kaiju.cl ", null, Rol.ADMINISTRADOR)

        coVerify(exactly = 1) {
            api.actualizarUsuario(7L, UsuarioUpdateRequest("Ana Pérez", "ana@kaiju.cl", null, "ADMIN"))
        }
    }

    @Test
    fun actualizar_conClave_laEnvia() = runTest {
        coEvery { api.actualizarUsuario(any(), any()) } returns dtoCreado

        repositorio.actualizar(7L, "Ana Pérez", "ana@kaiju.cl", "nuevaClave1", Rol.VENDEDOR)

        coVerify {
            api.actualizarUsuario(7L, UsuarioUpdateRequest("Ana Pérez", "ana@kaiju.cl", "nuevaClave1", "VENDEDOR"))
        }
    }

    @Test
    fun eliminar_respuestaExitosa_noLanzaError() = runTest {
        coEvery { api.eliminarUsuario(5L) } returns Response.success(Unit)

        repositorio.eliminar(5L)

        coVerify(exactly = 1) { api.eliminarUsuario(5L) }
    }

    @Test
    fun eliminar_respuestaConError_lanzaHttpException() = runTest {
        coEvery { api.eliminarUsuario(5L) } returns
            Response.error(409, "".toResponseBody(null))

        val error = runCatching { repositorio.eliminar(5L) }.exceptionOrNull()

        assertTrue(error is HttpException)
        assertEquals(409, (error as HttpException).code())
    }
}
