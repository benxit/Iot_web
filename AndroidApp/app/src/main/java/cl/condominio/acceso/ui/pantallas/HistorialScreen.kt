package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.EventoFila
import cl.condominio.acceso.ui.componentes.Seccion
import cl.condominio.acceso.ui.componentes.SelectorChips
import cl.condominio.acceso.ui.componentes.Vacio
import cl.condominio.acceso.util.Formato

@Composable
fun HistorialScreen(vm: AppViewModel) {
    val historial by vm.historial.collectAsState()
    val enVivo by vm.enVivo.collectAsState()
    val ocupado by vm.ocupado.collectAsState()
    var filtro by rememberSaveable { mutableStateOf("TODOS") }

    // "App" agrupa aperturas y cierres manuales; se filtra en el telefono
    val tipoApi = if (filtro == "ACCESO_VALIDO" || filtro == "ACCESO_RECHAZADO") filtro else null

    // Recarga al entrar, al cambiar el filtro y cuando llega un evento nuevo
    val ultimo = enVivo.firstOrNull()?.idEvento
    LaunchedEffect(filtro, ultimo) { vm.cargarHistorial(tipoApi) }

    val lista = if (filtro == "APP") historial.filter { it.origen == "APP" } else historial
    val porDia = lista.groupBy { Formato.dia(it.fechaHora) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Seccion("Historial", subtitulo = "${lista.size} registros") {
            if (ocupado) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = { vm.cargarHistorial(tipoApi) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SelectorChips(
            opciones = listOf(
                "TODOS" to "Todos",
                "ACCESO_VALIDO" to "Permitidos",
                "ACCESO_RECHAZADO" to "Denegados",
                "APP" to "App"
            ),
            seleccion = filtro,
            alSeleccionar = { filtro = it }
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (lista.isEmpty() && !ocupado) {
                item { Vacio("No hay registros con este filtro") }
            }
            porDia.forEach { (dia, delDia) ->
                item(key = "dia-$dia") {
                    Text(
                        Formato.encabezadoDia(dia),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(delDia, key = { it.idEvento }) { EventoFila(it) }
            }
        }
    }
}
