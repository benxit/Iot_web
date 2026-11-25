package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.CampoTexto
import cl.condominio.acceso.ui.componentes.Tarjeta

@Composable
fun LoginScreen(vm: AppViewModel) {
    val ocupado by vm.ocupado.collectAsState()
    val urlGuardada by vm.urlServidor.collectAsState()

    var email by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf(urlGuardada.ifBlank { "http://52.54.38.176" }) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(32.dp))
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Control de Acceso", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Ingresa con tu cuenta del condominio",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        Tarjeta(Modifier.widthIn(max = 440.dp).fillMaxWidth(), relleno = PaddingValues(20.dp)) {
            CampoTexto(email, { email = it }, "Correo", icono = Icons.Filled.Email, teclado = KeyboardType.Email)
            Spacer(Modifier.height(12.dp))
            CampoTexto(clave, { clave = it }, "Contraseña", icono = Icons.Filled.Lock, contrasena = true)
            Spacer(Modifier.height(12.dp))
            CampoTexto(
                url, { url = it }, "Servidor",
                teclado = KeyboardType.Uri,
                ayuda = "Dirección del servidor en AWS, ej: http://52.54.38.176"
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { vm.iniciarSesion(url, email, clave) },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (ocupado) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Ingresar")
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}
