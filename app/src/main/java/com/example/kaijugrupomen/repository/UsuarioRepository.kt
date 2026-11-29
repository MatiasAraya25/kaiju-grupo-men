package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.data.model.LoginRequest
import com.example.kaijugrupomen.data.model.aUsuario
import com.example.kaijugrupomen.data.remote.BackendApi
import com.example.kaijugrupomen.data.remote.BackendClient
import com.example.kaijugrupomen.model.ResultadoLogin
import retrofit2.HttpException
import java.io.IOException

class UsuarioRepository(private val api: BackendApi) {

    suspend fun iniciarSesion(email: String, clave: String): ResultadoLogin {
        return try {
            val respuesta = api.login(LoginRequest(email.trim(), clave))
            val usuario = respuesta.usuario.aUsuario()
                ?: return ResultadoLogin.Error("Tu cuenta no tiene un perfil de Kaiju")
            BackendClient.token = respuesta.token
            ResultadoLogin.Exito(usuario)
        } catch (e: HttpException) {
            when (e.code()) {
                401 -> ResultadoLogin.Error("Correo o contraseña incorrectos")
                429 -> ResultadoLogin.Error("Demasiados intentos, espera un momento")
                else -> ResultadoLogin.Error("Error del servidor (${e.code()})")
            }
        } catch (e: IOException) {
            ResultadoLogin.Error("No se pudo conectar con el servidor")
        }
    }

    fun cerrarSesion() {
        BackendClient.token = null
    }
}
