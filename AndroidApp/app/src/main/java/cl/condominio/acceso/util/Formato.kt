package cl.condominio.acceso.util

import androidx.compose.ui.graphics.Color
import cl.condominio.acceso.data.Evento
import cl.condominio.acceso.ui.theme.Estado
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formato de fechas y textos de la interfaz. */
object Formato {

    private val es: Locale = Locale.forLanguageTag("es-CL")
    private val horaMinuto = DateTimeFormatter.ofPattern("HH:mm", es)
    private val fechaLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", es)
    private val fechaCorta = DateTimeFormatter.ofPattern("d MMM yyyy", es)

    // La API envia las fechas en UTC; se muestran en la hora del telefono.
    fun local(iso: String?): ZonedDateTime? = try {
        iso?.let { Instant.parse(it).atZone(ZoneId.systemDefault()) }
    } catch (_: Exception) {
        null
    }

    fun horaCorta(iso: String?): String = local(iso)?.format(horaMinuto) ?: "--:--"

    fun fecha(iso: String?): String = local(iso)?.format(fechaCorta) ?: ""

    fun dia(iso: String?): LocalDate? = local(iso)?.toLocalDate()

    fun esHoy(iso: String?): Boolean = dia(iso) == LocalDate.now()

    fun encabezadoDia(dia: LocalDate?): String {
        if (dia == null) return ""
        val hoy = LocalDate.now()
        return when (dia) {
            hoy -> "Hoy"
            hoy.minusDays(1) -> "Ayer"
            else -> dia.format(fechaLarga).replaceFirstChar { it.titlecase(es) }
        }
    }

    fun tituloEvento(e: Evento): String = when (e.tipoEvento) {
        "ACCESO_VALIDO" -> "Acceso permitido"
        "ACCESO_RECHAZADO" -> "Acceso denegado"
        "APERTURA_MANUAL" -> "Apertura manual"
        "CIERRE_MANUAL" -> "Cierre manual"
        else -> e.tipoEvento ?: "Evento"
    }

    fun subtituloEvento(e: Evento): String = buildString {
        append(quien(e))
        if (!e.codigoSensor.isNullOrBlank()) {
            append(" · ")
            append(tipoSensor(e.tipoSensor))
            append(" ")
            append(e.codigoSensor)
        }
    }

    fun colorEvento(e: Evento): Color = when (e.tipoEvento) {
        "ACCESO_VALIDO" -> Estado.Exito
        "ACCESO_RECHAZADO" -> Estado.Error
        else -> Estado.Neutro
    }

    fun quien(e: Evento): String = when {
        !e.nombreUsuario.isNullOrBlank() -> e.nombreUsuario
        e.origen == "RFID" -> "Desconocido"
        else -> "Aplicación"
    }

    fun tipoSensor(tipo: String?): String = when (tipo) {
        "LLAVERO" -> "Llavero"
        "TARJETA" -> "Tarjeta"
        else -> "UID"
    }

    fun nombreEstado(estado: String?): String = when (estado) {
        "ACTIVO" -> "Activo"
        "INACTIVO" -> "Inactivo"
        "PERDIDO" -> "Perdido"
        "BLOQUEADO" -> "Bloqueado"
        else -> estado ?: "-"
    }

    fun colorEstado(estado: String?): Color = when (estado) {
        "ACTIVO" -> Estado.Exito
        "PERDIDO" -> Estado.Aviso
        "BLOQUEADO" -> Estado.Error
        else -> Estado.Neutro
    }

    fun nombreRol(rol: String?): String = if (rol == "ADMIN") "Administrador" else "Residente"

    fun iniciales(nombre: String?): String =
        (nombre ?: "?").trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
}
