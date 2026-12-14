
package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.FormularioMovimientoEstado
import com.example.kaijugrupomen.model.Movimiento
import com.example.kaijugrupomen.model.Producto
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.TipoMovimiento
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.InventarioRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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

@OptIn(ExperimentalCoroutinesApi::class)
class InventarioViewModelTest {

    private val repositorio = mockk<InventarioRepository>(relaxed = true)
    private lateinit var viewModel: InventarioViewModel

    private val polera = Producto(
        "K-001",
        "Polera Samurái",
        "",
        "Anime",
        "Polera",
        15990,
        3,
        5
    )

    private val vendedor = Usuario(
        2L,
        "Vendedor",
        "vendedor@kaiju.cl",
        Rol.VENDEDOR
    )

    private val admin = Usuario(
        1L,
        "Admin",
        "admin@kaiju.cl",
        Rol.ADMINISTRADOR
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { repositorio.productos } returns flowOf(listOf(polera))
        every { repositorio.movimientos } returns flowOf(emptyList())

        viewModel = InventarioViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun salidaMayorAlStock_seRechazaYNoSeGuarda() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.actualizarCantidad("10")

        val registrado = viewModel.registrarMovimiento(vendedor)

        assertFalse(registrado)

        assertEquals(
            "No puedes sacar más de 3 unidades",
            viewModel.estadoMovimiento.value.errores.errorCantidad
        )

        coVerify(exactly = 0) {
            repositorio.registrarMovimiento(any(), any())
        }
    }

    @Test
    fun alCrearse_cargaLosDatosIniciales() {
        coVerify(exactly = 1) { repositorio.cargarDatosIniciales() }
    }

    @Test
    fun tiposPermitidos_administradorSoloEntradasYAjustes() {
        assertEquals(
            listOf(TipoMovimiento.ENTRADA, TipoMovimiento.AJUSTE),
            viewModel.tiposPermitidos(Rol.ADMINISTRADOR)
        )
    }

    @Test
    fun tiposPermitidos_vendedorSoloSalidas() {
        assertEquals(
            listOf(TipoMovimiento.SALIDA_VENTA, TipoMovimiento.SALIDA_CONSUMO),
            viewModel.tiposPermitidos(Rol.VENDEDOR)
        )
    }

    @Test
    fun tiposPermitidos_encargadoTodosLosTipos() {
        assertEquals(
            TipoMovimiento.entries.toSet(),
            viewModel.tiposPermitidos(Rol.ENCARGADO_INVENTARIO).toSet()
        )
    }

    @Test
    fun vendedorNoPuedeRegistrarEntrada() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.ENTRADA)
        viewModel.actualizarCantidad("5")

        val registrado = viewModel.registrarMovimiento(vendedor)

        assertFalse(registrado)
        assertEquals(
            "Tu perfil no puede registrar este tipo",
            viewModel.estadoMovimiento.value.errores.errorTipo
        )
        coVerify(exactly = 0) { repositorio.registrarMovimiento(any(), any()) }
    }

    @Test
    fun vendedorNoPuedeRegistrarAjuste() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.AJUSTE)
        viewModel.actualizarCantidad("5")
        viewModel.actualizarMotivo("Conteo")

        assertFalse(viewModel.validarMovimiento(Rol.VENDEDOR))
        assertEquals(
            "Tu perfil no puede registrar este tipo",
            viewModel.estadoMovimiento.value.errores.errorTipo
        )
    }

    @Test
    fun administradorNoPuedeRegistrarSalida() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.actualizarCantidad("1")

        assertFalse(viewModel.validarMovimiento(Rol.ADMINISTRADOR))
        assertEquals(
            "Tu perfil no puede registrar este tipo",
            viewModel.estadoMovimiento.value.errores.errorTipo
        )
    }

    @Test
    fun formularioVacio_muestraErrorEnProductoTipoYCantidad() {
        assertFalse(viewModel.validarMovimiento(Rol.ENCARGADO_INVENTARIO))

        val errores = viewModel.estadoMovimiento.value.errores
        assertEquals("Debes elegir un producto", errores.errorProducto)
        assertEquals("Debes elegir el tipo de movimiento", errores.errorTipo)
        assertEquals("La cantidad es obligatoria", errores.errorCantidad)
        assertNull(errores.errorMotivo)
    }

    @Test
    fun cantidadNoNumerica_seRechaza() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.ENTRADA)
        viewModel.actualizarCantidad("dos")

        assertFalse(viewModel.validarMovimiento(Rol.ADMINISTRADOR))
        assertEquals(
            "La cantidad debe ser un número entero",
            viewModel.estadoMovimiento.value.errores.errorCantidad
        )
    }

    @Test
    fun cantidadCero_seRechaza() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.ENTRADA)
        viewModel.actualizarCantidad("0")

        assertFalse(viewModel.validarMovimiento(Rol.ADMINISTRADOR))
        assertEquals(
            "La cantidad debe ser mayor a cero",
            viewModel.estadoMovimiento.value.errores.errorCantidad
        )
    }

    @Test
    fun cantidadNegativa_seRechaza() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.actualizarCantidad("-2")

        assertFalse(viewModel.validarMovimiento(Rol.VENDEDOR))
        assertEquals(
            "La cantidad debe ser mayor a cero",
            viewModel.estadoMovimiento.value.errores.errorCantidad
        )
    }

    @Test
    fun entradaValida_sumaStockYGuardaElResponsable() {
        val capturado = slot<Movimiento>()
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.ENTRADA)
        viewModel.actualizarCantidad(" 5 ")

        val registrado = viewModel.registrarMovimiento(admin)

        assertTrue(registrado)
        coVerify(exactly = 1) { repositorio.registrarMovimiento(capture(capturado), 8) }
        assertEquals("K-001", capturado.captured.codigoProducto)
        assertEquals(TipoMovimiento.ENTRADA, capturado.captured.tipo)
        assertEquals(5, capturado.captured.cantidad)
        assertEquals("Entrada", capturado.captured.motivo)
        assertEquals("Admin", capturado.captured.usuario)
        assertTrue(capturado.captured.fecha.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")))
        assertEquals(
            "Entrada registrada. Polera Samurái queda con 8 u.",
            viewModel.mensajeMovimiento.value
        )
        assertEquals(
            FormularioMovimientoEstado(codigoProducto = "K-001"),
            viewModel.estadoMovimiento.value
        )
    }

    @Test
    fun salidaPorVentaValida_restaStock() {
        val capturado = slot<Movimiento>()
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.actualizarCantidad("2")

        val registrado = viewModel.registrarMovimiento(vendedor)

        assertTrue(registrado)
        coVerify(exactly = 1) { repositorio.registrarMovimiento(capture(capturado), 1) }
        assertEquals("Vendedor", capturado.captured.usuario)
        assertEquals(TipoMovimiento.SALIDA_VENTA, capturado.captured.tipo)
    }

    @Test
    fun salidaPorTodoElStock_dejaElStockEnCero() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.SALIDA_CONSUMO)
        viewModel.actualizarCantidad("3")

        val registrado = viewModel.registrarMovimiento(vendedor)

        assertTrue(registrado)
        coVerify(exactly = 1) { repositorio.registrarMovimiento(any(), 0) }
    }

    @Test
    fun ajusteConMotivo_fijaElStockYGuardaElMotivo() {
        val capturado = slot<Movimiento>()
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.AJUSTE)
        viewModel.actualizarCantidad("8")
        viewModel.actualizarMotivo("  Conteo físico  ")

        val registrado = viewModel.registrarMovimiento(admin)

        assertTrue(registrado)
        coVerify(exactly = 1) { repositorio.registrarMovimiento(capture(capturado), 8) }
        assertEquals("Conteo físico", capturado.captured.motivo)
        assertEquals(TipoMovimiento.AJUSTE, capturado.captured.tipo)
    }

    @Test
    fun codigoLeidoExistente_seleccionaElProducto() {
        viewModel.codigoLeido(" k-001 ")

        assertEquals("K-001", viewModel.estadoMovimiento.value.codigoProducto)
        assertEquals("Producto seleccionado: Polera Samurái", viewModel.mensajeMovimiento.value)
    }

    @Test
    fun codigoLeidoInexistente_avisaYNoSelecciona() {
        viewModel.codigoLeido("X-999")

        assertEquals("", viewModel.estadoMovimiento.value.codigoProducto)
        assertEquals(
            "El código \"X-999\" no corresponde a ningún producto.",
            viewModel.mensajeMovimiento.value
        )
    }

    @Test
    fun escaneoNoDisponible_pideElegirManualmente() {
        viewModel.escaneoNoDisponible()

        assertEquals(
            "Sin acceso a la cámara. Elige el producto manualmente.",
            viewModel.mensajeMovimiento.value
        )
    }

    @Test
    fun cambiarDeTipo_borraElMensajeAnterior() {
        viewModel.escaneoNoDisponible()

        viewModel.seleccionarTipo(TipoMovimiento.ENTRADA)

        assertNull(viewModel.mensajeMovimiento.value)
    }

    @Test
    fun ajusteSinMotivo_seRechaza() {
        viewModel.seleccionarProductoMovimiento("K-001")
        viewModel.seleccionarTipo(TipoMovimiento.AJUSTE)
        viewModel.actualizarCantidad("8")

        val registrado = viewModel.registrarMovimiento(admin)

        assertFalse(registrado)

        assertEquals(
            "El motivo es obligatorio en un ajuste",
            viewModel.estadoMovimiento.value.errores.errorMotivo
        )

        coVerify(exactly = 0) {
            repositorio.registrarMovimiento(any(), any())
        }
    }
}
