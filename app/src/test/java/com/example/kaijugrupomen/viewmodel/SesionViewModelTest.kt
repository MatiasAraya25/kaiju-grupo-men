package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.FormularioLoginEstado
import com.example.kaijugrupomen.model.ResultadoLogin
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {


    private val repositorio = mockk<UsuarioRepository>(relaxed = true)
    private lateinit var viewModel: SesionViewModel

    private val admin = Usuario(1L, "Matías", "admin@kaiju.cl", Rol.ADMINISTRADOR)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = SesionViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginCorrecto_guardaElUsuarioActivo() {
        coEvery { repositorio.iniciarSesion("admin@kaiju.cl", "clave1234") } returns ResultadoLogin.Exito(admin)

        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals(admin, viewModel.usuarioActivo.value)
        assertNull(viewModel.formulario.value.errorLogin)
    }

    @Test
    fun loginRechazado_muestraErrorYNoIniciaSesion() {
        coEvery { repositorio.iniciarSesion(any(), any()) } returns ResultadoLogin.Error("Correo o contraseña incorrectos")

        viewModel.actualizarEmail("noexiste@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertNull(viewModel.usuarioActivo.value)
        assertEquals("Correo o contraseña incorrectos", viewModel.formulario.value.errorLogin)
    }

    @Test
    fun camposVacios_noLlamaAlBackend() {
        viewModel.ingresar()

        assertNotNull(viewModel.formulario.value.errorEmail)
        assertNotNull(viewModel.formulario.value.errorClave)
        coVerify(exactly = 0) { repositorio.iniciarSesion(any(), any()) }
    }

    @Test
    fun correoSinArroba_muestraErrorYNoLlamaAlBackend() {
        viewModel.actualizarEmail("adminkaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals("Correo inválido", viewModel.formulario.value.errorEmail)
        assertNull(viewModel.formulario.value.errorClave)
        coVerify(exactly = 0) { repositorio.iniciarSesion(any(), any()) }
    }

    @Test
    fun soloFaltaLaClave_muestraErrorSoloEnLaClave() {
        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.ingresar()

        assertNull(viewModel.formulario.value.errorEmail)
        assertEquals("Ingresa tu contraseña", viewModel.formulario.value.errorClave)
        coVerify(exactly = 0) { repositorio.iniciarSesion(any(), any()) }
    }

    @Test
    fun loginVendedor_guardaElRolQueEntregaElBackend() {
        val vendedor = Usuario(3L, "Vendedor", "vendedor@kaiju.cl", Rol.VENDEDOR)
        coEvery { repositorio.iniciarSesion("vendedor@kaiju.cl", "clave1234") } returns ResultadoLogin.Exito(vendedor)

        viewModel.actualizarEmail("vendedor@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals(Rol.VENDEDOR, viewModel.usuarioActivo.value?.rol)
    }

    @Test
    fun loginEncargado_guardaElRolQueEntregaElBackend() {
        val encargado = Usuario(4L, "Encargado", "encargado@kaiju.cl", Rol.ENCARGADO_INVENTARIO)
        coEvery { repositorio.iniciarSesion("encargado@kaiju.cl", "clave1234") } returns ResultadoLogin.Exito(encargado)

        viewModel.actualizarEmail("encargado@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals(Rol.ENCARGADO_INVENTARIO, viewModel.usuarioActivo.value?.rol)
    }

    @Test
    fun loginCorrecto_limpiaElFormulario() {
        coEvery { repositorio.iniciarSesion(any(), any()) } returns ResultadoLogin.Exito(admin)

        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals(FormularioLoginEstado(), viewModel.formulario.value)
    }

    @Test
    fun sinConexion_muestraElMensajeYTerminaLaCarga() {
        coEvery { repositorio.iniciarSesion(any(), any()) } returns ResultadoLogin.Error("No se pudo conectar con el servidor")

        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        assertEquals("No se pudo conectar con el servidor", viewModel.formulario.value.errorLogin)
        assertFalse(viewModel.formulario.value.cargando)
        assertNull(viewModel.usuarioActivo.value)
    }

    @Test
    fun escribirDeNuevo_borraLosErroresAnteriores() {
        coEvery { repositorio.iniciarSesion(any(), any()) } returns ResultadoLogin.Error("Correo o contraseña incorrectos")
        viewModel.ingresar()
        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        viewModel.actualizarEmail("otro@kaiju.cl")
        viewModel.actualizarClave("otra1234")

        assertNull(viewModel.formulario.value.errorEmail)
        assertNull(viewModel.formulario.value.errorClave)
        assertNull(viewModel.formulario.value.errorLogin)
    }

    @Test
    fun cerrarSesion_borraUsuarioYAvisaAlRepositorio() {
        coEvery { repositorio.iniciarSesion(any(), any()) } returns ResultadoLogin.Exito(admin)
        viewModel.actualizarEmail("admin@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.ingresar()

        viewModel.cerrarSesion()

        assertNull(viewModel.usuarioActivo.value)
        assertEquals(FormularioLoginEstado(), viewModel.formulario.value)
        verify { repositorio.cerrarSesion() }
    }
}
