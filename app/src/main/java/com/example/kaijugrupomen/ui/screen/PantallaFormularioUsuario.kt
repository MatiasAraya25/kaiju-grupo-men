package com.example.kaijugrupomen.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.kaijugrupomen.model.Rol
import com.example.kaijugrupomen.ui.components.EncabezadoKaiju
import com.example.kaijugrupomen.ui.components.SelectorOpcion
import com.example.kaijugrupomen.viewmodel.UsuariosViewModel

@Composable
fun PantallaFormularioUsuario(
    viewModel: UsuariosViewModel,
    onVolver: () -> Unit,
    onGuardado: () -> Unit
) {
    val estado by viewModel.formulario.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    val guardado by viewModel.guardado.collectAsState()
    val esNuevo = estado.idEditando == null

    LaunchedEffect(guardado) {
        if (guardado) {
            viewModel.confirmarGuardado()
            onGuardado()
        }
    }

    Scaffold(
        topBar = {
            EncabezadoKaiju(
                titulo = if (esNuevo) "Nuevo usuario" else "Editar usuario",
                onVolver = onVolver
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::actualizarNombre,
                label = { Text("Nombre") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                isError = estado.errorNombre != null,
                supportingText = { estado.errorNombre?.let { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.email,
                onValueChange = viewModel::actualizarEmail,
                label = { Text("Correo") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                isError = estado.errorEmail != null,
                supportingText = { estado.errorEmail?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.clave,
                onValueChange = viewModel::actualizarClave,
                label = { Text(if (esNuevo) "Contraseña" else "Nueva contraseña (opcional)") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                isError = estado.errorClave != null,
                supportingText = { estado.errorClave?.let { Text(it) } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SelectorOpcion(
                textoBoton = "Perfil: ${estado.rol.etiqueta}",
                opciones = Rol.entries.map { it.etiqueta },
                onSeleccionar = { indice -> viewModel.actualizarRol(Rol.entries[indice]) },
                error = null,
                icono = Icons.Filled.AccountCircle
            )

            mensaje?.let { Text(text = it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = viewModel::guardarUsuario,
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (esNuevo) "Crear usuario" else "Guardar cambios")
            }
        }
    }
}
