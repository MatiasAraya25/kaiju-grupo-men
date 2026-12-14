package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.data.model.LoginRequest
import com.example.kaijugrupomen.data.model.LoginResponse
import com.example.kaijugrupomen.data.model.UsuarioDto
import com.example.kaijugrupomen.data.remote.BackendApi
import com.example.kaijugrupomen.data.remote.BackendClient
import com.example.kaijugrupomen.model.ResultadoLogin
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class UsuarioRepositoryTest {

    private val api = mockk<BackendApi>()
    private lateinit var repositorio: UsuarioRepository

    private fun respuesta(rol: String) = LoginResponse(
        token = "token-de-prueba",
        usuario = UsuarioDto(7L, "Prueba", "prueba@kaiju.cl", rol, true)
    )

    private fun errorHttp(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    @Before
    fun preparar() {
        BackendClient.token = null
        repositorio = UsuarioRepository(api)
    }

    @After
    fun limpiar() {
        BackendClient.token = null
    }

    @Test
    fun loginAdmin_devuelveUsuarioAdministradorYGuardaToken() = runTest {
        coEvery { api.login(any()) } returns respuesta("ADMIN")

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(
            ResultadoLogin.Exito(Usuario(7L, "Prueba", "prueba@kaiju.cl", Rol.ADMINISTRADOR)),
            resultado
        )
        assertEquals("token-de-prueba", BackendClient.token)
    }

    @Test
    fun loginEncargado_mapeaElRolDelBackend() = runTest {
        coEvery { api.login(any()) } returns respuesta("ENCARGADO")

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(Rol.ENCARGADO_INVENTARIO, (resultado as ResultadoLogin.Exito).usuario.rol)
    }

    @Test
    fun loginVendedor_mapeaElRolDelBackend() = runTest {
        coEvery { api.login(any()) } returns respuesta("VENDEDOR")

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(Rol.VENDEDOR, (resultado as ResultadoLogin.Exito).usuario.rol)
    }

    @Test
    fun rolSinPerfilKaiju_seRechazaYNoGuardaToken() = runTest {
        coEvery { api.login(any()) } returns respuesta("CLIENTE")

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(ResultadoLogin.Error("Tu cuenta no tiene un perfil de Kaiju"), resultado)
        assertNull(BackendClient.token)
    }

    @Test
    fun correoConEspacios_seEnviaSinEspacios() = runTest {
        coEvery { api.login(any()) } returns respuesta("ADMIN")

        repositorio.iniciarSesion("  prueba@kaiju.cl ", "clave1234")

        coVerify { api.login(LoginRequest("prueba@kaiju.cl", "clave1234")) }
    }

    @Test
    fun error401_muestraCredencialesIncorrectas() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401)

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "mala")

        assertEquals(ResultadoLogin.Error("Correo o contraseña incorrectos"), resultado)
        assertNull(BackendClient.token)
    }

    @Test
    fun error429_muestraDemasiadosIntentos() = runTest {
        coEvery { api.login(any()) } throws errorHttp(429)

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(ResultadoLogin.Error("Demasiados intentos, espera un momento"), resultado)
    }

    @Test
    fun error500_muestraErrorDelServidorConElCodigo() = runTest {
        coEvery { api.login(any()) } throws errorHttp(500)

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(ResultadoLogin.Error("Error del servidor (500)"), resultado)
    }

    @Test
    fun sinConexion_muestraQueNoSePudoConectar() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        val resultado = repositorio.iniciarSesion("prueba@kaiju.cl", "clave1234")

        assertEquals(ResultadoLogin.Error("No se pudo conectar con el servidor"), resultado)
    }

    @Test
    fun cerrarSesion_borraElToken() {
        BackendClient.token = "token-de-prueba"

        repositorio.cerrarSesion()

        assertNull(BackendClient.token)
    }
}
