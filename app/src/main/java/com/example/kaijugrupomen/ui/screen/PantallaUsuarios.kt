package com.example.kaijugrupomen.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kaijugrupomen.model.Usuario
import com.example.kaijugrupomen.ui.components.EncabezadoKaiju
import com.example.kaijugrupomen.viewmodel.UsuariosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaUsuarios(
    viewModel: UsuariosViewModel,
    idUsuarioActivo: Long?,
    onNuevo: () -> Unit,
    onEditar: (Usuario) -> Unit
) {
    val usuarios by viewModel.usuarios.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    var porEliminar by remember { mutableStateOf<Usuario?>(null) }

    Scaffold(
        topBar = { EncabezadoKaiju(titulo = "Usuarios") },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevo) {
                Icon(Icons.Default.Add, contentDescription = "Agregar usuario")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            mensaje?.let { Text(text = it, color = MaterialTheme.colorScheme.primary) }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(usuarios, key = { it.id }) { usuario ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = usuario.nombre, fontWeight = FontWeight.Bold)
                                Text(text = usuario.email, style = MaterialTheme.typography.bodySmall)
                                Text(text = usuario.rol.etiqueta, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onEditar(usuario) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Editar ${usuario.nombre}")
                            }
                            if (usuario.id != idUsuarioActivo) {
                                IconButton(onClick = { porEliminar = usuario }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${usuario.nombre}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    porEliminar?.let { usuario ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Seguro que quieres eliminar a ${usuario.nombre}? Ya no podrá iniciar sesión.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarUsuario(usuario)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { porEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}
