package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.GestionUsuariosRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelTest {

    private val repositorio = mockk<GestionUsuariosRepository>(relaxed = true)
    private lateinit var viewModel: UsuariosViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = UsuariosViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun formularioInvalido_noLlamaAlBackend() {
        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("Al")
        viewModel.actualizarEmail("correo-sin-arroba")
        viewModel.guardarUsuario()

        val estado = viewModel.formulario.value
        assertNotNull(estado.errorNombre)
        assertNotNull(estado.errorEmail)
        assertNotNull(estado.errorClave)
        coVerify(exactly = 0) { repositorio.crear(any(), any(), any(), any()) }
    }

    @Test
    fun usuarioValido_seCreaYSeRecargaLaLista() {
        val vendedor = Usuario(5L, "Pedro Soto", "pedro@kaiju.cl", Rol.VENDEDOR)
        coEvery { repositorio.listar() } returns listOf(vendedor)

        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("Pedro Soto")
        viewModel.actualizarEmail("pedro@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.actualizarRol(Rol.VENDEDOR)
        viewModel.guardarUsuario()

        coVerify(exactly = 1) { repositorio.crear("Pedro Soto", "pedro@kaiju.cl", "clave1234", Rol.VENDEDOR) }
        assertEquals(listOf(vendedor), viewModel.usuarios.value)
        assertTrue(viewModel.guardado.value)
    }
}
