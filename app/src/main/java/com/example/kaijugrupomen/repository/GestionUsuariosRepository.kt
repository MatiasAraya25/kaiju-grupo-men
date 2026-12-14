package com.example.kaijugrupomen.repository

import com.example.kaijugrupomen.data.model.UsuarioRequest
import com.example.kaijugrupomen.data.model.UsuarioUpdateRequest
import com.example.kaijugrupomen.data.model.aUsuario
import com.example.kaijugrupomen.data.remote.BackendApi
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import retrofit2.HttpException

class GestionUsuariosRepository(private val api: BackendApi) {

    // El backend hace baja lógica: el usuario eliminado sigue llegando con activo = false.
    suspend fun listar(): List<Usuario> =
        api.listarUsuarios().filter { it.activo }.mapNotNull { it.aUsuario() }

    suspend fun crear(
        nombre: String,
        email: String,
        clave: String,
        rol: Rol
    ) {
        api.crearUsuario(
            UsuarioRequest(
                nombre.trim(),
                email.trim(),
                clave,
                rol.codigoBackend
            )
        )
    }

    suspend fun actualizar(
        id: Long,
        nombre: String,
        email: String,
        clave: String?,
        rol: Rol
    ) {
        api.actualizarUsuario(
            id,
            UsuarioUpdateRequest(
                nombre.trim(),
                email.trim(),
                clave,
                rol.codigoBackend
            )
        )
    }

    suspend fun eliminar(id: Long) {
        val respuesta = api.eliminarUsuario(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}

