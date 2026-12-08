
package com.example.kaijugrupomen.viewmodel

import com.example.kaijugrupomen.model.Movimiento
import com.example.kaijugrupomen.model.Producto
import com.example.kaijugrupomen.model.TipoMovimiento
import com.example.kaijugrupomen.repository.InventarioRepository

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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductosViewModelTest {

    private val repositorio = mockk<InventarioRepository>(relaxed = true)

    private lateinit var viewModel: InventarioViewModel

    private val producto = Producto(
        codigo = "K-001",
        nombre = "Polera Samurái",
        descripcion = "Polera de prueba",
        categoria = "Anime",
        tipo = "Polera",
        precio = 15990,
        stockActual = 3,
        stockMinimo = 5,
        detalle = "Talla M"
    )

    private val otroProducto = Producto(
        codigo = "K-002",
        nombre = "Manga Naruto",
        descripcion = "Tomo 1",
        categoria = "Manga",
        tipo = "Manga",
        precio = 8990,
        stockActual = 10,
        stockMinimo = 2
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { repositorio.productos } returns
                flowOf(listOf(producto, otroProducto))

        every { repositorio.movimientos } returns
                flowOf(emptyList())

        viewModel = InventarioViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun completarFormulario(
        codigo: String = "K-003",
        nombre: String = "Figura Goku",
        categoria: String = "Anime",
        precio: String = "12990",
        stockMinimo: String = "3"
    ) {
        viewModel.actualizarCodigo(codigo)
        viewModel.actualizarNombre(nombre)
        viewModel.actualizarDescripcion("Producto de prueba")
        viewModel.actualizarCategoria(categoria)
        viewModel.actualizarPrecio(precio)
        viewModel.actualizarStockMinimo(stockMinimo)
        viewModel.actualizarDetalle("Edición de prueba")
    }

    // 1. Validar formulario vacío

    @Test
    fun formularioVacio_muestraErroresEnTodosLosCamposObligatorios() {
        assertFalse(viewModel.validarFormulario())

        val errores = viewModel.estadoFormulario.value.errores

        assertNotNull(errores.errorCodigo)
        assertNotNull(errores.errorNombre)
        assertNotNull(errores.errorCategoria)
        assertNotNull(errores.errorPrecio)
        assertNotNull(errores.errorStockMinimo)
    }

    // 2. Código duplicado

    @Test
    fun codigoDuplicado_noPermiteGuardar() {
        completarFormulario(codigo = "k-001")

        assertFalse(viewModel.guardarProducto())

        assertEquals(
            "Ya existe un producto con ese código",
            viewModel.estadoFormulario.value.errores.errorCodigo
        )

        coVerify(exactly = 0) {
            repositorio.agregarProducto(any())
        }
    }

    // 3. Precio igual a cero

    @Test
    fun precioCero_noPermiteGuardar() {
        completarFormulario(precio = "0")

        assertFalse(viewModel.guardarProducto())

        assertEquals(
            "El precio debe ser mayor a cero",
            viewModel.estadoFormulario.value.errores.errorPrecio
        )

        coVerify(exactly = 0) {
            repositorio.agregarProducto(any())
        }
    }

    // 4. Stock mínimo negativo

    @Test
    fun stockMinimoNegativo_noPermiteGuardar() {
        completarFormulario(stockMinimo = "-1")

        assertFalse(viewModel.guardarProducto())

        assertEquals(
            "El stock mínimo no puede ser negativo",
            viewModel.estadoFormulario.value.errores.errorStockMinimo
        )

        coVerify(exactly = 0) {
            repositorio.agregarProducto(any())
        }
    }

    // 5. Guardar producto nuevo

    @Test
    fun productoValido_seAgregaAlRepositorioYSeLimpiaFormulario() {
        completarFormulario()

        assertTrue(viewModel.guardarProducto())

        coVerify(exactly = 1) {
            repositorio.agregarProducto(
                match {
                    it.codigo == "K-003" &&
                            it.nombre == "Figura Goku" &&
                            it.precio == 12990 &&
                            it.stockActual == 0
                }
            )
        }

        assertEquals(
            "",
            viewModel.estadoFormulario.value.codigo
        )
    }

    // 6. Preparar edición

    @Test
    fun prepararEdicion_cargaLosDatosDelProducto() {
        viewModel.prepararEdicion(producto)

        val estado = viewModel.estadoFormulario.value

        assertEquals("K-001", estado.codigo)
        assertEquals("Polera Samurái", estado.nombre)
        assertEquals("15990", estado.precio)
        assertTrue(estado.modoEdicion)
    }

    // 7. Editar producto conservando stock

    @Test
    fun editarProducto_conservaStockYActualizaDatos() {
        viewModel.prepararEdicion(producto)

        viewModel.actualizarNombre("Polera Samurái edición")
        viewModel.actualizarPrecio("17990")

        assertTrue(viewModel.guardarProducto())

        coVerify(exactly = 1) {
            repositorio.actualizarProducto(
                match {
                    it.codigo == "K-001" &&
                            it.nombre == "Polera Samurái edición" &&
                            it.precio == 17990 &&
                            it.stockActual == 3
                }
            )
        }
    }

    // 8. Limpiar formulario

    @Test
    fun limpiarFormulario_restableceLosCampos() {
        completarFormulario()

        viewModel.limpiarFormulario()

        assertEquals(
            "",
            viewModel.estadoFormulario.value.codigo
        )

        assertEquals(
            "",
            viewModel.estadoFormulario.value.nombre
        )

        assertFalse(
            viewModel.estadoFormulario.value.modoEdicion
        )
    }

    // 9. Buscar productos por nombre y código

    @Test
    fun filtrarProductos_buscaPorNombreOCodigo() {
        val porNombre = viewModel.filtrarProductos(
            listOf(producto, otroProducto),
            "samurái",
            null
        )

        val porCodigo = viewModel.filtrarProductos(
            listOf(producto, otroProducto),
            "K-002",
            null
        )

        assertEquals(listOf(producto), porNombre)
        assertEquals(listOf(otroProducto), porCodigo)
    }

    // 10. Filtrar por categoría y combinar filtros

    @Test
    fun filtrarProductos_filtraPorCategoriaYCombinaTextoCategoria() {
        val porCategoria = viewModel.filtrarProductos(
            listOf(producto, otroProducto),
            "",
            "Manga"
        )

        val combinado = viewModel.filtrarProductos(
            listOf(producto, otroProducto),
            "polera",
            "Anime"
        )

        assertEquals(listOf(otroProducto), porCategoria)
        assertEquals(listOf(producto), combinado)
    }

    // 11. Comprobar alertas de stock

    @Test
    fun enAlerta_comparaStockConMinimoIncluyendoIgualdad() {
        val bajo = producto.copy(
            stockActual = 2,
            stockMinimo = 5
        )

        val igual = producto.copy(
            stockActual = 5,
            stockMinimo = 5
        )

        val sobre = producto.copy(
            stockActual = 6,
            stockMinimo = 5
        )

        assertTrue(viewModel.enAlerta(bajo))
        assertTrue(viewModel.enAlerta(igual))
        assertFalse(viewModel.enAlerta(sobre))
    }

    // 12. Consultar historial por producto

    @Test
    fun historialDe_filtraSoloLosMovimientosDelProducto() {
        val movimiento1 = Movimiento(
            codigoProducto = "K-001",
            tipo = TipoMovimiento.ENTRADA,
            cantidad = 4,
            motivo = "Reposición",
            fecha = "2026-12-01 10:00",
            usuario = "Natanael"
        )

        val movimiento2 = movimiento1.copy(
            id = 2,
            codigoProducto = "K-002"
        )

        val resultado = viewModel.historialDe(
            "K-001",
            listOf(movimiento1, movimiento2)
        )

        assertEquals(listOf(movimiento1), resultado)
    }

    // 13. Texto de reposición con productos en alerta

    @Test
    fun textoReposicion_muestraProductosEnAlerta() {
        val texto = viewModel.textoReposicion(
            listOf(producto, otroProducto)
        )

        assertTrue(texto.contains("K-001"))
        assertTrue(texto.contains("Polera Samurái"))
        assertFalse(texto.contains("K-002"))
    }

    // 14. Texto de reposición sin alertas

    @Test
    fun textoReposicion_sinAlertasMuestraMensajeVacio() {
        val texto = viewModel.textoReposicion(
            listOf(otroProducto)
        )

        assertEquals(
            "Kaiju: no hay productos para reponer.",
            texto
        )
    }
}
