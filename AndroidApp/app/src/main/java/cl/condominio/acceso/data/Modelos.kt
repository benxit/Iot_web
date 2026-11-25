package cl.condominio.acceso.data

// Modelos que llegan desde la API en AWS.
// Gson convierte automaticamente "id_usuario" <-> idUsuario (snake_case <-> camelCase).

data class Departamento(
    val numero: String? = null,
    val torre: String? = null,
    val condominio: String? = null
)

data class Usuario(
    val idUsuario: Int = 0,
    val nombre: String? = null,
    val email: String? = null,
    val rol: String? = null,
    val estado: String? = null,
    val telefono: String? = null,
    val rut: String? = null,
    val idDepartamento: Int = 0,
    val departamento: Departamento? = null
) {
    val esAdmin: Boolean get() = rol == "ADMIN"
}

data class LoginPeticion(val email: String, val password: String)

data class LoginRespuesta(val token: String? = null, val usuario: Usuario? = null)

data class Mensaje(val mensaje: String? = null, val error: String? = null)

data class EstadoBarrera(
    val estado: String? = null,
    val nodemcuEnLinea: Boolean = false,
    val ultimoContacto: String? = null
) {
    val abierta: Boolean get() = estado == "ABIERTA"
}

data class Evento(
    val idEvento: Long = 0,
    val tipoEvento: String? = null,
    val resultado: String? = null,
    val origen: String? = null,
    val detalle: String? = null,
    val atendido: Int = 0,
    val fechaHora: String? = null,
    val codigoSensor: String? = null,
    val tipoSensor: String? = null,
    val nombreUsuario: String? = null,
    val departamento: String? = null
)

data class Sensor(
    val idSensor: Int = 0,
    val codigoSensor: String? = null,
    val tipo: String? = null,
    val estado: String? = null,
    val descripcion: String? = null,
    val fechaAlta: String? = null,
    val idUsuario: Int? = null,
    val nombreUsuario: String? = null
)

data class NuevoSensor(
    val codigoSensor: String,
    val tipo: String,
    val estado: String,
    val idUsuario: Int?,
    val descripcion: String?
)

data class CambioEstado(val estado: String)

data class UltimoLeido(val codigoSensor: String? = null, val fechaHora: String? = null)

data class UsuarioDepto(
    val idUsuario: Int = 0,
    val nombre: String? = null,
    val email: String? = null,
    val rol: String? = null,
    val estado: String? = null,
    val telefono: String? = null,
    val rut: String? = null,
    val sensores: Int = 0
)

data class NuevoUsuario(
    val nombre: String,
    val email: String,
    val password: String,
    val telefono: String?,
    val rut: String?
)

data class EdicionUsuario(
    val nombre: String,
    val email: String,
    val telefono: String?,
    val rut: String?,
    val estado: String,
    val password: String?
)
