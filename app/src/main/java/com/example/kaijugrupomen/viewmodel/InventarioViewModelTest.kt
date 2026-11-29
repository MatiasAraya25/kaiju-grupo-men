
package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.Producto
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.TipoMovimiento
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.InventarioRepository
import io.mockk.any
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
