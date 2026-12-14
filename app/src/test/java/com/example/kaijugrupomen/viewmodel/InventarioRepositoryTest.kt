package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.model.Movimiento
import com.example.kaijugrupomen.model.Producto
import com.example.kaijugrupomen.model.TipoMovimiento

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class InventarioRepositoryTest {

    private val productoDao = mockk<ProductoDao>(relaxed = true)
    private val movimientoDao = mockk<MovimientoDao>(relaxed = true)

    private lateinit var repositorio: InventarioRepository

    private val producto = Producto(
        codigo = "K-001",
        nombre = "Polera Samurái",
        descripcion = "",
        categoria = "Anime",
        tipo = "Polera",
        precio = 15990,
        stockActual = 3,
        stockMinimo = 5
    )

    @Before
    fun preparar() {
        every {
            productoDao.obtenerTodos()
        } returns flowOf(emptyList())

        every {
            movimientoDao.obtenerTodos()
        } returns flowOf(emptyList())

        repositorio = InventarioRepository(
            productoDao,
            movimientoDao
        )
    }

    @Test
    fun productosExponeElFlowDelDao() = runTest {
        every {
            productoDao.obtenerTodos()
        } returns flowOf(listOf(producto))

        val repo = InventarioRepository(
            productoDao,
            movimientoDao
        )

        assertEquals(
            listOf(producto),
            repo.productos.first()
        )
    }

    @Test
    fun movimientosExponeElFlowDelDao() = runTest {

        val movimiento = Movimiento(
            codigoProducto = "K-001",
            tipo = TipoMovimiento.ENTRADA,
            cantidad = 5,
            motivo = "Reposición",
            fecha = "2026-12-01 10:00",
            usuario = "Natanael"
        )

        every {
            movimientoDao.obtenerTodos()
        } returns flowOf(listOf(movimiento))

        val repo = InventarioRepository(
            productoDao,
            movimientoDao
        )

        assertEquals(
            listOf(movimiento),
            repo.movimientos.first()
        )
    }

    @Test
    fun cargarDatosIniciales_conBaseVaciaInsertaProductosYMovimientosIniciales() =
        runTest {

            coEvery {
                productoDao.contar()
            } returns 0

            repositorio.cargarDatosIniciales()

            coVerify(exactly = 1) {
                productoDao.insertarTodos(DatosDePrueba.productos)
            }

            coVerify(exactly = 1) {
                movimientoDao.insertarTodos(DatosDePrueba.movimientos)
            }

            coVerify(exactly = 0) {
                productoDao.insertarFaltantes(any())
            }
        }

    @Test
    fun cargarDatosIniciales_conProductosExistentesSoloInsertaFaltantes() =
        runTest {

            coEvery {
                productoDao.contar()
            } returns 4

            repositorio.cargarDatosIniciales()

            coVerify(exactly = 1) {
                productoDao.insertarFaltantes(DatosDePrueba.productos)
            }

            coVerify(exactly = 0) {
                productoDao.insertarTodos(any<List<Producto>>())
            }

            coVerify(exactly = 0) {
                movimientoDao.insertarTodos(any<List<Movimiento>>())
            }
        }

    @Test
    fun agregarProducto_delegaEnProductoDao() = runTest {

        repositorio.agregarProducto(producto)

        coVerify(exactly = 1) {
            productoDao.insertar(producto)
        }
    }

    @Test
    fun actualizarProducto_delegaEnProductoDao() = runTest {

        repositorio.actualizarProducto(producto)

        coVerify(exactly = 1) {
            productoDao.actualizar(producto)
        }
    }

    @Test
    fun registrarMovimiento_guardaMovimientoYActualizaStock() = runTest {

        val movimiento = Movimiento(
            codigoProducto = "K-001",
            tipo = TipoMovimiento.ENTRADA,
            cantidad = 7,
            motivo = "Reposición",
            fecha = "2026-12-01 10:00",
            usuario = "Natanael"
        )

        repositorio.registrarMovimiento(
            movimiento = movimiento,
            nuevoStock = 10
        )

        coVerifyOrder {
            movimientoDao.insertar(movimiento)
            productoDao.actualizarStock("K-001", 10)
        }
    }
}
