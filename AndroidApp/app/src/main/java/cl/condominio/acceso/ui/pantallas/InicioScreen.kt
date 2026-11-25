package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.EventoFila
import cl.condominio.acceso.ui.componentes.Punto
import cl.condominio.acceso.ui.componentes.Tarjeta
import cl.condominio.acceso.ui.componentes.Vacio
import cl.condominio.acceso.ui.theme.Estado
import cl.condominio.acceso.util.Formato

@Composable
fun InicioScreen(vm: AppViewModel) {
    val barrera by vm.barrera.collectAsState()
    val eventos by vm.enVivo.collectAsState()
    val ocupado by vm.ocupado.collectAsState()
    val abierta = barrera?.abierta == true
    val dispositivo = barrera?.nodemcuEnLinea == true

    val hoy = eventos.filter { Formato.esHoy(it.fechaHora) }
    val permitidos = hoy.count { it.tipoEvento == "ACCESO_VALIDO" }
    val denegados = hoy.count { it.tipoEvento == "ACCESO_RECHAZADO" }
    val manuales = hoy.count { it.origen == "APP" }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Barrera", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Punto(if (abierta) Estado.Exito else Estado.Neutro, tamano = 12.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        when {
                            barrera == null -> "Cargando..."
                            abierta -> "Abierta"
                            else -> "Cerrada"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (dispositivo) "NodeMCU conectado" else "NodeMCU sin conexión",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (dispositivo) MaterialTheme.colorScheme.onSurfaceVariant else Estado.Error
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { vm.abrirBarrera() },
                        enabled = !ocupado,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Abrir barrera") }
                    OutlinedButton(
                        onClick = { vm.cerrarBarrera() },
                        enabled = !ocupado,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cerrar barrera") }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Indicador("Permitidos", permitidos, Estado.Exito, Modifier.weight(1f))
                Indicador("Denegados", denegados, Estado.Error, Modifier.weight(1f))
                Indicador("Desde app", manuales, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Últimos accesos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Se actualiza automáticamente",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (eventos.isEmpty()) {
            item { Vacio("Todavía no hay registros") }
        } else {
            items(eventos.take(10), key = { it.idEvento }) { EventoFila(it) }
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: Int, color: Color, modifier: Modifier = Modifier) {
    Tarjeta(modifier, relleno = PaddingValues(12.dp)) {
        Text(valor.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = color)
        Text(titulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("hoy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
