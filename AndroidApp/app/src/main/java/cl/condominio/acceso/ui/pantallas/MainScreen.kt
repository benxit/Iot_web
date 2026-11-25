package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import cl.condominio.acceso.data.Evento
import cl.condominio.acceso.data.Usuario
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.Punto
import cl.condominio.acceso.ui.theme.Estado
import cl.condominio.acceso.util.Formato

private enum class Pestana(val titulo: String, val icono: ImageVector) {
    INICIO("Inicio", Icons.Filled.Home),
    HISTORIAL("Historial", Icons.AutoMirrored.Filled.List),
    SENSORES("Sensores", Icons.Filled.Lock),
    USUARIOS("Usuarios", Icons.Filled.Person),
    PERFIL("Perfil", Icons.Filled.AccountCircle)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: AppViewModel, usuario: Usuario, avisos: SnackbarHostState) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.INICIO) }
    val intento by vm.intento.collectAsState()
    val conectado by vm.conectado.collectAsState()

    // Consulta la API cada 2 s mientras la app esta en primer plano
    val dueno = LocalLifecycleOwner.current
    LaunchedEffect(dueno) {
        dueno.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.tiempoReal() }
    }

    val pestanas = Pestana.entries.filter { it != Pestana.USUARIOS || usuario.esAdmin }
    val depto = usuario.departamento

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(avisos) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Control de Acceso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Torre ${depto?.torre ?: "-"} · Depto ${depto?.numero ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        Row(Modifier.padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Punto(if (conectado) Estado.Exito else Estado.Error)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (conectado) "En línea" else "Sin conexión",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    pestanas.forEach { p ->
                        NavigationBarItem(
                            selected = pestana == p,
                            onClick = { pestana = p },
                            icon = { Icon(p.icono, contentDescription = p.titulo) },
                            label = { Text(p.titulo) }
                        )
                    }
                }
            }
        }
    ) { relleno ->
        Box(Modifier.fillMaxSize().padding(relleno)) {
            when (pestana) {
                Pestana.INICIO -> InicioScreen(vm)
                Pestana.HISTORIAL -> HistorialScreen(vm)
                Pestana.SENSORES -> SensoresScreen(vm, usuario)
                Pestana.USUARIOS -> UsuariosScreen(vm, usuario)
                Pestana.PERFIL -> PerfilScreen(vm, usuario)
            }
        }
    }

    intento?.let { evento ->
        DialogoIntento(
            evento = evento,
            alPermitir = { vm.responderIntento(evento, permitir = true) },
            alDenegar = { vm.responderIntento(evento, permitir = false) },
            alCerrar = { vm.descartarIntento() }
        )
    }
}

/** Aviso cuando una tarjeta o llavero es rechazado. */
@Composable
private fun DialogoIntento(
    evento: Evento,
    alPermitir: () -> Unit,
    alDenegar: () -> Unit,
    alCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Intento de acceso") },
        text = {
            Column {
                Dato("Quién", Formato.quien(evento))
                if (!evento.departamento.isNullOrBlank()) Dato("Departamento", evento.departamento)
                Dato("Sensor", "${Formato.tipoSensor(evento.tipoSensor)} ${evento.codigoSensor ?: ""}")
                Dato("Motivo", evento.detalle ?: "Acceso denegado")
                Dato("Hora", Formato.horaCorta(evento.fechaHora))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Si permites el acceso, la barrera se levanta por 10 segundos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { Button(onClick = alPermitir) { Text("Permitir") } },
        dismissButton = {
            OutlinedButton(
                onClick = alDenegar,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Estado.Error)
            ) { Text("Denegar") }
        }
    )
}

@Composable
private fun Dato(titulo: String, valor: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            titulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
