package com.example.kaijugrupomen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.kaijugrupomen.data.model.LoginRequest
import com.example.kaijugrupomen.data.model.LoginResponse
import com.example.kaijugrupomen.data.model.UsuarioDto
import com.example.kaijugrupomen.data.model.UsuarioRequest
import com.example.kaijugrupomen.data.model.UsuarioUpdateRequest
import com.example.kaijugrupomen.data.remote.BackendApi
import com.example.kaijugrupomen.repository.UsuarioRepository
import com.example.kaijugrupomen.ui.screen.PantallaLogin
import com.example.kaijugrupomen.viewmodel.SesionViewModel
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import retrofit2.Response

@RunWith(AndroidJUnit4::class)
class PantallaLoginTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    private val apiQueRechaza = object : BackendApi {
        override suspend fun login(datos: LoginRequest): LoginResponse =
            throw HttpException(Response.error<LoginResponse>(401, "".toResponseBody()))

        override suspend fun listarUsuarios(): List<UsuarioDto> = emptyList()

        override suspend fun crearUsuario(datos: UsuarioRequest): UsuarioDto = error("No se usa en esta prueba")

        override suspend fun actualizarUsuario(id: Long, datos: UsuarioUpdateRequest): UsuarioDto =
            error("No se usa en esta prueba")

        override suspend fun eliminarUsuario(id: Long): Response<Unit> = Response.success(Unit)
    }

    @Test
    fun camposVacios_muestranLosErrores() {
        val viewModel = SesionViewModel(UsuarioRepository(apiQueRechaza))
        reglaCompose.setContent { PantallaLogin(viewModel = viewModel, onIngresoExitoso = {}) }

        reglaCompose.onNodeWithText("Ingresar").performClick()

        reglaCompose.onNodeWithText("Ingresa tu correo").assertIsDisplayed()
        reglaCompose.onNodeWithText("Ingresa tu contraseña").assertIsDisplayed()
    }

    @Test
    fun credencialesIncorrectas_muestranMensajeYNoEntra() {
        var entro = false
        val viewModel = SesionViewModel(UsuarioRepository(apiQueRechaza))
        reglaCompose.setContent { PantallaLogin(viewModel = viewModel, onIngresoExitoso = { entro = true }) }

        reglaCompose.onNodeWithText("Correo").performTextInput("noexiste@kaiju.cl")
        reglaCompose.onNodeWithText("Contraseña").performTextInput("clave1234")
        Espresso.closeSoftKeyboard()
        reglaCompose.onNodeWithText("Ingresar").performClick()

        reglaCompose.waitUntil(timeoutMillis = 5_000) {
            reglaCompose.onAllNodesWithText("Correo o contraseña incorrectos").fetchSemanticsNodes().isNotEmpty()
        }
        reglaCompose.onNodeWithText("Correo o contraseña incorrectos").assertExists()
        assertFalse(entro)
    }
}