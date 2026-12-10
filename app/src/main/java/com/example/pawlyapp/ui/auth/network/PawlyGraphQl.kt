
package com.example.pawlyapp.ui.auth.network

// ==========================
// IMPORTACIONES
// ==========================

import android.os.Build
import android.util.Log
import com.example.pawlyapp.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException

// Cliente HTTP
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody

// Comunicación con GraphQL mediante Retrofit
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

// Manejo de errores y tiempos de conexión
import java.io.IOException
import java.util.concurrent.TimeUnit


// ==========================
// MODELOS DE CUENTA Y SESIÓN
// ==========================

// Información básica del usuario autenticado
internal data class PawlyAccount(
    val id: String,
    val nombre: String,
    val correo: String,
    val telefono: String? = null,
    val ciudad: String? = null,
    val correoVerificado: Boolean? = null
)

// Sesión recibida al iniciar sesión
internal data class PawlySession(
    val token: String,
    val usuario: PawlyAccount
)


// ==========================
// ERRORES DE GRAPHQL
// ==========================

internal class PawlyGraphQlError(

    // Código del error enviado por el servidor
    val code: String?,

    // Tiempo de espera antes de volver a intentar
    val retryAfter: Int? = null

) : IOException()


// ==========================
// MODELOS DE REGISTRO
// ==========================

// Respuesta al solicitar un registro
internal data class InicioRegistro(

    // Indica si la solicitud fue aceptada
    val aceptado: Boolean,

    // Tiempo de vigencia del código
    val expiraEnSegundos: Int,

    // Tiempo de espera para solicitar otro código
    val reenvioEnSegundos: Int,

    // Identificador temporal y privado del registro
    val ticketRegistro: String
)

// Respuesta al verificar el correo electrónico
internal data class ResultadoRegistro(

    // Indica si el registro fue completado
    val aceptado: Boolean
)

// Respuesta al enviar o reenviar un código
internal data class EnvioCodigoCuenta(

    // Indica si la solicitud fue aceptada
    val aceptado: Boolean,

    // Tiempo de vigencia del código
    val expiraEnSegundos: Int,

    // Tiempo de espera para realizar otro envío
    val reenvioEnSegundos: Int
)


// ==========================
// MODELOS DE RECUPERACIÓN
// ==========================

// Respuesta al verificar el código de recuperación
internal data class AutorizacionRecuperacion(

    // Autorización temporal para cambiar la contraseña
    val autorizacion: String,

    // Tiempo de vigencia de la autorización
    val expiraEnSegundos: Int
)

// Respuesta al actualizar las credenciales
internal data class CredencialActualizada(

    // Indica si se requiere iniciar sesión nuevamente
    val requiereNuevoLogin: Boolean
)


// ==========================
// CLIENTE GRAPHQL
// ==========================

internal data class CambioCorreoConfirmado(val requiereNuevoLogin: Boolean)

internal val cambiarPasswordDocument = """
    mutation CambiarPassword(${'$'}passwordActual: String!, ${'$'}nuevaPassword: String!) {
        cambiarPassword(passwordActual: ${'$'}passwordActual, nuevaPassword: ${'$'}nuevaPassword) {
            requiereNuevoLogin
        }
    }
""".trimIndent()

internal object PawlyGraphQl {
    private const val camposPerfil = "id nombre correo telefono ciudad correoVerificado"

    // Las operaciones privadas reutilizan el transporte que adjunta el JWT como Bearer.
    suspend fun me(token: String): PawlyAccount = request(
        "query MiPerfil { me { $camposPerfil } }",
        "me", PawlyAccount::class.java, token
    )

    suspend fun actualizarPerfil(token: String, input: Map<String, String>): PawlyAccount = request(
        """
        mutation ActualizarPerfil(${'$'}input: ActualizarPerfilInput!) {
            actualizarPerfil(input: ${'$'}input) { $camposPerfil }
        }
        """.trimIndent(),
        "actualizarPerfil", PawlyAccount::class.java, token, mapOf("input" to input)
    )

    suspend fun solicitarCambioCorreo(
        token: String, nuevoCorreo: String, passwordActual: String
    ): EnvioCodigoCuenta = request(
        """
        mutation SolicitarCambioCorreo(${'$'}nuevoCorreo: String!, ${'$'}passwordActual: String!) {
            solicitarCambioCorreo(nuevoCorreo: ${'$'}nuevoCorreo, passwordActual: ${'$'}passwordActual) {
                aceptado expiraEnSegundos reenvioEnSegundos
            }
        }
        """.trimIndent(),
        "solicitarCambioCorreo", EnvioCodigoCuenta::class.java, token,
        mapOf("nuevoCorreo" to nuevoCorreo, "passwordActual" to passwordActual)
    )

    suspend fun cambiarPassword(token: String, passwordActual: String, nuevaPassword: String) {
        val result = request(
            cambiarPasswordDocument, "cambiarPassword", JsonObject::class.java, token,
            mapOf("passwordActual" to passwordActual, "nuevaPassword" to nuevaPassword)
        )
        val loginRequired = result.get("requiereNuevoLogin")?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
        if (loginRequired == null || !loginRequired.isBoolean || !loginRequired.asBoolean) {
            throw PawlyGraphQlError("INVALID_RESPONSE")
        }
    }

    suspend fun confirmarCambioCorreo(
        token: String, nuevoCorreo: String, codigo: String
    ): CambioCorreoConfirmado = request(
        """
        mutation ConfirmarCambioCorreo(${'$'}nuevoCorreo: String!, ${'$'}codigo: String!) {
            confirmarCambioCorreo(nuevoCorreo: ${'$'}nuevoCorreo, codigo: ${'$'}codigo) {
                requiereNuevoLogin
            }
        }
        """.trimIndent(),
        "confirmarCambioCorreo", CambioCorreoConfirmado::class.java, token,
        mapOf("nuevoCorreo" to nuevoCorreo, "codigo" to codigo)
    )




    // ==========================
    // CONFIGURACIÓN DEL SERVIDOR
    // ==========================

    // Direcciones permitidas para pruebas locales
    private val localHosts = setOf(
        "10.0.2.2",
        "localhost",
        "127.0.0.1"
    )

    // Obtiene la dirección configurada del backend.
    // En producción solamente permite HTTPS.
    private val endpoint = BuildConfig.PAWLY_GRAPHQL_URL
        .ifBlank {
            if (BuildConfig.DEBUG) localDebugUrl() else ""
        }
        .toHttpUrlOrNull()
        ?.takeIf { url ->

            // Permite HTTP local únicamente en DEBUG
            val allowLocalHttp =
                BuildConfig.DEBUG && url.host in localHosts

            (url.isHttps || allowLocalHttp) &&
                    url.username.isEmpty() &&
                    url.password.isEmpty() &&
                    url.query == null &&
                    url.fragment == null
        }

    // Indica si existe un endpoint válido
    val isConfigured: Boolean
        get() = endpoint != null

    // Conversión entre objetos Kotlin y JSON
    private val gson = Gson()


    // ==========================
    // SERVIDOR LOCAL
    // ==========================

    // Selecciona la dirección del servidor local
    // según el dispositivo utilizado.
    private fun localDebugUrl(): String =
        when (Build.HARDWARE) {

            // Emuladores de Android Studio
            "ranchu", "goldfish" -> "http://10.0.2.2:4000/"

            // Otros dispositivos
            else -> "http://127.0.0.1:4000/"
        }


    // ==========================
    // SERVICIO RETROFIT
    // ==========================

    private interface GraphQlService {

        // Todas las operaciones utilizan POST
        @POST
        suspend fun execute(

            // Dirección del servidor
            @Url url: HttpUrl,

            // Token opcional de autenticación
            @Header("Authorization")
            authorization: String?,

            // Cuerpo de la solicitud
            @Body request: GraphQlRequest

        ): Response<JsonObject>
    }

    // Estructura de una solicitud GraphQL
    private data class GraphQlRequest(

        // Query o mutation
        val query: String,

        // Variables de la operación
        val variables: Map<String, Any?>
    )


    // ==========================
    // CLIENTE HTTP
    // ==========================

    private val client by lazy {

        OkHttpClient.Builder()

            // Evita redirecciones automáticas
            .followRedirects(false)
            .followSslRedirects(false)

            // Tiempo máximo de lectura y escritura
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

            .build()
    }


    // ==========================
    // CONFIGURACIÓN DE RETROFIT
    // ==========================

    private val service by lazy {

        // Comprueba que exista un endpoint válido
        val url = checkNotNull(endpoint)

        Retrofit.Builder()

            // Dirección base del backend
            .baseUrl(
                url.newBuilder()
                    .encodedPath("/")
                    .build()
            )

            // Configuración del cliente HTTP
            .client(
                client.newBuilder()
                    .callTimeout(30, TimeUnit.SECONDS)
                    .build()
            )

            // Conversión automática de JSON
            .addConverterFactory(
                GsonConverterFactory.create(gson)
            )

            .build()

            .create(GraphQlService::class.java)
    }


    // ==========================
    // SINCRONIZACIÓN DE SALUD
    // ==========================

    // Función existente para consultar y sincronizar
    // información de salud de una mascota.
    fun healthCopy(
        petId: String,
        token: String,
        method: String,
        body: RequestBody? = null,
        revision: String? = null
    ): okhttp3.Response {

        val url = endpoint
            ?: throw PawlyGraphQlError("CONFIGURATION")

        val request = Request.Builder()

            // Construye la ruta de salud de la mascota
            .url(
                url.newBuilder()
                    .encodedPath("/salud/movil/")
                    .addPathSegment(petId)
                    .build()
            )

            // Agrega la sesión autenticada
            .header("Authorization", "Bearer $token")

            // Evita almacenar la respuesta en caché
            .header("Cache-Control", "no-store")

            // Método HTTP y cuerpo de la solicitud
            .method(method, body)

        // Control de versiones para evitar
        // sobrescribir información incorrectamente.
        if (body != null) {

            if (revision == null) {
                request.header("If-None-Match", "*")
            } else {
                request.header("If-Match", revision)
            }
        }

        return client.newCall(
            request.build()
        ).execute()
    }


    // ==========================
    // VISTA PREVIA DE PLACAS QR
    // ==========================

    // Permite consultar una placa pública
    // en el entorno local de desarrollo.
    fun localPublicPreview(id: String): String? {

        val actual = endpoint ?: return null

        // Solo permite esta función en desarrollo local
        if (
            !BuildConfig.DEBUG ||
            actual.host !in localHosts
        ) {
            return null
        }

        return actual.newBuilder()
            .encodedPath("/p/")
            .addPathSegment(id)
            .build()
            .toString()
    }


    // ==========================
    // INICIAR REGISTRO
    // ==========================

    // Envía los datos del usuario al servidor.
    // El backend genera y envía el código de verificación.
    // Todavía no se crea una cuenta activa.
    suspend fun iniciarRegistro(
        nombre: String,
        correo: String,
        password: String
    ): InicioRegistro {

        return request(

            // Mutación definida por el backend
            document = """
                mutation IniciarRegistro(
                    ${'$'}input: IniciarRegistroInput!
                ) {
                    iniciarRegistro(input: ${'$'}input) {
                        aceptado
                        expiraEnSegundos
                        reenvioEnSegundos
                        ticketRegistro
                    }
                }
            """.trimIndent(),

            // Campo de respuesta
            field = "iniciarRegistro",

            // Modelo de respuesta
            type = InicioRegistro::class.java,

            // No requiere autenticación
            token = null,

            // Variables enviadas al servidor
            variables = mapOf(
                "input" to mapOf(
                    "nombre" to nombre.trim(),
                    "correo" to correo.trim().lowercase(),
                    "password" to password
                )
            )
        )
    }


    // ==========================
    // VERIFICAR CORREO
    // ==========================

    // Valida el código recibido por correo.
    // Si es correcto, el backend completa el registro.
    suspend fun verificarCorreo(
        correo: String,
        ticketRegistro: String,
        codigo: String
    ): ResultadoRegistro {

        return request(

            // Mutación de verificación
            document = """
                mutation VerificarCorreo(
                    ${'$'}correo: String!,
                    ${'$'}ticketRegistro: String!,
                    ${'$'}codigo: String!
                ) {
                    verificarCorreo(
                        correo: ${'$'}correo,
                        ticketRegistro: ${'$'}ticketRegistro,
                        codigo: ${'$'}codigo
                    ) {
                        aceptado
                    }
                }
            """.trimIndent(),

            field = "verificarCorreo",

            type = ResultadoRegistro::class.java,

            // No requiere una sesión activa
            token = null,

            // Datos necesarios para verificar el registro
            variables = mapOf(
                "correo" to correo.trim().lowercase(),
                "ticketRegistro" to ticketRegistro,
                "codigo" to codigo
            )
        )
    }


    // ==========================
    // REENVIAR CÓDIGO DE REGISTRO
    // ==========================

    // Solicita un nuevo código de verificación.
    // El backend invalida el código anterior.
    suspend fun reenviarCodigoVerificacion(
        ticketRegistro: String
    ): EnvioCodigoCuenta {

        return request(

            document = """
                mutation ReenviarCodigoVerificacion(
                    ${'$'}ticketRegistro: String!
                ) {
                    reenviarCodigoVerificacion(
                        ticketRegistro: ${'$'}ticketRegistro
                    ) {
                        aceptado
                        expiraEnSegundos
                        reenvioEnSegundos
                    }
                }
            """.trimIndent(),

            field = "reenviarCodigoVerificacion",

            type = EnvioCodigoCuenta::class.java,

            // Operación pública
            token = null,

            // Identificador temporal del registro
            variables = mapOf(
                "ticketRegistro" to ticketRegistro
            )
        )
    }


    // ==========================
    // SOLICITAR RECUPERACIÓN
    // ==========================

    // Solicita un código para recuperar la contraseña.
    // También permite reenviar el código.
    suspend fun solicitarRecuperacionPassword(
        correo: String
    ): EnvioCodigoCuenta {

        return request(

            // Mutación de recuperación de contraseña
            document = """
                mutation SolicitarRecuperacionPassword(
                    ${'$'}correo: String!
                ) {
                    solicitarRecuperacionPassword(
                        correo: ${'$'}correo
                    ) {
                        aceptado
                        expiraEnSegundos
                        reenvioEnSegundos
                    }
                }
            """.trimIndent(),

            // Campo de respuesta
            field = "solicitarRecuperacionPassword",

            // Reutiliza el modelo de envío de códigos
            type = EnvioCodigoCuenta::class.java,

            // No requiere iniciar sesión
            token = null,

            // Correo electrónico del usuario
            variables = mapOf(
                "correo" to correo.trim().lowercase()
            )
        )
    }


    // ==========================
    // VERIFICAR CÓDIGO
    // DE RECUPERACIÓN
    // ==========================

    // Valida el código recibido por correo.
    // Si es correcto, devuelve una autorización
    // temporal para restablecer la contraseña.
    suspend fun verificarCodigoRecuperacion(
        correo: String,
        codigo: String
    ): AutorizacionRecuperacion {

        return request(

            // Mutación de verificación
            document = """
                mutation VerificarCodigoRecuperacion(
                    ${'$'}correo: String!,
                    ${'$'}codigo: String!
                ) {
                    verificarCodigoRecuperacion(
                        correo: ${'$'}correo,
                        codigo: ${'$'}codigo
                    ) {
                        autorizacion
                        expiraEnSegundos
                    }
                }
            """.trimIndent(),

            // Campo de respuesta
            field = "verificarCodigoRecuperacion",

            // Modelo de autorización temporal
            type = AutorizacionRecuperacion::class.java,

            // Operación pública
            token = null,

            // Correo y código de seis dígitos
            variables = mapOf(
                "correo" to correo.trim().lowercase(),
                "codigo" to codigo
            )
        )
    }


    // ==========================
    // RESTABLECER CONTRASEÑA
    // ==========================

    // Utiliza la autorización temporal para guardar
    // la nueva contraseña del usuario.
    // El backend revoca las sesiones anteriores.
    suspend fun restablecerPassword(
        autorizacion: String,
        nuevaPassword: String
    ): CredencialActualizada {

        return request(

            // Mutación para actualizar la contraseña
            document = """
                mutation RestablecerPassword(
                    ${'$'}autorizacion: String!,
                    ${'$'}nuevaPassword: String!
                ) {
                    restablecerPassword(
                        autorizacion: ${'$'}autorizacion,
                        nuevaPassword: ${'$'}nuevaPassword
                    ) {
                        requiereNuevoLogin
                    }
                }
            """.trimIndent(),

            // Campo de respuesta
            field = "restablecerPassword",

            // Modelo de credenciales actualizadas
            type = CredencialActualizada::class.java,

            // No requiere token de sesión
            token = null,

            // Autorización temporal y contraseña nueva
            variables = mapOf(
                "autorizacion" to autorizacion,
                "nuevaPassword" to nuevaPassword
            )
        )
    }


    // ==========================
    // INICIAR SESIÓN
    // ==========================

    // Función existente de autenticación.
    // También es utilizada por el acceso biométrico.
    suspend fun login(
        email: String,
        password: String
    ): PawlySession {

        val result = request(

            document = """
                mutation LoginAndroid(
                    ${'$'}correo: String!,
                    ${'$'}password: String!
                ) {
                    login(
                        correo: ${'$'}correo,
                        password: ${'$'}password
                    ) {
                        token
                        usuario {
                            id
                            nombre
                            correo
                        }
                    }
                }
            """.trimIndent(),

            variables = mapOf(
                "correo" to email,
                "password" to password
            ),

            field = "login",

            type = PawlySession::class.java
        )

        // Verifica que la sesión recibida sea válida
        require(
            result.token.isNotBlank() &&
                    result.usuario.id.isNotBlank()
        )

        return result
    }


    // ==========================
    // CERRAR SESIÓN
    // ==========================

    // Revoca la sesión actual en el backend.
    suspend fun logout(token: String) {

        request(
            document = "mutation LogoutAndroid { logout }",
            field = "logout",
            type = Boolean::class.javaObjectType,
            token = token
        )
    }


    // ==========================
    // SOLICITUD GENÉRICA GRAPHQL
    // ==========================

    // Función reutilizable para todas las
    // queries y mutations del backend.
    suspend fun <T> request(

        // Documento GraphQL
        document: String,

        // Campo esperado en la respuesta
        field: String,

        // Modelo Kotlin de respuesta
        type: Class<T>,

        // Token opcional
        token: String? = null,

        // Variables de la operación
        variables: Map<String, Any?> = emptyMap()
    ): T = requestOrNull(document, field, type, token, variables) ?: throw PawlyGraphQlError(null)

    /** Igual que [request], pero devuelve null cuando la API responde explícitamente `field: null`. */
    suspend fun <T> requestOrNull(
        document: String,
        field: String,
        type: Class<T>,
        token: String? = null,
        variables: Map<String, Any?> = emptyMap()
    ): T? {

        // Comprueba la configuración del servidor
        val url = endpoint
            ?: throw PawlyGraphQlError("CONFIGURATION")

        val diagnose = BuildConfig.DEBUG && field in profileOperations
        // Solo metadatos fijos. No se registran cabeceras, documentos, variables ni mensajes del servidor.
        if (diagnose) Log.d("PawlyPerfil", "operacion=$field fase=envio autenticada=${token != null}")
        val response = try {
            service.execute(url, token?.let { "Bearer $it" }, GraphQlRequest(document, variables))
        } catch (error: JsonParseException) {
            if (diagnose) Log.w("PawlyPerfil", "operacion=$field fase=decodificar_http")
            if (field in profileOperations) throw PawlyGraphQlError("INVALID_RESPONSE")
            throw error
        } catch (error: IOException) {
            if (diagnose) Log.w("PawlyPerfil", "operacion=$field fase=conexion")
            throw error
        }

        val status = response.code()
        val headerRetryAfter = response.headers()["Retry-After"]?.toIntOrNull()
        val profileOperation = field in profileOperations
        val body = if (response.isSuccessful) {
            response.body()
        } else {
            response.errorBody()?.use { errorBody ->
                if (profileOperation) runCatching {
                    gson.fromJson(errorBody.charStream(), JsonObject::class.java)
                }.getOrNull() else null
            }
        }
        val extensions = body?.get("errors")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
            ?.let { error ->
                error.get("extensions")?.takeIf { it.isJsonObject }?.asJsonObject ?: JsonObject()
            }
        val httpCode = when (status) {
            401 -> "UNAUTHENTICATED"
            403 -> "FORBIDDEN"
            429 -> "RATE_LIMITED"
            503 -> "SERVICE_UNAVAILABLE"
            else -> null
        }
        if (!response.isSuccessful || extensions != null) {
            val serverCode = extensions?.get("code")?.takeIf { it.isJsonPrimitive }?.asString
            val code = if (profileOperation) {
                serverCode?.takeIf { it in profileErrorCodes } ?: httpCode ?: "REQUEST_REJECTED"
            } else serverCode ?: httpCode
            val retryAfter = extensions?.get("retryAfter")?.takeIf { it.isJsonPrimitive }
                ?.asString?.toIntOrNull() ?: headerRetryAfter
            if (diagnose) Log.w("PawlyPerfil", "operacion=$field fase=rechazo http=$status codigo=$code")
            throw PawlyGraphQlError(code, retryAfter)
        }

        val data = body?.get("data")?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get(field)
        if (!profileOperation && data?.isJsonNull == true) return null
        val decoded = try {
            data?.takeUnless { it.isJsonNull }?.let { gson.fromJson(it, type) }
        } catch (error: JsonParseException) {
            if (!profileOperation) throw error
            null
        }
        if (decoded == null) {
            if (diagnose) Log.w("PawlyPerfil", "operacion=$field fase=decodificar_datos http=$status")
            throw PawlyGraphQlError(if (profileOperation) "INVALID_RESPONSE" else null)
        }
        if (diagnose) Log.d("PawlyPerfil", "operacion=$field fase=respuesta http=$status")
        return decoded
    }

    private val profileOperations = setOf(
        "me", "actualizarPerfil", "solicitarCambioCorreo", "confirmarCambioCorreo", "cambiarPassword"
    )
    private val profileErrorCodes = setOf(
        "UNAUTHENTICATED", "FORBIDDEN", "RATE_LIMITED", "SERVICE_UNAVAILABLE",
        "INVALID_CREDENTIALS", "EMAIL_UNAVAILABLE", "INVALID_CODE", "BAD_USER_INPUT",
        "STALE_AUTHORIZATION", "GRAPHQL_PARSE_FAILED", "GRAPHQL_VALIDATION_FAILED",
        "BAD_REQUEST", "INTERNAL_SERVER_ERROR"
    )
}
