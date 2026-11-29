package com.example.kaijugrupomen.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kaijugrupomen.model.FormularioUsuarioEstado
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.repository.GestionUsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class UsuariosViewModel(private val repositorio: GestionUsuariosRepository) : ViewModel() {

    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())
    val usuarios: StateFlow<List<Usuario>> = _usuarios.asStateFlow()

    private val _formulario = MutableStateFlow(FormularioUsuarioEstado())
    val formulario: StateFlow<FormularioUsuarioEstado> = _formulario.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _guardado = MutableStateFlow(false)
    val guardado: StateFlow<Boolean> = _guardado.asStateFlow()

    fun cargarUsuarios() {
        ejecutar { _usuarios.value = repositorio.listar() }
    }

    fun nuevoUsuario() {
        _formulario.value = FormularioUsuarioEstado()
        _mensaje.value = null
    }

    fun prepararEdicion(usuario: Usuario) {
        _formulario.value = FormularioUsuarioEstado(
            idEditando = usuario.id,
            nombre = usuario.nombre,
            email = usuario.email,
            rol = usuario.rol
        )
        _mensaje.value = null
    }

    fun actualizarNombre(valor: String) {
        _formulario.update { it.copy(nombre = valor, errorNombre = null) }
    }

    fun actualizarEmail(valor: String) {
        _formulario.update { it.copy(email = valor, errorEmail = null) }
    }

    fun actualizarClave(valor: String) {
        _formulario.update { it.copy(clave = valor, errorClave = null) }
    }

    fun actualizarRol(rol: Rol) {
        _formulario.update { it.copy(rol = rol) }
    }

    fun validarFormulario(): Boolean {
        val estado = _formulario.value
        val esNuevo = estado.idEditando == null

        val errorNombre = when {
            estado.nombre.isBlank() -> "El nombre es obligatorio"
            estado.nombre.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
            else -> null
        }
        val errorEmail = when {
            estado.email.isBlank() -> "El correo es obligatorio"
            !estado.email.contains("@") -> "Correo inválido"
            else -> null
        }
        val errorClave = when {
            esNuevo && estado.clave.isBlank() -> "La contraseña es obligatoria"
            estado.clave.isNotBlank() && estado.clave.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
            else -> null
        }

        _formulario.update {
            it.copy(errorNombre = errorNombre, errorEmail = errorEmail, errorClave = errorClave)
        }
        return errorNombre == null && errorEmail == null && errorClave == null
    }

    fun guardarUsuario() {
        if (!validarFormulario()) return

        val estado = _formulario.value
        ejecutar {
            val id = estado.idEditando
            if (id == null) {
                repositorio.crear(estado.nombre, estado.email, estado.clave, estado.rol)
            } else {
                repositorio.actualizar(id, estado.nombre, estado.email, estado.clave.ifBlank { null }, estado.rol)
            }
            _usuarios.value = repositorio.listar()
            _mensaje.value = if (id == null) "Usuario creado" else "Usuario actualizado"
            _guardado.value = true
        }
    }

    fun confirmarGuardado() {
        _guardado.value = false
    }

    fun eliminarUsuario(usuario: Usuario) {
        ejecutar {
            repositorio.eliminar(usuario.id)
            _usuarios.value = repositorio.listar()
            _mensaje.value = "Usuario eliminado"
        }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                accion()
            } catch (e: HttpException) {
                _mensaje.value = when (e.code()) {
                    400 -> "Datos inválidos, revisa el formulario"
                    403 -> "No tienes permiso para esta acción"
                    409 -> "El correo ya está registrado o no puedes hacer eso con tu propia cuenta"
                    else -> "Error del servidor (${e.code()})"
                }
            } catch (e: IOException) {
                _mensaje.value = "No se pudo conectar con el servidor"
            }
            _cargando.value = false
        }
    }
}
