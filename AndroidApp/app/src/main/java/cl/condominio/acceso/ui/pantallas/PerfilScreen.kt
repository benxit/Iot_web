package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.data.Usuario
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.Avatar
import cl.condominio.acceso.ui.componentes.Tarjeta
import cl.condominio.acceso.ui.theme.Estado
import cl.condominio.acceso.util.Formato

@Composable
fun PerfilScreen(vm: AppViewModel, usuario: Usuario) {
    val url by vm.urlServidor.collectAsState()
    val barrera by vm.barrera.collectAsState()
    val conectado by vm.conectado.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tarjeta(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(usuario.nombre, tamano = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(usuario.nombre ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(usuario.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formato.nombreRol(usuario.rol), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Tarjeta(Modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            Fila("Condominio", usuario.departamento?.condominio ?: "-")
            Separador()
            Fila("Torre", usuario.departamento?.torre ?: "-")
            Separador()
            Fila("Departamento", usuario.departamento?.numero ?: "-")
            if (!usuario.telefono.isNullOrBlank()) {
                Separador()
                Fila("Teléfono", usuario.telefono)
            }
        }

        Tarjeta(Modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            Fila("Servidor", url.ifBlank { "-" })
            Separador()
            Fila("Conexión", if (conectado) "En línea" else "Sin conexión")
            Separador()
            Fila("NodeMCU", if (barrera?.nodemcuEnLinea == true) "Conectado" else "Desconectado")
            Separador()
            Fila("Barrera", if (barrera?.abierta == true) "Abierta" else "Cerrada")
        }

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = { vm.cerrarSesion() },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Estado.Error),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Cerrar sesión") }
    }
}

@Composable
private fun Fila(titulo: String, valor: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            valor,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
private fun Separador() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
