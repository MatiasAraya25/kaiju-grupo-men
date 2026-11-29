package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.ResultadoLogin
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
}
