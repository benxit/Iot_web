package cl.condominio.acceso.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.condominio.acceso.data.ApiCliente
import cl.condominio.acceso.data.ApiServicio
import cl.condominio.acceso.data.CambioEstado
import cl.condominio.acceso.data.EdicionUsuario
import cl.condominio.acceso.data.EstadoBarrera
import cl.condominio.acceso.data.Evento
import cl.condominio.acceso.data.LoginPeticion
import cl.condominio.acceso.data.NuevoSensor
import cl.condominio.acceso.data.NuevoUsuario
import cl.condominio.acceso.data.Sensor
import cl.condominio.acceso.data.Sesion
import cl.condominio.acceso.data.Usuario
import cl.condominio.acceso.data.UsuarioDepto
import cl.condominio.acceso.util.Formato
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Estado de la app y llamadas a la API.
 * Cada 2 segundos consulta eventos nuevos y el estado de la barrera.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val sesion = Sesion(app)
    private var api: ApiServicio = ApiCliente.crear(sesion.urlServidor) { sesion.token }

    private val _usuario = MutableStateFlow(if (sesion.token != null) sesion.usuario else null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    private val _urlServidor = MutableStateFlow(sesion.urlServidor)
    val urlServidor: StateFlow<String> = _urlServidor.asStateFlow()

    private val _barrera = MutableStateFlow<EstadoBarrera?>(null)
    val barrera: StateFlow<EstadoBarrera?> = _barrera.asStateFlow()

    private val _enVivo = MutableStateFlow<List<Evento>>(emptyList())
    val enVivo: StateFlow<List<Evento>> = _enVivo.asStateFlow()

    private val _historial = MutableStateFlow<List<Evento>>(emptyList())
    val historial: StateFlow<List<Evento>> = _historial.asStateFlow()

    private val _sensores = MutableStateFlow<List<Sensor>>(emptyList())
    val sensores: StateFlow<List<Sensor>> = _sensores.asStateFlow()

    private val _usuarios = MutableStateFlow<List<UsuarioDepto>>(emptyList())
    val usuarios: StateFlow<List<UsuarioDepto>> = _usuarios.asStateFlow()

    // Intento de acceso rechazado que espera respuesta (permitir / denegar)
    private val _intento = MutableStateFlow<Evento?>(null)
    val intento: StateFlow<Evento?> = _intento.asStateFlow()

    private val _conectado = MutableStateFlow(true)
    val conectado: StateFlow<Boolean> = _conectado.asStateFlow()

    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado.asStateFlow()

    private val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    private var ultimoId = 0L
    private var primeraCarga = true

    init {
        if (_usuario.value != null) verificarSesion()
    }

    private fun avisar(texto: String) {
        _mensajes.tryEmit(texto)
    }

    // Ejecuta una llamada a la API y muestra el error si falla
    private suspend fun <T> intentar(accion: suspend () -> T): T? = try {
        accion()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e is HttpException && e.code() == 401 && _usuario.value != null) {
            cerrarSesion()
            avisar("Tu sesión expiró. Ingresa nuevamente.")
        } else {
            avisar(ApiCliente.mensajeDeError(e))
        }
        null
    }

    // ----- Sesion -----

    fun iniciarSesion(url: String, email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            avisar("Ingresa tu correo y contraseña")
            return
        }
        viewModelScope.launch {
            _ocupado.value = true
            val urlLimpia = ApiCliente.normalizarUrl(url)
            sesion.urlServidor = urlLimpia
            _urlServidor.value = urlLimpia
            sesion.cerrar()
            api = ApiCliente.crear(urlLimpia) { sesion.token }

            val respuesta = intentar { api.login(LoginPeticion(email.trim(), password)) }
            if (respuesta?.token != null && respuesta.usuario != null) {
                sesion.token = respuesta.token
                sesion.usuario = respuesta.usuario
                reiniciarDatos()
                _usuario.value = respuesta.usuario
                avisar("Sesión iniciada: ${respuesta.usuario.nombre}")
            }
            _ocupado.value = false
        }
    }

    private fun verificarSesion() {
        viewModelScope.launch {
            try {
                val yo = api.yo()
                sesion.usuario = yo
                _usuario.value = yo
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 401 || e.code() == 403) {
                    cerrarSesion()
                    avisar(ApiCliente.mensajeDeError(e))
                }
            } catch (_: Exception) {
                // sin internet: se mantiene la sesion guardada
            }
        }
    }

    fun cerrarSesion() {
        sesion.cerrar()
        _usuario.value = null
        reiniciarDatos()
    }

    private fun reiniciarDatos() {
        ultimoId = 0L
        primeraCarga = true
        _barrera.value = null
        _enVivo.value = emptyList()
        _historial.value = emptyList()
        _sensores.value = emptyList()
        _usuarios.value = emptyList()
        _intento.value = null
    }

    // ----- Tiempo real -----

    // Se ejecuta mientras la app esta en primer plano
    suspend fun tiempoReal() {
        while (true) {
            if (_usuario.value != null) actualizarEnVivo()
            delay(2000)
        }
    }

    private suspend fun actualizarEnVivo() {
        try {
            _barrera.value = api.barrera()

            if (primeraCarga) {
                val lista = api.eventos(limite = 60)
                _enVivo.value = lista
                ultimoId = lista.maxOfOrNull { it.idEvento } ?: 0L
                primeraCarga = false
                // Muestra un intento rechazado sin responder de hace menos de 1 minuto
                lista.firstOrNull {
                    it.tipoEvento == "ACCESO_RECHAZADO" && it.atendido == 0 &&
                        (Formato.local(it.fechaHora)?.let { f ->
                            System.currentTimeMillis() - f.toInstant().toEpochMilli() < 60_000
                        } ?: false)
                }?.let { _intento.value = it }
            } else {
                val nuevos = api.eventos(desdeId = ultimoId, limite = 50)
                if (nuevos.isNotEmpty()) {
                    _enVivo.value = (nuevos + _enVivo.value).take(150)
                    ultimoId = maxOf(ultimoId, nuevos.maxOf { it.idEvento })

                    nuevos.firstOrNull { it.tipoEvento == "ACCESO_RECHAZADO" && it.atendido == 0 }
                        ?.let { _intento.value = it }
                    nuevos.firstOrNull { it.tipoEvento == "ACCESO_VALIDO" }
                        ?.let { avisar("Acceso permitido: ${Formato.quien(it)}") }
                }
            }
            _conectado.value = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401) {
                cerrarSesion()
                avisar("Tu sesión expiró. Ingresa nuevamente.")
            }
            _conectado.value = false
        } catch (_: Exception) {
            _conectado.value = false
        }
    }

    // ----- Barrera -----

    fun abrirBarrera() = accionBarrera(abrir = true)
    fun cerrarBarrera() = accionBarrera(abrir = false)

    private fun accionBarrera(abrir: Boolean) {
        viewModelScope.launch {
            _ocupado.value = true
            val r = intentar { if (abrir) api.abrirBarrera() else api.cerrarBarrera() }
            r?.mensaje?.let { avisar(it) }
            _ocupado.value = false
            delay(1500)
            actualizarEnVivo()
        }
    }

    fun responderIntento(evento: Evento, permitir: Boolean) {
        _intento.value = null
        viewModelScope.launch {
            val r = intentar {
                if (permitir) api.permitir(evento.idEvento) else api.denegar(evento.idEvento)
            }
            r?.mensaje?.let { avisar(it) }
        }
    }

    fun descartarIntento() {
        _intento.value = null
    }

    // ----- Historial -----

    fun cargarHistorial(tipo: String?) {
        viewModelScope.launch {
            _ocupado.value = true
            intentar { api.eventos(limite = 200, tipo = tipo) }?.let { _historial.value = it }
            _ocupado.value = false
        }
    }

    // ----- Sensores -----

    fun cargarSensores() {
        viewModelScope.launch {
            intentar { api.sensores() }?.let { _sensores.value = it }
        }
    }

    fun ultimoUidLeido(alObtener: (String) -> Unit) {
        viewModelScope.launch {
            intentar { api.ultimoLeido() }?.codigoSensor?.let(alObtener)
        }
    }

    fun crearSensor(nuevo: NuevoSensor, alTerminar: (Boolean) -> Unit) {
        viewModelScope.launch {
            _ocupado.value = true
            val r = intentar { api.crearSensor(nuevo) }
            _ocupado.value = false
            if (r != null) {
                avisar(r.mensaje ?: "Sensor registrado")
                cargarSensores()
            }
            alTerminar(r != null)
        }
    }

    fun cambiarEstadoSensor(sensor: Sensor, estado: String) {
        viewModelScope.launch {
            val r = intentar { api.cambiarEstadoSensor(sensor.idSensor, CambioEstado(estado)) }
            if (r != null) {
                avisar("${Formato.tipoSensor(sensor.tipo)} ${sensor.codigoSensor}: ${Formato.nombreEstado(estado)}")
                cargarSensores()
            }
        }
    }

    fun eliminarSensor(sensor: Sensor) {
        viewModelScope.launch {
            val r = intentar { api.eliminarSensor(sensor.idSensor) }
            if (r != null) {
                avisar(r.mensaje ?: "Sensor eliminado")
                cargarSensores()
            }
        }
    }

    // ----- Usuarios -----

    fun cargarUsuarios() {
        if (_usuario.value?.esAdmin != true) return
        viewModelScope.launch {
            intentar { api.usuarios() }?.let { _usuarios.value = it }
        }
    }

    fun crearUsuario(nuevo: NuevoUsuario, alTerminar: (Boolean) -> Unit) {
        viewModelScope.launch {
            _ocupado.value = true
            val r = intentar { api.crearUsuario(nuevo) }
            _ocupado.value = false
            if (r != null) {
                avisar(r.mensaje ?: "Usuario creado")
                cargarUsuarios()
            }
            alTerminar(r != null)
        }
    }

    fun editarUsuario(id: Int, edicion: EdicionUsuario, alTerminar: (Boolean) -> Unit) {
        viewModelScope.launch {
            _ocupado.value = true
            val r = intentar { api.editarUsuario(id, edicion) }
            _ocupado.value = false
            if (r != null) {
                avisar(r.mensaje ?: "Usuario actualizado")
                cargarUsuarios()
            }
            alTerminar(r != null)
        }
    }

    fun eliminarUsuario(id: Int, alTerminar: (Boolean) -> Unit) {
        viewModelScope.launch {
            val r = intentar { api.eliminarUsuario(id) }
            if (r != null) {
                avisar(r.mensaje ?: "Usuario eliminado")
                cargarUsuarios()
                cargarSensores()
            }
            alTerminar(r != null)
        }
    }
}
