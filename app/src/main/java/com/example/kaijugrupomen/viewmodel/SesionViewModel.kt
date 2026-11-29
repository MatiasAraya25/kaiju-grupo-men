package com.example.kaijugrupomen.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kaijugrupomen.model.FormularioLoginEstado
import com.example.kaijugrupomen.model.ResultadoLogin
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SesionViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _formulario = MutableStateFlow(FormularioLoginEstado())
    val formulario: StateFlow<FormularioLoginEstado> = _formulario.asStateFlow()

    private val _usuarioActivo = MutableStateFlow<Usuario?>(null)
    val usuarioActivo: StateFlow<Usuario?> = _usuarioActivo.asStateFlow()

    fun actualizarEmail(valor: String) {
        _formulario.update { it.copy(email = valor, errorEmail = null, errorLogin = null) }
    }

    fun actualizarClave(valor: String) {
        _formulario.update { it.copy(clave = valor, errorClave = null, errorLogin = null) }
    }

    fun ingresar() {
        val estado = _formulario.value
        val errorEmail = when {
            estado.email.isBlank() -> "Ingresa tu correo"
            !estado.email.contains("@") -> "Correo inválido"
            else -> null
        }
        val errorClave = if (estado.clave.isBlank()) "Ingresa tu contraseña" else null

        if (errorEmail != null || errorClave != null) {
            _formulario.update { it.copy(errorEmail = errorEmail, errorClave = errorClave) }
            return
        }

        _formulario.update { it.copy(cargando = true, errorLogin = null) }
        viewModelScope.launch {
            when (val resultado = repositorio.iniciarSesion(estado.email, estado.clave)) {
                is ResultadoLogin.Exito -> {
                    _usuarioActivo.value = resultado.usuario
                    _formulario.value = FormularioLoginEstado()
                }
                is ResultadoLogin.Error -> {
                    _formulario.update { it.copy(cargando = false, errorLogin = resultado.mensaje) }
                }
            }
        }
    }

    fun cerrarSesion() {
        repositorio.cerrarSesion()
        _usuarioActivo.value = null
        _formulario.value = FormularioLoginEstado()
    }
}
