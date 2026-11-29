package com.example.kaijugrupomen.model

data class FormularioLoginEstado(
    val email: String = "",
    val clave: String = "",
    val errorEmail: String? = null,
    val errorClave: String? = null,
    val errorLogin: String? = null,
    val cargando: Boolean = false
)
