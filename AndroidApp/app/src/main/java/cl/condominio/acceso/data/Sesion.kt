package cl.condominio.acceso.data

import android.content.Context
import androidx.core.content.edit

/** Guarda en el telefono la direccion del servidor, el token y el usuario. */
class Sesion(context: Context) {

    private val prefs = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    var urlServidor: String
        get() = prefs.getString("url", "") ?: ""
        set(valor) = prefs.edit { putString("url", valor) }

    var token: String?
        get() = prefs.getString("token", null)
        set(valor) = prefs.edit { putString("token", valor) }

    var usuario: Usuario?
        get() = prefs.getString("usuario", null)?.let {
            try { ApiCliente.gson.fromJson(it, Usuario::class.java) } catch (_: Exception) { null }
        }
        set(valor) = prefs.edit { putString("usuario", valor?.let { ApiCliente.gson.toJson(it) }) }

    fun cerrar() {
        prefs.edit {
            remove("token")
            remove("usuario")
        }
    }
}
