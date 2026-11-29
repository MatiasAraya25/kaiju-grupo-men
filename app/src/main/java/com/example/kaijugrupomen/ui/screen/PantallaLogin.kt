package com.example.kaijugrupomen.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.kaijugrupomen.R
import com.example.kaijugrupomen.ui.theme.KaijuBlanco
import com.example.kaijugrupomen.ui.theme.KaijuGrisTexto
import com.example.kaijugrupomen.ui.theme.KaijuNegro
import com.example.kaijugrupomen.ui.theme.KaijuRojoClaro
import com.example.kaijugrupomen.viewmodel.SesionViewModel

@Composable
fun PantallaLogin(viewModel: SesionViewModel, onIngresoExitoso: () -> Unit) {
    val estado by viewModel.formulario.collectAsState()
    val usuarioActivo by viewModel.usuarioActivo.collectAsState()

    LaunchedEffect(usuarioActivo) {
        if (usuarioActivo != null) onIngresoExitoso()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KaijuNegro)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_kaiju),
            contentDescription = "Logo Kaiju Serigrafía",
            modifier = Modifier.size(170.dp)
        )
        Text(
            text = "INVENTARIO",
            style = MaterialTheme.typography.headlineMedium,
            color = KaijuBlanco,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = "Ingresa con tu cuenta",
            color = KaijuGrisTexto,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    isError = estado.errorClave != null,
                    supportingText = { estado.errorClave?.let { Text(it) } },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        estado.errorLogin?.let {
            Text(text = it, color = KaijuRojoClaro, modifier = Modifier.padding(top = 8.dp))
        }

        Button(
            onClick = viewModel::ingresar,
            enabled = !estado.cargando,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Ingresar")
            }
        }
    }
}
