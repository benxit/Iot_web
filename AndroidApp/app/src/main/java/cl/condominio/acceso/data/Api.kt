package cl.condominio.acceso.data

import com.google.gson.FieldNamingPolicy
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Todas las rutas de la API REST que corre en la instancia EC2 de AWS. */
interface ApiServicio {

    @POST("api/auth/login")
    suspend fun login(@Body cuerpo: LoginPeticion): LoginRespuesta

    @GET("api/auth/yo")
    suspend fun yo(): Usuario

    // ----- Barrera -----
    @GET("api/barrera")
    suspend fun barrera(): EstadoBarrera

    @POST("api/barrera/abrir")
    suspend fun abrirBarrera(): Mensaje

    @POST("api/barrera/cerrar")
    suspend fun cerrarBarrera(): Mensaje

    // ----- Eventos (historial y tiempo real) -----
    @GET("api/eventos")
    suspend fun eventos(
        @Query("desde_id") desdeId: Long = 0,
        @Query("limite") limite: Int = 50,
        @Query("tipo") tipo: String? = null
    ): List<Evento>

    @POST("api/eventos/{id}/permitir")
    suspend fun permitir(@Path("id") id: Long): Mensaje

    @POST("api/eventos/{id}/denegar")
    suspend fun denegar(@Path("id") id: Long): Mensaje

    // ----- Sensores -----
    @GET("api/sensores")
    suspend fun sensores(): List<Sensor>

    @GET("api/sensores/ultimo-leido")
    suspend fun ultimoLeido(): UltimoLeido

    @POST("api/sensores")
    suspend fun crearSensor(@Body sensor: NuevoSensor): Mensaje

    @PATCH("api/sensores/{id}/estado")
    suspend fun cambiarEstadoSensor(@Path("id") id: Int, @Body cambio: CambioEstado): Mensaje

    @DELETE("api/sensores/{id}")
    suspend fun eliminarSensor(@Path("id") id: Int): Mensaje

    // ----- Usuarios (solo administrador) -----
    @GET("api/usuarios")
    suspend fun usuarios(): List<UsuarioDepto>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: NuevoUsuario): Mensaje

    @PUT("api/usuarios/{id}")
    suspend fun editarUsuario(@Path("id") id: Int, @Body usuario: EdicionUsuario): Mensaje

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Int): Mensaje
}

object ApiCliente {

    val gson = GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .create()

    /** Crea el cliente con la URL del servidor y el token de la sesion. */
    fun crear(urlBase: String, token: () -> String?): ApiServicio {
        val http = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor { cadena ->
                val peticion = cadena.request().newBuilder()
                token()?.let { peticion.header("Authorization", "Bearer $it") }
                cadena.proceed(peticion.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizarUrl(urlBase))
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiServicio::class.java)
    }

    /** "3.85.1.2:3000" -> "http://3.85.1.2:3000/" */
    fun normalizarUrl(texto: String): String {
        var url = texto.trim()
        if (url.isEmpty()) url = "http://127.0.0.1:3000"
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://$url"
        if (!url.endsWith("/")) url += "/"
        return url
    }

    /** Convierte cualquier error en un mensaje entendible. */
    fun mensajeDeError(e: Throwable): String = when (e) {
        is HttpException -> {
            val cuerpo = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
            val texto = try { gson.fromJson(cuerpo, Mensaje::class.java)?.error } catch (_: Exception) { null }
            texto ?: "Error del servidor (${e.code()})"
        }
        is IOException -> "No se pudo conectar con el servidor. Revisa la dirección y tu internet."
        is IllegalArgumentException -> "La dirección del servidor no es válida"
        else -> e.message ?: "Ocurrió un error inesperado"
    }
}
