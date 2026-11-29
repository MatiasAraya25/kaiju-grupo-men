package com.example.kaijugrupomen.model

enum class Rol(val etiqueta: String, val codigoBackend: String) {
    ADMINISTRADOR("Administrador", "ADMIN"),
    VENDEDOR("Personal de venta", "VENDEDOR"),
    ENCARGADO_INVENTARIO("Encargado de inventario", "ENCARGADO")
}

data class Usuario(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol
)
