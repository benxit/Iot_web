package cl.condominio.acceso.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.condominio.acceso.data.Evento
import cl.condominio.acceso.util.Formato

/** Contenedor blanco con borde fino. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    alTocar: (() -> Unit)? = null,
    relleno: PaddingValues = PaddingValues(16.dp),
    contenido: @Composable ColumnScope.() -> Unit
) {
    val forma = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .clip(forma)
            .then(if (alTocar != null) Modifier.clickable(onClick = alTocar) else Modifier),
        shape = forma,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(relleno), content = contenido)
    }
}

/** Titulo de una seccion con texto secundario opcional y acciones a la derecha. */
@Composable
fun Seccion(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    acciones: (@Composable RowScope.() -> Unit)? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (acciones != null) Row(verticalAlignment = Alignment.CenterVertically, content = acciones)
    }
}

/** Etiqueta pequena de color (estado, rol). */
@Composable
fun Etiqueta(texto: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        texto,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun Punto(color: Color, tamano: Dp = 8.dp) {
    Box(Modifier.size(tamano).clip(CircleShape).background(color))
}

@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    contrasena: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    ayuda: String? = null
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        leadingIcon = if (icono != null) {
            { Icon(icono, contentDescription = null) }
        } else null,
        supportingText = if (ayuda != null) {
            { Text(ayuda) }
        } else null,
        singleLine = true,
        visualTransformation = if (contrasena) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (contrasena) KeyboardType.Password else teclado),
        modifier = modifier.fillMaxWidth()
    )
}

/** Fila de opciones excluyentes. */
@Composable
fun SelectorChips(
    opciones: List<Pair<String, String>>,
    seleccion: String,
    alSeleccionar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { (valor, texto) ->
            FilterChip(
                selected = valor == seleccion,
                onClick = { alSeleccionar(valor) },
                label = { Text(texto) }
            )
        }
    }
}

/** Lista desplegable. */
@Composable
fun MenuDesplegable(
    etiqueta: String,
    opciones: List<Pair<Int, String>>,
    seleccion: Int?,
    alSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    val texto = opciones.firstOrNull { it.first == seleccion }?.second ?: ""
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente para abrir el menu al tocar el campo
        Box(Modifier.matchParentSize().clickable { abierto = true })
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (id, nombre) ->
                DropdownMenuItem(
                    text = { Text(nombre) },
                    onClick = {
                        alSeleccionar(id)
                        abierto = false
                    }
                )
            }
        }
    }
}

/** Ventana con formulario y botones Cancelar / Confirmar. */
@Composable
fun DialogoFormulario(
    titulo: String,
    textoConfirmar: String,
    alCerrar: () -> Unit,
    alConfirmar: () -> Unit,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), content = contenido)
        },
        confirmButton = {
            Button(onClick = alConfirmar, enabled = habilitado && !cargando) {
                if (cargando) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(textoConfirmar)
                }
            }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    )
}

/** Dibujo simple de tarjeta o llavero. */
@Composable
fun IconoSensor(tipo: String?, tamano: Dp = 40.dp, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(Modifier.size(tamano)) {
        val w = size.width
        val h = size.height
        val trazo = Stroke(width = w * 0.06f)
        if (tipo == "LLAVERO") {
            // argolla + cuerpo del llavero
            drawCircle(color, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.17f), style = Stroke(w * 0.05f))
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.27f, h * 0.32f),
                size = Size(w * 0.46f, h * 0.6f),
                cornerRadius = CornerRadius(w * 0.16f),
                style = trazo
            )
            drawCircle(color, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.44f))
        } else {
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.08f, h * 0.22f),
                size = Size(w * 0.84f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.08f),
                style = trazo
            )
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.2f, h * 0.38f),
                size = Size(w * 0.18f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.02f)
            )
        }
    }
}

/** Circulo con iniciales. */
@Composable
fun Avatar(nombre: String?, tamano: Dp = 44.dp) {
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            Formato.iniciales(nombre),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = if (tamano > 60.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun Vacio(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp)
    )
}

/** Fila del historial de accesos. */
@Composable
fun EventoFila(evento: Evento, modifier: Modifier = Modifier) {
    val color = Formato.colorEvento(evento)
    val icono = when (evento.tipoEvento) {
        "ACCESO_VALIDO" -> Icons.Filled.Check
        "ACCESO_RECHAZADO" -> Icons.Filled.Close
        "CIERRE_MANUAL" -> Icons.Filled.KeyboardArrowDown
        else -> Icons.Filled.KeyboardArrowUp
    }
    Tarjeta(modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Formato.tituloEvento(evento),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    Formato.subtituloEvento(evento),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (evento.tipoEvento == "ACCESO_RECHAZADO" && !evento.detalle.isNullOrBlank()) {
                    Text(
                        evento.detalle,
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Formato.horaCorta(evento.fechaHora),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
