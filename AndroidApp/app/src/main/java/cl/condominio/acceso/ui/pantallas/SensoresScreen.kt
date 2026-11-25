package cl.condominio.acceso.ui.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.data.NuevoSensor
import cl.condominio.acceso.data.Sensor
import cl.condominio.acceso.data.Usuario
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.CampoTexto
import cl.condominio.acceso.ui.componentes.DialogoFormulario
import cl.condominio.acceso.ui.componentes.Etiqueta
import cl.condominio.acceso.ui.componentes.IconoSensor
import cl.condominio.acceso.ui.componentes.MenuDesplegable
import cl.condominio.acceso.ui.componentes.Seccion
import cl.condominio.acceso.ui.componentes.SelectorChips
import cl.condominio.acceso.ui.componentes.Tarjeta
import cl.condominio.acceso.ui.componentes.Vacio
import cl.condominio.acceso.ui.theme.Estado
import cl.condominio.acceso.util.Formato

private val ESTADOS = listOf(
    "ACTIVO" to "Activo",
    "INACTIVO" to "Inactivo",
    "PERDIDO" to "Perdido",
    "BLOQUEADO" to "Bloqueado"
)

/** Gestion de sensores: tarjetas y llaveros del departamento. */
@Composable
fun SensoresScreen(vm: AppViewModel, usuario: Usuario) {
    val sensores by vm.sensores.collectAsState()
    var agregar by remember { mutableStateOf(false) }
    var elegido by remember { mutableStateOf<Sensor?>(null) }

    LaunchedEffect(Unit) {
        vm.cargarSensores()
        vm.cargarUsuarios()
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Seccion("Sensores", subtitulo = "${sensores.size} tarjetas y llaveros") {
                    IconButton(onClick = { vm.cargarSensores() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                }
            }
            if (!usuario.esAdmin) {
                item {
                    Tarjeta(Modifier.fillMaxWidth(), relleno = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Solo el administrador del departamento puede agregar o modificar sensores.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (sensores.isEmpty()) {
                item { Vacio("No hay sensores registrados") }
            }
            items(sensores, key = { it.idSensor }) { s ->
                FilaSensor(s, alTocar = if (usuario.esAdmin) ({ elegido = s }) else null)
            }
        }

        if (usuario.esAdmin) {
            ExtendedFloatingActionButton(
                onClick = { agregar = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Agregar") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }

    if (agregar) DialogoNuevoSensor(vm, usuario) { agregar = false }
    elegido?.let { s -> DialogoSensor(vm, s) { elegido = null } }
}

@Composable
private fun FilaSensor(s: Sensor, alTocar: (() -> Unit)?) {
    Tarjeta(Modifier.fillMaxWidth(), alTocar = alTocar, relleno = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoSensor(s.tipo, tamano = 36.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.codigoSensor ?: "-",
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${Formato.tipoSensor(s.tipo)} · ${s.nombreUsuario ?: "Sin asignar"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!s.descripcion.isNullOrBlank()) {
                    Text(s.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Etiqueta(Formato.nombreEstado(s.estado), Formato.colorEstado(s.estado))
        }
    }
}

@Composable
private fun DialogoNuevoSensor(vm: AppViewModel, admin: Usuario, alCerrar: () -> Unit) {
    val usuarios by vm.usuarios.collectAsState()
    val ocupado by vm.ocupado.collectAsState()
    var codigo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("TARJETA") }
    var estado by remember { mutableStateOf("ACTIVO") }
    var dueno by remember { mutableStateOf<Int?>(admin.idUsuario) }
    var descripcion by remember { mutableStateOf("") }

    DialogoFormulario(
        titulo = "Nuevo sensor",
        textoConfirmar = "Guardar",
        alCerrar = alCerrar,
        habilitado = codigo.length >= 4,
        cargando = ocupado,
        alConfirmar = {
            vm.crearSensor(
                NuevoSensor(
                    codigoSensor = codigo,
                    tipo = tipo,
                    estado = estado,
                    idUsuario = dueno,
                    descripcion = descripcion.ifBlank { null }
                )
            ) { ok -> if (ok) alCerrar() }
        }
    ) {
        CampoTexto(
            codigo,
            { codigo = it.uppercase().filter { c -> c.isLetterOrDigit() } },
            "Código (UID)",
            ayuda = "Ej: A1B2C3D4"
        )
        TextButton(onClick = { vm.ultimoUidLeido { codigo = it } }) {
            Text("Usar la última tarjeta leída")
        }
        Text("Tipo", style = MaterialTheme.typography.labelLarge)
        SelectorChips(listOf("TARJETA" to "Tarjeta", "LLAVERO" to "Llavero"), tipo, { tipo = it })
        Spacer(Modifier.height(8.dp))
        Text("Estado inicial", style = MaterialTheme.typography.labelLarge)
        ESTADOS.forEach { (valor, nombre) ->
            Row(
                Modifier.fillMaxWidth().clickable { estado = valor },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = estado == valor, onClick = { estado = valor })
                Text(nombre)
            }
        }
        Spacer(Modifier.height(8.dp))
        MenuDesplegable(
            etiqueta = "Asignar a",
            opciones = usuarios.map { it.idUsuario to (it.nombre ?: it.email ?: "Usuario") }
                .ifEmpty { listOf(admin.idUsuario to (admin.nombre ?: "Administrador")) },
            seleccion = dueno,
            alSeleccionar = { dueno = it }
        )
        Spacer(Modifier.height(8.dp))
        CampoTexto(descripcion, { descripcion = it }, "Descripción (opcional)")
    }
}

/** Cambiar estado o eliminar un sensor. */
@Composable
private fun DialogoSensor(vm: AppViewModel, s: Sensor, alCerrar: () -> Unit) {
    var estado by remember { mutableStateOf(s.estado ?: "ACTIVO") }
    var confirmarBorrado by remember { mutableStateOf(false) }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("Eliminar sensor") },
            text = { Text("El sensor ${s.codigoSensor} dejará de abrir la barrera. ¿Continuar?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.eliminarSensor(s)
                        alCerrar()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Estado.Error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
        return
    }

    DialogoFormulario(
        titulo = "${Formato.tipoSensor(s.tipo)} ${s.codigoSensor ?: ""}",
        textoConfirmar = "Guardar",
        alCerrar = alCerrar,
        habilitado = estado != s.estado,
        alConfirmar = {
            vm.cambiarEstadoSensor(s, estado)
            alCerrar()
        }
    ) {
        Text(
            "Asignado a: ${s.nombreUsuario ?: "Sin asignar"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text("Estado", style = MaterialTheme.typography.labelLarge)
        ESTADOS.forEach { (valor, nombre) ->
            Row(
                Modifier.fillMaxWidth().clickable { estado = valor },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = estado == valor, onClick = { estado = valor })
                Text(nombre)
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { confirmarBorrado = true },
            colors = ButtonDefaults.textButtonColors(contentColor = Estado.Error)
        ) { Text("Eliminar sensor") }
    }
}
