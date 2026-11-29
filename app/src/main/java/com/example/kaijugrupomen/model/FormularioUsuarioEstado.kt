package com.example.kaijugrupomen.model

data class FormularioUsuarioEstado(
    val idEditando: Long? = null,
    val nombre: String = "",
    val email: String = "",
    val clave: String = "",
    val rol: Rol = Rol.VENDEDOR,
    val errorNombre: String? = null,
    val errorEmail: String? = null,
    val errorClave: String? = null
)