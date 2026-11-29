package com.example.kaijugrupomen.data.model

import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario

data class LoginRequest(val email: String, val clave: String)

data class LoginResponse(val token: String, val usuario: UsuarioDto)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
    val activo: Boolean
)

data class UsuarioRequest(
    val nombre: String,
    val email: String,
    val clave: String,
    val rol: String
)

data class UsuarioUpdateRequest(
    val nombre: String,
    val email: String,
    val clave: String?,
    val rol: String?
)

fun UsuarioDto.aUsuario(): Usuario? {
    val rolKaiju = Rol.entries.find { it.codigoBackend == rol } ?: return null
    return Usuario(id, nombre, email, rolKaiju)
}
