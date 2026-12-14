package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.errorHttp
import com.example.kaijugrupomen.model.FormularioUsuarioEstado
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelTest {

    private val repositorio = mockk<GestionUsuariosRepository>(relaxed = true)
    private lateinit var viewModel: UsuariosViewModel

    private val pedro = Usuario(5L, "Pedro Soto", "pedro@kaiju.cl", Rol.VENDEDOR)
    private val ana = Usuario(7L, "Ana Pérez", "ana@kaiju.cl", Rol.ENCARGADO_INVENTARIO)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = UsuariosViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun llenarFormularioValido() {
        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("Pedro Soto")
        viewModel.actualizarEmail("pedro@kaiju.cl")
        viewModel.actualizarClave("clave1234")
        viewModel.actualizarRol(Rol.VENDEDOR)
    }

    // ---------- Pruebas originales ----------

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
        coEvery { repositorio.listar() } returns listOf(pedro)

        llenarFormularioValido()
        viewModel.guardarUsuario()

        coVerify(exactly = 1) { repositorio.crear("Pedro Soto", "pedro@kaiju.cl", "clave1234", Rol.VENDEDOR) }
        assertEquals(listOf(pedro), viewModel.usuarios.value)
        assertTrue(viewModel.guardado.value)
    }

    // ---------- Validaciones por campo ----------

    @Test
    fun nombreVacio_muestraErrorObligatorio() {
        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("   ")

        viewModel.validarFormulario()

        assertEquals("El nombre es obligatorio", viewModel.formulario.value.errorNombre)
    }

    @Test
    fun nombreMuyCorto_muestraErrorDeLargo() {
        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("Al")

        viewModel.validarFormulario()

        assertEquals("El nombre debe tener al menos 3 caracteres", viewModel.formulario.value.errorNombre)
    }

    @Test
    fun nombreConTresCaracteres_esValido() {
        viewModel.nuevoUsuario()
        viewModel.actualizarNombre("Ana")

        viewModel.validarFormulario()

        assertNull(viewModel.formulario.value.errorNombre)
    }

    @Test
    fun correoVacio_muestraErrorObligatorio() {
        viewModel.nuevoUsuario()

        viewModel.validarFormulario()

        assertEquals("El correo es obligatorio", viewModel.formulario.value.errorEmail)
    }

    @Test
    fun correoSinArroba_muestraCorreoInvalido() {
        viewModel.nuevoUsuario()
        viewModel.actualizarEmail("pedro.kaiju.cl")

        viewModel.validarFormulario()

        assertEquals("Correo inválido", viewModel.formulario.value.errorEmail)
    }

    @Test
    fun usuarioNuevoSinClave_muestraErrorObligatorio() {
        viewModel.nuevoUsuario()

        viewModel.validarFormulario()

        assertEquals("La contraseña es obligatoria", viewModel.formulario.value.errorClave)
    }

    @Test
    fun claveCorta_muestraErrorDeLargo() {
        viewModel.nuevoUsuario()
        viewModel.actualizarClave("1234567")

        viewModel.validarFormulario()

        assertEquals("La contraseña debe tener al menos 8 caracteres", viewModel.formulario.value.errorClave)
    }

    @Test
    fun claveConOchoCaracteres_esValida() {
        viewModel.nuevoUsuario()
        viewModel.actualizarClave("12345678")

        viewModel.validarFormulario()

        assertNull(viewModel.formulario.value.errorClave)
    }

    @Test
    fun edicionSinClave_noExigeContrasena() {
        viewModel.prepararEdicion(ana)

        val valido = viewModel.validarFormulario()

        assertTrue(valido)
        assertNull(viewModel.formulario.value.errorClave)
    }

    @Test
    fun edicionConClaveCorta_muestraErrorDeLargo() {
        viewModel.prepararEdicion(ana)
        viewModel.actualizarClave("123")

        val valido = viewModel.validarFormulario()

        assertFalse(valido)
        assertEquals("La contraseña debe tener al menos 8 caracteres", viewModel.formulario.value.errorClave)
    }

    @Test
    fun formularioCompleto_esValido() {
        llenarFormularioValido()

        assertTrue(viewModel.validarFormulario())
    }

    @Test
    fun escribirEnUnCampo_limpiaSuError() {
        viewModel.nuevoUsuario()
        viewModel.validarFormulario()
        assertNotNull(viewModel.formulario.value.errorNombre)
        assertNotNull(viewModel.formulario.value.errorEmail)
        assertNotNull(viewModel.formulario.value.errorClave)

        viewModel.actualizarNombre("Pedro")
        viewModel.actualizarEmail("pedro@kaiju.cl")
        viewModel.actualizarClave("clave1234")

        val estado = viewModel.formulario.value
        assertNull(estado.errorNombre)
        assertNull(estado.errorEmail)
        assertNull(estado.errorClave)
    }

    // ---------- Formulario: nuevo y edición ----------

    @Test
    fun prepararEdicion_cargaLosDatosDelUsuarioSinClave() {
        viewModel.prepararEdicion(ana)

        val estado = viewModel.formulario.value
        assertEquals(7L, estado.idEditando)
        assertEquals("Ana Pérez", estado.nombre)
        assertEquals("ana@kaiju.cl", estado.email)
        assertEquals(Rol.ENCARGADO_INVENTARIO, estado.rol)
        assertEquals("", estado.clave)
    }

    @Test
    fun nuevoUsuario_reiniciaElFormularioYElMensaje() {
        coEvery { repositorio.eliminar(any()) } throws errorHttp(403)
        viewModel.eliminarUsuario(pedro)
        assertNotNull(viewModel.mensaje.value)
        viewModel.prepararEdicion(ana)

        viewModel.nuevoUsuario()

        assertEquals(FormularioUsuarioEstado(), viewModel.formulario.value)
        assertNull(viewModel.mensaje.value)
    }

    @Test
    fun actualizarRol_cambiaElRolDelFormulario() {
        viewModel.nuevoUsuario()

        viewModel.actualizarRol(Rol.ADMINISTRADOR)

        assertEquals(Rol.ADMINISTRADOR, viewModel.formulario.value.rol)
    }

    // ---------- Crear y editar ----------

    @Test
    fun crearUsuario_muestraMensajeDeCreado() {
        coEvery { repositorio.listar() } returns listOf(pedro)
        llenarFormularioValido()

        viewModel.guardarUsuario()

        assertEquals("Usuario creado", viewModel.mensaje.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun editarUsuarioSinClave_enviaClaveNula() {
        coEvery { repositorio.listar() } returns listOf(ana)
        viewModel.prepararEdicion(ana)

        viewModel.guardarUsuario()

        coVerify(exactly = 1) {
            repositorio.actualizar(7L, "Ana Pérez", "ana@kaiju.cl", null, Rol.ENCARGADO_INVENTARIO)
        }
        coVerify(exactly = 0) { repositorio.crear(any(), any(), any(), any()) }
        assertEquals("Usuario actualizado", viewModel.mensaje.value)
        assertTrue(viewModel.guardado.value)
    }

    @Test
    fun editarUsuarioConClaveNueva_laEnvia() {
        coEvery { repositorio.listar() } returns listOf(ana)
        viewModel.prepararEdicion(ana)
        viewModel.actualizarClave("nuevaClave1")

        viewModel.guardarUsuario()

        coVerify(exactly = 1) {
            repositorio.actualizar(7L, "Ana Pérez", "ana@kaiju.cl", "nuevaClave1", Rol.ENCARGADO_INVENTARIO)
        }
    }

    @Test
    fun editarConFormularioInvalido_noLlamaAlBackend() {
        viewModel.prepararEdicion(ana)
        viewModel.actualizarNombre("")

        viewModel.guardarUsuario()

        coVerify(exactly = 0) { repositorio.actualizar(any(), any(), any(), any(), any()) }
        assertFalse(viewModel.guardado.value)
    }

    @Test
    fun confirmarGuardado_apagaLaBandera() {
        coEvery { repositorio.listar() } returns listOf(pedro)
        llenarFormularioValido()
        viewModel.guardarUsuario()
        assertTrue(viewModel.guardado.value)

        viewModel.confirmarGuardado()

        assertFalse(viewModel.guardado.value)
    }

    // ---------- Listar y eliminar ----------

    @Test
    fun cargarUsuarios_cargaLaListaDelBackend() {
        coEvery { repositorio.listar() } returns listOf(pedro, ana)

        viewModel.cargarUsuarios()

        assertEquals(listOf(pedro, ana), viewModel.usuarios.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun eliminarUsuario_loQuitaDeLaListaYAvisa() {
        coEvery { repositorio.listar() } returnsMany listOf(listOf(pedro, ana), listOf(ana))
        viewModel.cargarUsuarios()

        viewModel.eliminarUsuario(pedro)

        coVerify(exactly = 1) { repositorio.eliminar(5L) }
        assertEquals(listOf(ana), viewModel.usuarios.value)
        assertEquals("Usuario eliminado", viewModel.mensaje.value)
        assertFalse(viewModel.cargando.value)
    }

    // ---------- Errores HTTP y sin conexión ----------

    @Test
    fun erroresHttp_muestranElMensajeSegunElCodigo() {
        val esperados = listOf(
            400 to "Datos inválidos, revisa el formulario",
            403 to "No tienes permiso para esta acción",
            409 to "El correo ya está registrado o no puedes hacer eso con tu propia cuenta",
            500 to "Error del servidor (500)"
        )

        for ((codigo, mensaje) in esperados) {
            coEvery { repositorio.eliminar(any()) } throws errorHttp(codigo)

            viewModel.eliminarUsuario(pedro)

            assertEquals("Código $codigo", mensaje, viewModel.mensaje.value)
            assertFalse(viewModel.cargando.value)
        }
    }

    @Test
    fun errorAlCrear_noMarcaGuardadoYMuestraElError() {
        coEvery { repositorio.crear(any(), any(), any(), any()) } throws errorHttp(409)
        llenarFormularioValido()

        viewModel.guardarUsuario()

        assertFalse(viewModel.guardado.value)
        assertEquals(
            "El correo ya está registrado o no puedes hacer eso con tu propia cuenta",
            viewModel.mensaje.value
        )
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun sinConexion_alCargarUsuarios_muestraMensajeDeRed() {
        coEvery { repositorio.listar() } throws IOException("sin red")

        viewModel.cargarUsuarios()

        assertEquals("No se pudo conectar con el servidor", viewModel.mensaje.value)
        assertTrue(viewModel.usuarios.value.isEmpty())
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun sinConexion_alEliminar_noCambiaLaLista() {
        coEvery { repositorio.listar() } returns listOf(pedro, ana)
        viewModel.cargarUsuarios()
        coEvery { repositorio.eliminar(any()) } throws IOException("sin red")

        viewModel.eliminarUsuario(pedro)

        assertEquals("No se pudo conectar con el servidor", viewModel.mensaje.value)
        assertEquals(listOf(pedro, ana), viewModel.usuarios.value)
    }

    @Test
    fun estadoInicial_estaVacioYSinCarga() {
        assertTrue(viewModel.usuarios.value.isEmpty())
        assertFalse(viewModel.cargando.value)
        assertNull(viewModel.mensaje.value)
        assertFalse(viewModel.guardado.value)
    }
}
