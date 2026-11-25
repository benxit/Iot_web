package cl.condominio.acceso.ui.pantallas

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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.data.EdicionUsuario
import cl.condominio.acceso.data.NuevoUsuario
import cl.condominio.acceso.data.Usuario
import cl.condominio.acceso.data.UsuarioDepto
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.componentes.Avatar
import cl.condominio.acceso.ui.componentes.CampoTexto
import cl.condominio.acceso.ui.componentes.DialogoFormulario
import cl.condominio.acceso.ui.componentes.Etiqueta
import cl.condominio.acceso.ui.componentes.Seccion
import cl.condominio.acceso.ui.componentes.SelectorChips
import cl.condominio.acceso.ui.componentes.Tarjeta
import cl.condominio.acceso.ui.componentes.Vacio
import cl.condominio.acceso.ui.theme.Estado
import cl.condominio.acceso.util.Formato

/** Usuarios del departamento (solo administrador). */
@Composable
fun UsuariosScreen(vm: AppViewModel, yo: Usuario) {
    val usuarios by vm.usuarios.collectAsState()
    var nuevo by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<UsuarioDepto?>(null) }

    LaunchedEffect(Unit) { vm.cargarUsuarios() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Seccion("Usuarios", subtitulo = "${usuarios.size} usuarios del departamento") {
                    IconButton(onClick = { vm.cargarUsuarios() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                }
            }
            if (usuarios.isEmpty()) item { Vacio("Cargando usuarios...") }
            items(usuarios, key = { it.idUsuario }) { u ->
                FilaUsuario(u, esYo = u.idUsuario == yo.idUsuario) { editando = u }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { nuevo = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Agregar") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    if (nuevo) DialogoNuevoUsuario(vm) { nuevo = false }
    editando?.let { u -> DialogoEditarUsuario(vm, u, esYo = u.idUsuario == yo.idUsuario) { editando = null } }
}

@Composable
private fun FilaUsuario(u: UsuarioDepto, esYo: Boolean, alTocar: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth(), alTocar = alTocar, relleno = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(u.nombre)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    (u.nombre ?: "-") + if (esYo) " (tú)" else "",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(u.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${Formato.nombreRol(u.rol)} · ${u.sensores} ${if (u.sensores == 1) "sensor" else "sensores"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Etiqueta(Formato.nombreEstado(u.estado), Formato.colorEstado(u.estado))
        }
    }
}

@Composable
private fun DialogoNuevoUsuario(vm: AppViewModel, alCerrar: () -> Unit) {
    val ocupado by vm.ocupado.collectAsState()
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var rut by remember { mutableStateOf("") }

    DialogoFormulario(
        titulo = "Nuevo usuario",
        textoConfirmar = "Crear",
        alCerrar = alCerrar,
        cargando = ocupado,
        alConfirmar = {
            vm.crearUsuario(
                NuevoUsuario(
                    nombre = nombre.trim(),
                    email = email.trim(),
                    password = clave,
                    telefono = telefono.ifBlank { null },
                    rut = rut.ifBlank { null }
                )
            ) { ok -> if (ok) alCerrar() }
        }
    ) {
        CampoTexto(nombre, { nombre = it }, "Nombre", icono = Icons.Filled.Person)
        Spacer(Modifier.height(8.dp))
        CampoTexto(email, { email = it }, "Correo", icono = Icons.Filled.Email, teclado = KeyboardType.Email)
        Spacer(Modifier.height(8.dp))
        CampoTexto(clave, { clave = it }, "Contraseña", icono = Icons.Filled.Lock, contrasena = true, ayuda = "Mínimo 6 caracteres")
        Spacer(Modifier.height(8.dp))
        CampoTexto(telefono, { telefono = it }, "Teléfono (opcional)", icono = Icons.Filled.Phone, teclado = KeyboardType.Phone)
        Spacer(Modifier.height(8.dp))
        CampoTexto(rut, { rut = it }, "RUT (opcional)")
        Spacer(Modifier.height(8.dp))
        Text(
            "El usuario se crea como residente de tu departamento.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DialogoEditarUsuario(vm: AppViewModel, u: UsuarioDepto, esYo: Boolean, alCerrar: () -> Unit) {
    val ocupado by vm.ocupado.collectAsState()
    var nombre by remember { mutableStateOf(u.nombre ?: "") }
    var email by remember { mutableStateOf(u.email ?: "") }
    var telefono by remember { mutableStateOf(u.telefono ?: "") }
    var rut by remember { mutableStateOf(u.rut ?: "") }
    var estado by remember { mutableStateOf(u.estado ?: "ACTIVO") }
    var clave by remember { mutableStateOf("") }
    var confirmarBorrado by remember { mutableStateOf(false) }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("Eliminar usuario") },
            text = { Text("Se eliminará a ${u.nombre} y sus sensores quedarán inactivos. ¿Continuar?") },
            confirmButton = {
                TextButton(
                    onClick = { vm.eliminarUsuario(u.idUsuario) { ok -> if (ok) alCerrar() } },
                    colors = ButtonDefaults.textButtonColors(contentColor = Estado.Error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
        return
    }

    DialogoFormulario(
        titulo = "Editar usuario",
        textoConfirmar = "Guardar",
        alCerrar = alCerrar,
        cargando = ocupado,
        alConfirmar = {
            vm.editarUsuario(
                u.idUsuario,
                EdicionUsuario(
                    nombre = nombre.trim(),
                    email = email.trim(),
                    telefono = telefono.trim(),
                    rut = rut.trim(),
                    estado = estado,
                    password = clave.ifBlank { null }
                )
            ) { ok -> if (ok) alCerrar() }
        }
    ) {
        CampoTexto(nombre, { nombre = it }, "Nombre", icono = Icons.Filled.Person)
        Spacer(Modifier.height(8.dp))
        CampoTexto(email, { email = it }, "Correo", icono = Icons.Filled.Email, teclado = KeyboardType.Email)
        Spacer(Modifier.height(8.dp))
        CampoTexto(telefono, { telefono = it }, "Teléfono", icono = Icons.Filled.Phone, teclado = KeyboardType.Phone)
        Spacer(Modifier.height(8.dp))
        CampoTexto(rut, { rut = it }, "RUT")
        Spacer(Modifier.height(8.dp))
        CampoTexto(clave, { clave = it }, "Nueva contraseña (opcional)", icono = Icons.Filled.Lock, contrasena = true)
        if (!esYo) {
            Spacer(Modifier.height(8.dp))
            Text("Estado", style = MaterialTheme.typography.labelLarge)
            SelectorChips(
                listOf("ACTIVO" to "Activo", "INACTIVO" to "Inactivo", "BLOQUEADO" to "Bloqueado"),
                estado,
                { estado = it }
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { confirmarBorrado = true },
                colors = ButtonDefaults.textButtonColors(contentColor = Estado.Error)
            ) { Text("Eliminar usuario") }
        }
    }
}
