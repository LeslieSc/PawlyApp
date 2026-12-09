# Auditoría de funciones de cuenta de PawlyApp

Revisión estática del 8 de diciembre de 2026. Android se revisó en `main` (`36b58f7`) y el backend en la copia local de `master` (`436f9f50111159d121e0c41f0f7ae021483dc603`). Ambos árboles estaban limpios al inicio. La disponibilidad de operaciones se determinó a partir del esquema y los resolvers. Queda sin verificar qué revisión está desplegada. No se ejecutó la app ni se hicieron llamadas al backend o a las bases de datos. [Repositorio BDpawlyapp](https://github.com/Beca1804/BDpawlyapp)

## Estado de las cuatro funciones

| Función | Android | Backend GraphQL |
| --- | --- | --- |
| Crear cuenta | Falta el flujo completo. El login existente abre una sesión de una cuenta ya creada. | Disponible mediante `crearUsuario`. Devuelve el usuario y el inicio de sesión es una operación independiente. |
| Olvidé mi contraseña | El botón de `LoginScreenView` tiene un TODO. Faltan pantallas, rutas, estado y llamadas de solicitud y confirmación. | Faltan ambas operaciones. No se encontró un servicio de envío de correo para recuperación en el código y las dependencias revisados. |
| Editar mi perfil | Perfil muestra nombre y correo de la sesión local. El control de edición tiene un TODO. El botón homónimo en Salud edita el perfil de la mascota. | Se puede consultar el perfil mediante `me` u `obtenerUsuario`. Falta una mutación de actualización. |
| Cambiar contraseña | La opción de Perfil tiene un TODO. Faltan formulario, ruta, estado y llamada de guardado. | Falta una mutación de cambio autenticado. |

El acceso anterior utiliza Retrofit con `POST api/auth/login/` y `POST api/auth/logout/`. Su nombre de usuario y correo se muestran en Perfil cuando está activa esa sesión. Ninguna de las cuatro funciones usa ese REST en el código Android revisado. Cuenta Pawly usa GraphQL para iniciar y cerrar sesión. `PawlyAccount` conserva únicamente `id`, `nombre` y `correo`. `HomePersonalinformationViewModel.readProfile()` lee el resumen guardado sin consultar `me`.

## Contrato GraphQL disponible

| Operación | Argumentos y retorno | Acceso y comportamiento |
| --- | --- | --- |
| Mutación `crearUsuario` | `input: CrearUsuarioInput!` → `Usuario!` | Alta pública. Guarda `USUARIO` y `ACTIVO` en MongoDB y asigna `TUTOR` en Neo4j. Si falla la asignación, la cuenta puede quedar guardada aunque GraphQL devuelva un error. Un reintento podría topar con el correo único. |
| Query `me` | Sin argumentos → `Usuario!` | Requiere sesión válida. Devuelve el usuario del contexto. Sirve para cargar la cuenta actual. |
| Query `obtenerUsuario` | `id: ID!` → `Usuario` | Requiere sesión válida, permiso RBAC de `/mi-perfil` para `QUERY` / `miPerfil` y que el ID sea el propio. `miPerfil` es el nombre usado en RBAC. |
| Query `listarUsuarios` | Sin argumentos → `[Usuario!]!` | Operación administrativa protegida por RBAC en `/admin/usuarios`. |
| Mutación `login` | `correo: String!`, `password: String!` → `AuthPayload!` | Emite una sesión registrada en Redis. `AuthPayload` tiene `token: String!` y `usuario: Usuario!`. |
| Mutación `logout` | Sin argumentos → `Boolean!` | Requiere sesión válida y revoca en Redis la sesión de la petición. |

`CrearUsuarioInput` exige `nombre: String!`, `correo: String!` y `password: String!`. Son opcionales `telefono: String`, `fotoPerfil: String` y `ciudad: String`.

`Usuario` expone `id: ID!`, `nombre: String!`, `correo: String!`, `telefono: String`, `fotoPerfil: String`, `ciudad: String`, `estado: String!` y `rol: String!`. En el modelo Mongoose, el nombre admite de 2 a 100 caracteres, el correo se recorta, se normaliza a minúsculas y tiene índice único, y la ciudad admite hasta 100 caracteres. El guardado de contraseña exige al menos 8 caracteres y un carácter especial de la lista definida en el modelo. El hook de guardado genera un hash bcrypt. El campo `fotoPerfil` es una cadena. El contrato de alta carece de un mecanismo de subida de archivos.

Las peticiones autenticadas usan el encabezado `Authorization` con esquema Bearer. El cliente existente toma el primer error GraphQL y conserva su código de extensión cuando existe. La gestión de mensajes de validación, duplicados y alta parcial necesita un contrato de errores si la interfaz debe distinguir esos casos.

[Esquema GraphQL](https://github.com/Beca1804/BDpawlyapp/blob/436f9f50111159d121e0c41f0f7ae021483dc603/src/graphql/schema.graphql) · [Resolvers](https://github.com/Beca1804/BDpawlyapp/blob/436f9f50111159d121e0c41f0f7ae021483dc603/src/graphql/resolvers.js) · [Modelo de usuario](https://github.com/Beca1804/BDpawlyapp/blob/436f9f50111159d121e0c41f0f7ae021483dc603/src/infrastructure/mongoose/UsuarioModel.js)

## Navegación y dependencias

- `MainActivity.kt` inicia Compose. `ui/navigation/AppNavigation.kt` contiene el grafo raíz con `onboarding`, `login` y `tabs`. El login correcto entra en `tabs`. Dentro de ese grafo, `personal_info` abre Perfil. Las cuatro funciones carecen de destino propio. Alta y recuperación corresponden al flujo previo a la sesión. Edición y cambio pertenecen al área autenticada de Perfil.
- **Alta y consulta de perfil.** Android ya dispone de Compose, Navigation Compose, corrutinas, Retrofit 2.11.0, OkHttp y Gson. Se puede aprovechar `PawlyGraphQl.request()` con variables y encabezado de sesión cuando corresponda. El alta necesita el backend con MongoDB y Neo4j operativos. El inicio de sesión posterior también usa Redis. `PAWLY_GRAPHQL_URL` configura el origen. Release exige HTTPS.
- **Recuperación.** Hace falta un contrato en dos pasos y un canal de entrega verificado, normalmente correo mediante un proveedor transaccional o SMTP desde el servidor. Hace falta almacenar el estado de recuperación de uso único y con vencimiento en el servidor, limitar solicitudes y devolver una respuesta uniforme al solicitarlas. Redis o MongoDB ya existen en el proyecto. Un código introducido en la app evita depender de enlaces. Si se elige un enlace, hace falta definir su destino y, si debe abrir Android, configurar App Links. Las credenciales de correo corresponden al servidor.
- **Edición.** Hace falta una mutación autenticada que derive el propietario de la sesión, defina qué campos son editables y devuelva el perfil actualizado. Android necesita un estado de perfil actualizado después del guardado. Si se admite cambiar correo, hay que definir verificación y cómo afecta al próximo inicio de sesión. Si el alcance exige subir una foto desde el teléfono, hace falta un servicio privado de carga y almacenamiento con un contrato de acceso. Una foto por URL puede usar el tipo de campo existente.
- **Cambio de contraseña.** Hace falta una mutación autenticada que compruebe la contraseña actual, aplique la política de contraseña y use un camino de persistencia que ejecute el hash. Tanto para cambio como para recuperación, queda por definir qué sesiones Redis se revocan y cómo se vuelve a autenticar el usuario. El `logout` actual solo revoca la sesión utilizada.
- **Biometría y datos locales.** En esta revisión, la biometría de Cuenta Pawly lee email y contraseña mediante un cifrado protegido por Android Keystore, inicia sesión vía GraphQL y comprueba el ID esperado. Si el correo o la contraseña cambian, las credenciales biométricas anteriores pueden dejar de autenticar. La futura implementación debe definir cuándo pedir autenticación manual y volver a configurar el acceso mediante el flujo existente. La identidad de Salud se vincula al ID de Pawly, por lo que debe conservarse ese ID al editar la cuenta. La auditoría no accedió a preferencias de dispositivos ni a valores de credenciales.

## Árbol completo

Rutas bajo `app/src/main/java/com/example/pawlyapp/ui/`.

```text
auth/
├── data/
│   ├── BiometricCredentials.kt
│   └── SessionPreferences.kt
├── model/
│   └── AuthModel.kt
├── network/
│   ├── AuthService.kt
│   ├── PawlyGraphQl.kt
│   └── PawlyPets.kt
├── view/
│   └── LoginScreenView.kt
└── viewmodel/
    ├── LoginViewModel.kt
    └── LogoutViewModel.kt

personalinformation/
└── homePersonalinformation/
    ├── model/
    │   └── HomePersonalinformationModel.kt
    ├── view/
    │   └── HomePersonalinformationView.kt
    └── viewmodel/
        └── HomePersonalinformationViewModel.kt
```

## Código fuente existente

Se incluyen íntegros los archivos Android de ambos árboles, el grafo de navegación y su punto de entrada. Los nombres de campos de autenticación y constantes de almacenamiento que aparecen en el código son identificadores, sin valores de credenciales de usuarios.

### app/src/main/java/com/example/pawlyapp/ui/auth/data/BiometricCredentials.kt

~~~kotlin

package com.example.pawlyapp.ui.auth.data

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class BiometricCredentials(context: Context) {

    private val preferences = context.getSharedPreferences(
        "pawly_biometric_credentials",
        Context.MODE_PRIVATE
    )

    private val keyAlias = "pawly_biometric_key"

    private val keyStore by lazy {
        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }
    }

    data class Credentials(
        val userId: String,
        val email: String,
        val password: String
    )

    // ==========================
    // CREAR CLAVE SEGURA
    // ==========================

    private fun createKey(): SecretKey {

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val builder = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG
            )
        } else {
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        generator.init(builder.build())

        return generator.generateKey()
    }

    // ==========================
    // OBTENER CLAVE
    // ==========================

    private fun getKey(): SecretKey {

        return keyStore.getKey(keyAlias, null) as? SecretKey
            ?: error("No existe una clave biométrica")
    }

    // ==========================
    // PREPARAR CIFRADO
    // ==========================

    fun encryptionCipher(): Cipher {

        val key = keyStore.getKey(keyAlias, null)
                as? SecretKey ?: createKey()

        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key)
        }
    }

    // ==========================
    // GUARDAR CREDENCIALES
    // ==========================

    fun saveCredentials(
        cipher: Cipher,
        userId: String,
        email: String,
        password: String
    ) {

        require(userId.isNotBlank())
        require(email.isNotBlank())
        require(password.isNotBlank())

        val data = JSONObject()
            .put("userId", userId)
            .put("email", email)
            .put("password", password)
            .toString()
            .toByteArray(Charsets.UTF_8)

        try {

            val encrypted = cipher.doFinal(data)

            check(
                preferences.edit()
                    .putString(
                        "credentials",
                        Base64.encodeToString(
                            encrypted,
                            Base64.NO_WRAP
                        )
                    )
                    .putString(
                        "iv",
                        Base64.encodeToString(
                            cipher.iv,
                            Base64.NO_WRAP
                        )
                    )
                    .putString("ownerId", userId)
                    .commit()
            )

        } finally {
            data.fill(0)
        }
    }

    // ==========================
    // IDENTIFICAR CUENTA
    // ==========================

    fun ownerId(): String? {

        return preferences.getString("ownerId", null)
    }

    fun belongsTo(userId: String): Boolean {

        return hasCredentials() &&
                ownerId() == userId
    }

    // ==========================
    // COMPROBAR CREDENCIALES
    // ==========================

    fun hasCredentials(): Boolean {

        return try {

            preferences.contains("credentials") &&
                    preferences.contains("iv") &&
                    !ownerId().isNullOrBlank() &&
                    keyStore.containsAlias(keyAlias)

        } catch (_: Exception) {
            false
        }
    }

    // ==========================
    // PREPARAR DESCIFRADO
    // ==========================

    fun decryptionCipher(): Cipher {

        check(hasCredentials()) {
            "No existen credenciales biométricas válidas"
        }

        val iv = Base64.decode(
            preferences.getString("iv", null)
                ?: error("No existe IV"),
            Base64.NO_WRAP
        )

        return Cipher.getInstance("AES/GCM/NoPadding").apply {

            init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(128, iv)
            )
        }
    }

    // ==========================
    // RECUPERAR CREDENCIALES
    // ==========================

    fun readCredentials(cipher: Cipher): Credentials {

        check(hasCredentials())

        val encrypted = Base64.decode(
            preferences.getString("credentials", null)
                ?: error("No existen credenciales"),
            Base64.NO_WRAP
        )

        val decrypted = cipher.doFinal(encrypted)

        try {

            val data = JSONObject(
                decrypted.toString(Charsets.UTF_8)
            )

            val credentials = Credentials(
                userId = data.getString("userId"),
                email = data.getString("email"),
                password = data.getString("password")
            )

            check(credentials.userId == ownerId()) {
                "Las credenciales no pertenecen a la cuenta registrada"
            }

            return credentials

        } finally {
            decrypted.fill(0)
        }
    }

    // ==========================
    // ELIMINAR CREDENCIALES
    // ==========================

    fun clearCredentials() {

        try {

            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }

        } finally {

            check(
                preferences.edit()
                    .clear()
                    .commit()
            )
        }
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/data/SessionPreferences.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.data

import android.content.Context
import android.util.Base64
import com.example.pawlyapp.common.preferences.AppPreferences
import com.example.pawlyapp.ui.auth.model.UserDto
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.google.gson.Gson
import com.google.gson.JsonParser

private const val KEY_ACCESS = "auth_access"
private const val KEY_REFRESH = "auth_refresh"
private const val KEY_USERNAME = "auth_username"
private const val KEY_EMAIL = "auth_email"
private const val KEY_PASSWORD = "auth_password"
private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
private const val KEY_BIOMETRIC_ASKED = "biometric_asked"
private const val KEY_PAWLY_SESSION = "session"

class SessionPreferences(context: Context) {

    private val appPreferences = AppPreferences(context)
    private val pawlyPreferences by lazy { AppPreferences(context, "pawly_graphql_credentials") }
    private val gson = Gson()

    internal val biometricCredentials = BiometricCredentials(context)

    fun saveSession(
        access: String,
        refresh: String,
        user: UserDto,
        password: String? = null
    ) {
        runCatching { pawlyPreferences.remove(KEY_PAWLY_SESSION) }
        appPreferences.putString(KEY_ACCESS, access)
        appPreferences.putString(KEY_REFRESH, refresh)
        appPreferences.putString(KEY_USERNAME, user.username)
        appPreferences.putString(KEY_EMAIL, user.email)
        if (!password.isNullOrBlank()) {
            appPreferences.putString(KEY_PASSWORD, password)
        }
    }

    fun accessToken(): String? =
        appPreferences.getString(KEY_ACCESS)

    fun refreshToken(): String? =
        appPreferences.getString(KEY_REFRESH)

    fun username(): String? =
        appPreferences.getString(KEY_USERNAME)

    internal fun legacyEmail(): String? =
        appPreferences.getString(KEY_EMAIL)

    fun savedPassword(): String? =
        appPreferences.getString(KEY_PASSWORD)

    internal fun savePawlySession(session: PawlySession) {
        check(!isExpired(session.token))
        pawlyPreferences.putString(KEY_PAWLY_SESSION, gson.toJson(session))
        appPreferences.remove(KEY_ACCESS, KEY_REFRESH)
    }

    private fun storedPawlySession(): PawlySession? = runCatching {
        pawlyPreferences.getString(KEY_PAWLY_SESSION)?.let { gson.fromJson(it, PawlySession::class.java) }
    }.getOrNull()

    internal fun pawlySession(): PawlySession? = storedPawlySession()?.takeUnless { isExpired(it.token) }

    fun healthAccountKey(): String = storedPawlySession()?.let { "pawly:${it.usuario.id}" }
        ?: if (!refreshToken().isNullOrBlank()) username().orEmpty() else ""

    fun isLoggedIn(): Boolean = storedPawlySession()?.let { !isExpired(it.token) }
        ?: !refreshToken().isNullOrBlank()

    fun isBiometricEnabled(): Boolean =
        appPreferences.getString(KEY_BIOMETRIC_ENABLED) == "true"

    fun hasAskedBiometric(): Boolean =
        appPreferences.getString(KEY_BIOMETRIC_ASKED) == "true"
    fun setBiometricEnabled(enabled: Boolean) {
        appPreferences.putString(KEY_BIOMETRIC_ENABLED, if (enabled) "true" else "false")
        appPreferences.putString(KEY_BIOMETRIC_ASKED, "true")
    }

    fun clearSession() {
        runCatching { pawlyPreferences.remove(KEY_PAWLY_SESSION) }
        appPreferences.remove(
            KEY_ACCESS,
            KEY_REFRESH,
            KEY_EMAIL
        )
    }

    // Expiry is a local sign-in hint. The API validates the JWT signature and Redis session.
    private fun isExpired(jwt: String): Boolean = runCatching {
        val payload = Base64.decode(jwt.split('.')[1], Base64.URL_SAFE or Base64.NO_WRAP)
        val expiry = JsonParser.parseString(payload.decodeToString()).asJsonObject.get("exp").asLong
        expiry <= System.currentTimeMillis() / 1000
    }.getOrDefault(true)
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/model/AuthModel.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.model

data class LoginRequest(
    val username: String,
    val password: String
)

data class LogoutRequest(
    val refresh: String
)

data class LoginResponse(
    val access: String,
    val refresh: String,
    val user: UserDto
)

data class UserDto(
    val id: Int,
    val username: String,
    val email: String
)

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val showBiometricPromptDialog: Boolean = false
)
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/network/AuthService.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.network

import com.example.pawlyapp.ui.auth.model.LoginRequest
import com.example.pawlyapp.ui.auth.model.LoginResponse
import com.example.pawlyapp.ui.auth.model.LogoutRequest
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface AuthService {

    @POST("api/auth/login/")
    suspend fun login(
        @Body body: LoginRequest
    ): LoginResponse

    @POST("api/auth/logout/")
    suspend fun logout(
        @Header("Authorization") bearer: String,
        @Body body: LogoutRequest
    ): Response<Unit>
}

object AuthRetrofitClient {

    private const val BASE_URL =
        "https://androidbasics-auth-api.onrender.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val authService: AuthService =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthService::class.java)
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/network/PawlyGraphQl.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.network

import android.os.Build
import com.example.pawlyapp.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.io.IOException
import java.util.concurrent.TimeUnit

internal data class PawlyAccount(val id: String, val nombre: String, val correo: String)
internal data class PawlySession(val token: String, val usuario: PawlyAccount)
internal class PawlyGraphQlError(val code: String?) : IOException()

internal object PawlyGraphQl {
    private val localHosts = setOf("10.0.2.2", "localhost", "127.0.0.1")
    private val endpoint = BuildConfig.PAWLY_GRAPHQL_URL.ifBlank {
        if (BuildConfig.DEBUG) localDebugUrl() else ""
    }.toHttpUrlOrNull()?.takeIf { url ->
        val allowLocalHttp = BuildConfig.DEBUG && url.host in localHosts
        (url.isHttps || allowLocalHttp) && url.username.isEmpty() && url.password.isEmpty() &&
            url.query == null && url.fragment == null
    }
    val isConfigured: Boolean get() = endpoint != null
    private val gson = Gson()

    private fun localDebugUrl(): String = when (Build.HARDWARE) {
        // Android Studio uses ranchu for current AVDs and goldfish for older AVDs.
        "ranchu", "goldfish" -> "http://10.0.2.2:4000/"
        else -> "http://127.0.0.1:4000/"
    }

    private interface GraphQlService {
        @POST
        suspend fun execute(
            @Url url: HttpUrl,
            @Header("Authorization") authorization: String?,
            @Body request: GraphQlRequest
        ): Response<JsonObject>
    }

    private data class GraphQlRequest(val query: String, val variables: Map<String, Any?>)

    private val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val service by lazy {
        val url = checkNotNull(endpoint)
        Retrofit.Builder()
            .baseUrl(url.newBuilder().encodedPath("/").build())
            .client(client.newBuilder().callTimeout(30, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(GraphQlService::class.java)
    }

    fun healthCopy(petId: String, token: String, method: String, body: RequestBody? = null, revision: String? = null): okhttp3.Response {
        val url = endpoint ?: throw PawlyGraphQlError("CONFIGURATION")
        val request = Request.Builder()
            .url(url.newBuilder().encodedPath("/salud/movil/").addPathSegment(petId).build())
            .header("Authorization", "Bearer $token")
            .header("Cache-Control", "no-store")
            .method(method, body)
        if (body != null) {
            if (revision == null) request.header("If-None-Match", "*")
            else request.header("If-Match", revision)
        }
        return client.newCall(request.build()).execute()
    }

    fun localPublicPreview(id: String): String? {
        val actual = endpoint ?: return null
        if (!BuildConfig.DEBUG || actual.host !in localHosts) return null
        return actual.newBuilder().encodedPath("/p/").addPathSegment(id).build().toString()
    }

    suspend fun login(email: String, password: String): PawlySession {
        val result = request(
            document = """
                mutation LoginAndroid(${'$'}correo: String!, ${'$'}password: String!) {
                    login(correo: ${'$'}correo, password: ${'$'}password) { token usuario { id nombre correo } }
                }
            """.trimIndent(),
            variables = mapOf("correo" to email, "password" to password),
            field = "login",
            type = PawlySession::class.java
        )
        require(result.token.isNotBlank() && result.usuario.id.isNotBlank())
        return result
    }

    suspend fun logout(token: String) {
        request("mutation LogoutAndroid { logout }", "logout", Boolean::class.javaObjectType, token)
    }

    suspend fun <T> request(
        document: String,
        field: String,
        type: Class<T>,
        token: String? = null,
        variables: Map<String, Any?> = emptyMap()
    ): T {
        val url = endpoint ?: throw PawlyGraphQlError("CONFIGURATION")
        val response = service.execute(url, token?.let { "Bearer $it" }, GraphQlRequest(document, variables))
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw PawlyGraphQlError(when (response.code()) {
                401 -> "UNAUTHENTICATED"
                403 -> "FORBIDDEN"
                else -> null
            })
        }
        val body = response.body() ?: throw PawlyGraphQlError(null)
        val error = body.getAsJsonArray("errors")?.firstOrNull()?.asJsonObject
        if (error != null) throw PawlyGraphQlError(error.getAsJsonObject("extensions")?.get("code")?.asString)
        val data = body.getAsJsonObject("data")?.get(field) ?: throw PawlyGraphQlError(null)
        return gson.fromJson(data, type) ?: throw PawlyGraphQlError(null)
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/network/PawlyPets.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.network

data class PawlyPet(val id: String, val nombre: String)

internal suspend fun ownedPawlyPets(session: PawlySession): List<PawlyPet> =
    PawlyGraphQl.request(
        "query MascotasAndroid(\$user: ID!) { listarPerrosPorUsuario(usuarioId: \$user) { id nombre } }",
        "listarPerrosPorUsuario",
        Array<PawlyPet>::class.java,
        session.token,
        mapOf("user" to session.usuario.id)
    ).toList()
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/view/LoginScreenView.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.view

import android.content.ContextWrapper
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.auth.viewmodel.LoginViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.components.PawLoaderOverlay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Face
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.ColorFilter
import javax.crypto.Cipher
@Composable
fun LoginScreenView(
    onLoginSuccess: () -> Unit,
    viewModel: LoginViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val isBiometricAvailable = remember(context) {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        result == BiometricManager.BIOMETRIC_SUCCESS
    }

    val isBiometricEnabledInApp = remember(uiState) {
        SessionPreferences(context).isBiometricEnabled()
    }

    val showBiometricButton =
        isBiometricAvailable &&
                isBiometricEnabledInApp &&
                viewModel.hasBiometricCredentials()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) {
            onLoginSuccess()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val primaryBrown = MaterialTheme.colorScheme.primary
    val darkBrown = MaterialTheme.colorScheme.onSurface
    val fieldOutline = MaterialTheme.colorScheme.outlineVariant
    val textSoft = MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                    })
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardColor
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 8.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 24.dp,
                            vertical = 32.dp
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    // ==========================
                    // LOGO
                    // ==========================

                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "PawlyApp Logo",
                        modifier = Modifier.size(150.dp),
                        colorFilter = ColorFilter.tint(
                            MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Bienvenido",
                        style = MaterialTheme.typography.headlineMedium,
                        color = darkBrown,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Ingresa para poder cuidar a tu mascota",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSoft,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // ==========================
                    // CORREO ELECTRÓNICO
                    // ==========================

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it.replace(" ", "").lowercase()
                        },
                        label = {
                            Text("Correo electrónico")
                        },
                        placeholder = {
                            Text("Ingresa tu correo electrónico")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBrown,
                            unfocusedBorderColor = fieldOutline,
                            focusedLabelColor = primaryBrown,
                            unfocusedLabelColor = textSoft,
                            cursorColor = primaryBrown,
                            focusedContainerColor = cardColor,
                            unfocusedContainerColor = cardColor
                        ),
                        enabled = !uiState.isLoading
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // ==========================
                    // CONTRASEÑA
                    // ==========================

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            viewModel.clearError()
                        },
                        label = {
                            Text("Contraseña")
                        },
                        placeholder = {
                            Text("Ingresa tu contraseña")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    passwordVisible = !passwordVisible
                                }
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (passwordVisible) {
                                        "Ocultar contraseña"
                                    } else {
                                        "Mostrar contraseña"
                                    }
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBrown,
                            unfocusedBorderColor = fieldOutline,
                            focusedLabelColor = primaryBrown,
                            unfocusedLabelColor = textSoft,
                            cursorColor = primaryBrown,
                            focusedContainerColor = cardColor,
                            unfocusedContainerColor = cardColor
                        ),
                        enabled = !uiState.isLoading
                    )

                    // ==========================
                    // RECUPERAR CONTRASEÑA
                    // ==========================

                    TextButton(
                        onClick = {
                            // TODO: Recuperar contraseña
                        },
                        modifier = Modifier.align(Alignment.End),
                        enabled = !uiState.isLoading
                    ) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = primaryBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // ==========================
                    // MENSAJES DE ERROR
                    // ==========================

                    if (uiState.error != null) {

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = uiState.error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // ==========================
                    // INICIAR SESIÓN CON GRAPHQL
                    // ==========================

                    Button(
                        onClick = {
                            viewModel.loginToPawly(username, password)
                        },
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBrown,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Iniciar sesión",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // ==========================
                    // ACCESO BIOMÉTRICO
                    // Pendiente de adaptar a GraphQL
                    // ==========================

                    if (showBiometricButton) {

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = {
                                val activity = context.findFragmentActivity()

                                if (activity != null) {
                                    try {
                                        authenticateWithBiometrics(
                                            activity = activity,
                                            cipher = viewModel.prepareBiometricLogin(),
                                            onSuccess = { cipher ->
                                                viewModel.loginWithBiometric(cipher)
                                            },
                                            onError = { errorMessage ->
                                                viewModel.setCustomError(errorMessage)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        viewModel.setCustomError(
                                            "No se pudo iniciar el acceso biométrico."
                                        )
                                    }
                                } else {
                                    viewModel.setCustomError(
                                        "No se pudo obtener la actividad para la biometría."
                                    )
                                }
                            },
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, primaryBrown),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = primaryBrown,
                                containerColor = Color.Transparent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Huella dactilar",
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = "Reconocimiento facial",
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "Acceso biométrico",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ==========================
                    // REGISTRO
                    // ==========================

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "¿No tienes una cuenta?",
                            color = textSoft,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = "Regístrate",
                            color = primaryBrown,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                // TODO: Navegar al registro
                            }
                        )
                    }
                }
            }
        }

        // ==========================
        // PANTALLA DE CARGA
        // ==========================

        if (uiState.isLoading) {
            PawLoaderOverlay()
        }

        // ==========================
        // DIÁLOGO DE BIOMETRÍA
        // ==========================

        if (uiState.showBiometricPromptDialog) {

            AlertDialog(
                onDismissRequest = {
                    viewModel.disableBiometricAndProceed()
                },
                title = {
                    Text(
                        text = "¿Activar acceso biométrico?",
                        color = darkBrown,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "¿Deseas usar tu huella dactilar o reconocimiento facial para iniciar sesión en tus próximos accesos?",
                            color = textSoft
                        )

                        uiState.error?.let { error ->
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val activity = context.findFragmentActivity()

                            if (activity != null) {
                                try {
                                    authenticateWithBiometrics(
                                        activity = activity,
                                        cipher = viewModel.prepareBiometricEnrollment(),
                                        onSuccess = { cipher ->
                                            viewModel.completeBiometricEnrollment(cipher)
                                        },
                                        onError = { errorMessage ->
                                            viewModel.setCustomError(errorMessage)
                                        }
                                    )
                                } catch (_: Exception) {
                                    viewModel.setCustomError(
                                        "No se pudo configurar la biometría."
                                    )
                                }
                            } else {
                                viewModel.setCustomError(
                                    "No se pudo obtener la actividad."
                                )
                            }
                        }
                    ) {
                        Text(
                            text = "Sí, activar",
                            color = primaryBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            viewModel.disableBiometricAndProceed()
                        }
                    ) {
                        Text(
                            text = "No, gracias",
                            color = textSoft
                        )
                    }
                }
            )
        }
    }
}

// ==========================
// AUTENTICACIÓN BIOMÉTRICA
// Pendiente de integrar con GraphQL
// ==========================

private fun authenticateWithBiometrics(
    activity: FragmentActivity,
    cipher: Cipher,
    onSuccess: (Cipher) -> Unit,
    onError: (String) -> Unit
) {
    val biometricManager = BiometricManager.from(activity)

    if (biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) != BiometricManager.BIOMETRIC_SUCCESS
    ) {
        onError("No hay biométricos compatibles configurados.")
        return
    }

    val executor = ContextCompat.getMainExecutor(activity)

    val biometricPrompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult
            ) {
                super.onAuthenticationSucceeded(result)

                val authenticatedCipher = result.cryptoObject?.cipher

                if (authenticatedCipher != null) {
                    onSuccess(authenticatedCipher)
                } else {
                    onError("No se pudo validar la credencial biométrica.")
                }
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence
            ) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }
        }
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Iniciar sesión con Biometría")
        .setSubtitle("Usa tu huella o reconocimiento facial")
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        .setNegativeButtonText("Cancelar")
        .build()

    biometricPrompt.authenticate(
        promptInfo,
        BiometricPrompt.CryptoObject(cipher)
    )
}
private fun android.content.Context.findFragmentActivity(): FragmentActivity? {

    var current: android.content.Context? = this

    while (current != null) {

        if (current is FragmentActivity) return current

        current = if (current is ContextWrapper) {
            current.baseContext
        } else {
            null
        }
    }

    return null
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/viewmodel/LoginViewModel.kt

~~~kotlin

package com.example.pawlyapp.ui.auth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.model.LoginRequest
import com.example.pawlyapp.ui.auth.model.LoginResponse
import com.example.pawlyapp.ui.auth.model.LoginUiState
import com.example.pawlyapp.ui.auth.network.AuthRetrofitClient
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import androidx.biometric.BiometricManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.net.SocketTimeoutException
import javax.crypto.Cipher

class LoginViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)

    private var pendingUserId: String? = null
    private var pendingEmail: String? = null
    private var pendingPassword: String? = null

    private val authService = AuthRetrofitClient.authService
    private val _uiState = MutableStateFlow(LoginUiState())

    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    val pawlyLoginAvailable = PawlyGraphQl.isConfigured

    fun loginToPawly(email: String, password: String) {
        if (_uiState.value.isLoading) return

        if (email.isBlank() || password.isBlank()) {
            setCustomError(
                "Ingresa el correo y la contraseña de tu cuenta Pawly."
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                val verifiedSession = PawlyGraphQl.login(
                    email.trim(),
                    password
                )

                try {
                    session.savePawlySession(verifiedSession)
                } catch (_: Exception) {
                    runCatching {
                        PawlyGraphQl.logout(verifiedSession.token)
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No se pudo guardar la sesión de forma segura."
                        )
                    }

                    return@launch
                }

                val canUseBiometrics =
                    BiometricManager.from(getApplication())
                        .canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG
                        ) == BiometricManager.BIOMETRIC_SUCCESS

                val biometricCredentials = session.biometricCredentials
                val registeredOwner = biometricCredentials.ownerId()
                val currentUserId = verifiedSession.usuario.id

                if (registeredOwner != null && registeredOwner != currentUserId) {
                    session.setBiometricEnabled(false)
                    biometricCredentials.clearCredentials()
                }

                if (
                    canUseBiometrics &&
                    !biometricCredentials.belongsTo(currentUserId) &&
                    (
                            !session.hasAskedBiometric() ||
                                    session.isBiometricEnabled()
                            )
                ) {
                    pendingUserId = verifiedSession.usuario.id
                    pendingEmail = email.trim()
                    pendingPassword = password

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showBiometricPromptDialog = true
                        )
                    }
                } else {
                    clearPendingBiometricCredentials()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: PawlyGraphQlError) {
                val message = if (error.code == "CONFIGURATION") {
                    "La conexión con BDpawlyapp no está configurada."
                } else {
                    "BDpawlyapp rechazó el inicio de sesión. Revisa tu cuenta Pawly."
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = message
                    )
                }

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "No se pudo conectar con BDpawlyapp."
                    )
                }
            }
        }
    }

    fun login(
        username: String,
        password: String
    ) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(
                    error = "Ingresa usuario y contraseña"
                )
            }

            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                val response = loginWithRetry(
                    LoginRequest(
                        username = username.trim(),
                        password = password
                    )
                )

                session.saveSession(
                    response.access,
                    response.refresh,
                    response.user,
                    password = password
                )

                val canUseBiometrics =
                    BiometricManager.from(getApplication())
                        .canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                    BiometricManager.Authenticators.BIOMETRIC_WEAK
                        ) == BiometricManager.BIOMETRIC_SUCCESS

                if (
                    canUseBiometrics &&
                    !session.isBiometricEnabled() &&
                    !session.hasAskedBiometric()
                ) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showBiometricPromptDialog = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }
                }

            } catch (e: HttpException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = messageForHttp(e.code())
                    )
                }

            } catch (e: SocketTimeoutException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "El servidor está iniciando. Vuelve a intentar."
                    )
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Sin conexión. Revisa tu internet e intenta de nuevo."
                    )
                }
            }
        }
    }

    // ==========================
    // CONFIGURACIÓN BIOMÉTRICA
    // ==========================

    fun prepareBiometricEnrollment(): Cipher {
        check(!pendingUserId.isNullOrBlank())
        check(!pendingEmail.isNullOrBlank())
        check(!pendingPassword.isNullOrBlank())

        return session.biometricCredentials.encryptionCipher()
    }

    fun completeBiometricEnrollment(cipher: Cipher) {
        try {
            val userId = requireNotNull(pendingUserId)
            val email = requireNotNull(pendingEmail)
            val password = requireNotNull(pendingPassword)

            check(session.pawlySession()?.usuario?.id == userId)

            session.biometricCredentials.saveCredentials(
                cipher,
                userId,
                email,
                password
            )

            session.setBiometricEnabled(true)

            clearPendingBiometricCredentials()

            _uiState.update {
                it.copy(
                    showBiometricPromptDialog = false,
                    isLoggedIn = true,
                    error = null
                )
            }

        } catch (_: Exception) {
            setCustomError(
                "No se pudo configurar el acceso biométrico. Intenta nuevamente."
            )
        }
    }

    private fun clearPendingBiometricCredentials() {
        pendingUserId = null
        pendingEmail = null
        pendingPassword = null
    }

    fun enableBiometricAndProceed() {
        session.setBiometricEnabled(true)

        _uiState.update {
            it.copy(
                showBiometricPromptDialog = false,
                isLoggedIn = true
            )
        }
    }

    fun disableBiometricAndProceed() {
        clearPendingBiometricCredentials()
        session.setBiometricEnabled(false)

        runCatching {
            session.biometricCredentials.clearCredentials()
        }

        _uiState.update {
            it.copy(
                showBiometricPromptDialog = false,
                isLoggedIn = true,
                error = null
            )
        }
    }

    // ==========================
    // INICIO DE SESIÓN BIOMÉTRICO
    // ==========================

    fun hasBiometricCredentials(): Boolean {
        return session.isBiometricEnabled() &&
                session.biometricCredentials.hasCredentials()
    }

    fun prepareBiometricLogin(): Cipher {
        check(hasBiometricCredentials())

        return session.biometricCredentials.decryptionCipher()
    }

    fun loginWithBiometric(cipher: Cipher) {
        if (_uiState.value.isLoading) return

        try {
            check(hasBiometricCredentials())

            val credentials =
                session.biometricCredentials.readCredentials(cipher)

            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isLoading = true,
                        error = null
                    )
                }

                try {
                    val verifiedSession = PawlyGraphQl.login(
                        credentials.email,
                        credentials.password
                    )

                    if (
                        verifiedSession.usuario.id != credentials.userId
                    ) {
                        PawlyGraphQl.logout(verifiedSession.token)
                        error("La cuenta no coincide")
                    }

                    session.savePawlySession(verifiedSession)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }

                } catch (error: CancellationException) {
                    throw error

                } catch (_: Exception) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No se pudo iniciar sesión. Ingresa con tu contraseña."
                        )
                    }
                }
            }

        } catch (_: Exception) {
            setCustomError(
                "No se pudo recuperar la credencial biométrica."
            )
        }
    }

    // ==========================
    // MANEJO DE ERRORES
    // ==========================

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }

    fun setCustomError(message: String) {
        _uiState.update {
            it.copy(error = message)
        }
    }

    private suspend fun loginWithRetry(
        request: LoginRequest
    ): LoginResponse {
        return try {
            authService.login(request)
        } catch (e: SocketTimeoutException) {
            authService.login(request)
        }
    }

    private fun messageForHttp(
        code: Int
    ): String {
        return when (code) {
            401 -> "Usuario o contraseña incorrectos"
            400 -> "Revisa los datos ingresados"
            else -> "No se pudo iniciar sesión (error $code)"
        }
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/auth/viewmodel/LogoutViewModel.kt

~~~kotlin
package com.example.pawlyapp.ui.auth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.model.LogoutRequest
import com.example.pawlyapp.ui.auth.network.AuthRetrofitClient
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val logoutScope =
    CoroutineScope(SupervisorJob() + Dispatchers.IO)

class LogoutViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)
    private val authService = AuthRetrofitClient.authService

    fun logout(
        onLoggedOut: () -> Unit
    ) {

        val pawly = session.pawlySession()
        val access = session.accessToken()
        val refresh = session.refreshToken()

        session.clearSession()
        AlertasExtraviosJob.cancelar(getApplication())
        logoutScope.launch {
            runCatching { WalkReminderRepository(getApplication()).dismissNotifications() }
        }

        onLoggedOut()

        if (pawly != null) {
            logoutScope.launch { runCatching { PawlyGraphQl.logout(pawly.token) } }
            return
        }

        if (
            !access.isNullOrBlank() &&
            !refresh.isNullOrBlank()
        ) {
            logoutScope.launch {
                try {
                    authService.logout(
                        "Bearer $access",
                        LogoutRequest(refresh)
                    )
                } catch (_: Exception) {
                    // La sesión local ya se cerró
                }
            }
        }
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/personalinformation/homePersonalinformation/model/HomePersonalinformationModel.kt

~~~kotlin
package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model

internal data class HomePersonalinformationModel(
    val name: String? = null,
    val email: String? = null,
    val isPawlyAccount: Boolean = false
)
~~~

### app/src/main/java/com/example/pawlyapp/ui/personalinformation/homePersonalinformation/view/HomePersonalinformationView.kt

~~~kotlin

package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import com.example.pawlyapp.ui.components.ProfileOption
import com.example.pawlyapp.ui.components.ProfileSwitch
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.LocalActivity
import com.example.pawlyapp.ui.theme.ThemeMode
import com.example.pawlyapp.common.notifications.NotificationHelper
import androidx.compose.material.icons.filled.Face

@Composable
fun HomePersonalinformationView(
    onLogout: () -> Unit,
    onDogId: (() -> Unit)? = null,
    onMascotas: (() -> Unit)? = null,
    onAlertas: (() -> Unit)? = null,
    homeViewModel: HomePersonalinformationViewModel = viewModel(
        viewModelStoreOwner = LocalActivity.current as FragmentActivity
    )
) {
    val context = LocalContext.current
    val profile = homeViewModel.readProfile()

    val isBiometricEnabled by
    homeViewModel.isBiometricEnabled.collectAsState()

    LaunchedEffect(Unit) {
        homeViewModel.refreshBiometricState()
    }

    val isBiometricAvailable = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val primaryBrown = MaterialTheme.colorScheme.primary
    val darkBrown = MaterialTheme.colorScheme.onSurface

    val notificationManager = remember(context) {
        NotificationManagerCompat.from(context)
    }

    var systemNotificationsEnabled by remember {
        mutableStateOf(notificationManager.areNotificationsEnabled())
    }

    val notificationsEnabled by
    homeViewModel.isNotificationsEnabled.collectAsState()

    val notificationSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        systemNotificationsEnabled =
            notificationManager.areNotificationsEnabled()
    }

    val setGeneralNotifications: (Boolean) -> Unit = { enabled ->

        systemNotificationsEnabled =
            notificationManager.areNotificationsEnabled()

        val active = enabled && systemNotificationsEnabled

        homeViewModel.toggleNotifications(active)

        if (active) {
            NotificationHelper.showNotification(
                context,
                "¡Notificaciones activadas!",
                "Ahora recibirás avisos generales de PawlyApp."
            )
        }
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
            setGeneralNotifications
        )

    val themeMode by homeViewModel.themeMode.collectAsState()

    var showThemeDialog by remember {
        mutableStateOf(false)
    }

    // ==========================
    // DIÁLOGO DE APARIENCIA
    // ==========================

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = {
                showThemeDialog = false
            },
            title = {
                Text("Apariencia")
            },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = {
                                    homeViewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )

                            Text(
                                text = when (mode) {
                                    ThemeMode.LIGHT -> "Modo claro"
                                    ThemeMode.DARK -> "Modo oscuro"
                                    ThemeMode.SYSTEM -> "Predeterminado del sistema"
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showThemeDialog = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {

        // ==========================
        // TÍTULO
        // ==========================

        Text(
            text = "Mi Perfil",
            style = MaterialTheme.typography.headlineMedium,
            color = darkBrown,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ==========================
        // PERFIL DEL USUARIO
        // ==========================

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = primaryBrown.copy(alpha = 0.12f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Foto de perfil",
                    tint = primaryBrown,
                    modifier = Modifier.size(40.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = profile.name?.takeIf {
                        it.isNotBlank()
                    } ?: if (profile.isPawlyAccount) {
                        "Cuenta Pawly"
                    } else {
                        "Acceso anterior"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = darkBrown
                )

                profile.email?.takeIf {
                    it.isNotBlank()
                }?.let { email ->

                    Text(
                        text = email,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        // TODO: Editar perfil
                    },
                    border = BorderStroke(
                        1.dp,
                        primaryBrown
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = primaryBrown
                    )
                ) {
                    Text("Editar mi perfil")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================
        // MI CUENTA
        // ==========================

        Text(
            text = "Mi cuenta",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                ProfileOption(
                    icon = Icons.Default.Pets,
                    title = "Mis mascotas",
                    subtitle = if (onMascotas != null) {
                        "Consulta y registra tus mascotas."
                    } else {
                        "Disponible con Cuenta Pawly"
                    },
                    onClick = {
                        onMascotas?.invoke()
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                onDogId?.let { openDogId ->

                    ProfileOption(
                        icon = Icons.Default.QrCode,
                        title = "Placa QR",
                        subtitle = "Administra la identificación de tus mascotas.",
                        onClick = openDogId
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                ProfileOption(
                    icon = Icons.Default.Lock,
                    title = "Cambiar contraseña",
                    subtitle = "Actualiza tu contraseña.",
                    onClick = {
                        // TODO: Cambiar contraseña
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================
        // CONFIGURACIÓN
        // ==========================

        Text(
            text = "Configuración",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                // ==========================
                // ACCESO BIOMÉTRICO
                // ==========================

                if (
                    profile.isPawlyAccount &&
                    (isBiometricAvailable || isBiometricEnabled)
                ) {

                    ProfileSwitch(
                        icon = Icons.Default.Fingerprint,
                        secondaryIcon = Icons.Default.Face,
                        title = "Acceso biométrico",
                        subtitle = when {

                            isBiometricEnabled &&
                                    !homeViewModel.isBiometricConfigured() ->
                                "Completa la activación en tu próximo inicio de sesión"

                            else ->
                                "Usa tus biométricos para iniciar sesión"
                        },
                        checked = isBiometricEnabled,
                        onCheckedChange = { newValue ->

                            if (!newValue || isBiometricAvailable) {
                                homeViewModel.toggleBiometric(newValue)
                            }
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                // ==========================
                // NOTIFICACIONES
                // ==========================

                ProfileSwitch(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones",
                    subtitle = "Recibe avisos generales de PawlyApp",
                    checked = notificationsEnabled &&
                            systemNotificationsEnabled,
                    onCheckedChange = { enabled ->

                        if (
                            enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {

                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                        } else {

                            setGeneralNotifications(enabled)
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                ProfileOption(
                    icon = Icons.Default.Notifications,
                    title = "Ajustes de notificaciones",
                    subtitle = "Gestiona los permisos y canales en Android",
                    onClick = {

                        notificationSettings.launch(
                            Intent(
                                Settings.ACTION_APP_NOTIFICATION_SETTINGS
                            ).putExtra(
                                Settings.EXTRA_APP_PACKAGE,
                                context.packageName
                            )
                        )
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                onAlertas?.let { abrir ->

                    ProfileOption(
                        icon = Icons.Default.Notifications,
                        title = "Alertas de extravío",
                        subtitle = "Consulta avisos y configura tu suscripción",
                        onClick = abrir
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                // ==========================
                // APARIENCIA
                // ==========================

                ProfileOption(
                    icon = Icons.Default.DarkMode,
                    title = "Apariencia",
                    subtitle = when (themeMode) {
                        ThemeMode.LIGHT -> "Modo claro"
                        ThemeMode.DARK -> "Modo oscuro"
                        ThemeMode.SYSTEM -> "Predeterminado del sistema"
                    },
                    onClick = {
                        showThemeDialog = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================
        // INFORMACIÓN
        // ==========================

        Text(
            text = "Información",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                // TÉRMINOS Y CONDICIONES

                ProfileOption(
                    icon = Icons.Default.Description,
                    title = "Términos y condiciones",
                    subtitle = "Consulta las condiciones de uso",
                    onClick = {
                        // TODO: Términos y condiciones
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // AVISO DE PRIVACIDAD

                ProfileOption(
                    icon = Icons.Default.Security,
                    title = "Aviso de privacidad",
                    subtitle = "Conoce cómo protegemos tus datos",
                    onClick = {
                        // TODO: Aviso de privacidad
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // AYUDA Y SOPORTE

                ProfileOption(
                    icon = Icons.Default.Help,
                    title = "Ayuda y soporte",
                    subtitle = "¿Necesitas ayuda?",
                    onClick = {
                        // TODO: Ayuda y soporte
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // ACERCA DE PAWLYAPP

                ProfileOption(
                    icon = Icons.Default.Info,
                    title = "Acerca de PawlyApp",
                    subtitle = "Conoce nuestra aplicación",
                    onClick = {
                        // TODO: Acerca de PawlyApp
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // ==========================
        // CERRAR SESIÓN
        // ==========================

        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            Text(
                text = "Cerrar Sesión",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/personalinformation/homePersonalinformation/viewmodel/HomePersonalinformationViewModel.kt

~~~kotlin

package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.HomePersonalinformationModel
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.pawlyapp.common.preferences.AppPreferences
import com.example.pawlyapp.ui.theme.ThemeMode

class HomePersonalinformationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)
    private val preferences = AppPreferences(application)

    // ==========================
    // INFORMACIÓN PERSONAL
    // ==========================

    internal fun readProfile(): HomePersonalinformationModel {

        val account = session.pawlySession()?.usuario

        if (account != null) {
            return HomePersonalinformationModel(
                account.nombre,
                account.correo,
                isPawlyAccount = true
            )
        }

        if (!session.refreshToken().isNullOrBlank()) {
            return HomePersonalinformationModel(
                session.username(),
                session.legacyEmail()
            )
        }

        return HomePersonalinformationModel()
    }

    // ==========================
    // ACCESO BIOMÉTRICO
    // ==========================

    private val _isBiometricEnabled = MutableStateFlow(
        session.isBiometricEnabled()
    )

    val isBiometricEnabled: StateFlow<Boolean> =
        _isBiometricEnabled.asStateFlow()

    fun refreshBiometricState() {

        _isBiometricEnabled.value =
            session.isBiometricEnabled()
    }
    fun isBiometricConfigured(): Boolean {
        val userId = session.pawlySession()?.usuario?.id
            ?: return false

        return session.isBiometricEnabled() &&
                session.biometricCredentials.belongsTo(userId)
    }
    fun toggleBiometric(enabled: Boolean) {

        if (!enabled) {

            session.setBiometricEnabled(false)

            runCatching {
                session.biometricCredentials.clearCredentials()
            }

        } else {

            session.setBiometricEnabled(true)
        }

        refreshBiometricState()
    }

    // ==========================
    // MODO OSCURO
    // ==========================

    private val _isDarkModeEnabled = MutableStateFlow(
        preferences.getBoolean("dark_mode", false)
    )

    val isDarkModeEnabled: StateFlow<Boolean> =
        _isDarkModeEnabled.asStateFlow()

    fun toggleDarkMode(enabled: Boolean) {

        preferences.putBoolean("dark_mode", enabled)

        _isDarkModeEnabled.value = enabled
    }

    // ==========================
    // TEMA DE LA APLICACIÓN
    // ==========================

    private val _themeMode = MutableStateFlow(
        preferences.getString("theme_mode")?.let {

            runCatching {
                ThemeMode.valueOf(it)
            }.getOrNull()

        } ?: ThemeMode.SYSTEM
    )

    val themeMode: StateFlow<ThemeMode> =
        _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {

        preferences.putString("theme_mode", mode.name)

        _themeMode.value = mode
    }

    // ==========================
    // NOTIFICACIONES
    // ==========================

    private val _isNotificationsEnabled = MutableStateFlow(
        preferences.getBoolean("notifications_enabled", false)
    )

    val isNotificationsEnabled: StateFlow<Boolean> =
        _isNotificationsEnabled.asStateFlow()

    fun toggleNotifications(enabled: Boolean) {

        preferences.putBoolean(
            "notifications_enabled",
            enabled
        )

        _isNotificationsEnabled.value = enabled
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/ui/navigation/AppNavigation.kt

~~~kotlin

package com.example.pawlyapp.ui.navigation

import androidx.compose.foundation.layout.padding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.dogids.homeDogids.view.HomeDogidsView
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosView
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtravios
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import com.example.pawlyapp.ui.mascotas.MascotasView
import com.example.pawlyapp.ui.auth.view.LoginScreenView
import com.example.pawlyapp.ui.auth.viewmodel.LogoutViewModel

import com.example.pawlyapp.ui.health.homeHealth.view.HomeHealthView
import com.example.pawlyapp.ui.home.view.PetsHomeView


import com.example.pawlyapp.ui.breeds.homeBreeds.view.HomeBreedsView
import com.example.pawlyapp.ui.breeds.view.BreedsView
import com.example.pawlyapp.ui.onboarding.data.OnboardingPreferences
import com.example.pawlyapp.ui.onboarding.view.OnboardingView

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.HomePersonalinformationView

import com.example.pawlyapp.ui.tracker.homeTracker.view.HomeTrackerView
import com.example.pawlyapp.ui.tracker.reminders.WalkRemindersView

// ========================================
// RUTA DE API
// ========================================

private const val FIRST_API_REQUEST_ROUTE =
    "first_api_request"

// ========================================
// RUTAS PRINCIPALES
// ========================================
private const val BREEDS_ROUTE = "breeds"

sealed class AppRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {

    object MainMenu : AppRoute(
        route = "main_menu",
        label = "Explorar",
        icon = Icons.Filled.Pets
    )

    object Home : AppRoute(
        route = "home",
        label = "Inicio",
        icon = Icons.Filled.Home
    )

    object Health : AppRoute(
        route = "health",
        label = "Salud",
        icon = Icons.Filled.Favorite
    )

    object Tracker : AppRoute(
        route = "tracker",
        label = "Tracker",
        icon = Icons.Filled.LocationOn
    )

    object PersonalInfo : AppRoute(
        route = "personal_info",
        label = "Perfil",
        icon = Icons.Filled.Person
    )
}

// ========================================
// PESTAÑAS INFERIORES
// ========================================

private val TABS = listOf(
    AppRoute.Home,
    AppRoute.MainMenu,
    AppRoute.Health,
    AppRoute.Tracker,
    AppRoute.PersonalInfo
)

// ========================================
// NAVEGACION PRINCIPAL
// ========================================

@Composable
fun AppNavigation(abrirAlertas: Boolean = false, alAbrirAlertas: () -> Unit = {}) {

    val rootNavController = rememberNavController()

    val context = LocalContext.current

    // Decidir si mostrar onboarding, login o inicio
    val startDestination = remember {

        if (
            !OnboardingPreferences(context)
                .hasCompletedOnboarding()
        ) {

            "onboarding"

        } else if (
            SessionPreferences(context).isLoggedIn()
        ) {

            "tabs"

        } else {

            "login"
        }
    }

    NavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {

        // ====================================
        // ONBOARDING
        // ====================================

        composable("onboarding") {

            OnboardingView(
                onFinishOnboarding = {

                    OnboardingPreferences(context)
                        .setOnboardingCompleted()

                    rootNavController.navigate("login") {

                        popUpTo("onboarding") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // ====================================
        // LOGIN
        // ====================================

        composable("login") {

            LoginScreenView(
                onLoginSuccess = {

                    rootNavController.navigate("tabs") {

                        popUpTo("login") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // ====================================
        // PANTALLAS CON BARRA INFERIOR
        // ====================================

        composable("tabs") {

            val logoutViewModel: LogoutViewModel =
                viewModel()

            TabsScaffold(
                abrirAlertas = abrirAlertas,
                alAbrirAlertas = alAbrirAlertas,
                onLogout = {

                    logoutViewModel.logout {

                        rootNavController.navigate("login") {

                            popUpTo("tabs") {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }
    }
}

// ========================================
// BARRA INFERIOR Y NAVEGACION DE TABS
// ========================================

@Composable
private fun TabsScaffold(
    abrirAlertas: Boolean,
    alAbrirAlertas: () -> Unit,
    onLogout: () -> Unit
) {

    val navController = rememberNavController()

    val context = LocalContext.current
    val cuentaPawly = remember { SessionPreferences(context).pawlySession() != null }
    LaunchedEffect(cuentaPawly) {
        val preferences = SessionPreferences(context)
        val session = preferences.pawlySession() ?: return@LaunchedEffect
        val habilitadas = runCatching { AlertasExtravios.cargar(session).habilitadas }.getOrDefault(false)
        if (habilitadas && preferences.pawlySession()?.token == session.token) {
            AlertasExtraviosJob.programar(context)
        }
    }
    LaunchedEffect(abrirAlertas) {
        if (abrirAlertas) {
            if (cuentaPawly) navController.navigate("alertas-extravios") { launchSingleTop = true }
            alAbrirAlertas()
        }
    }

    val navBackStackEntry by
    navController.currentBackStackEntryAsState()

    val currentRoute =
        navBackStackEntry?.destination?.route

    Scaffold(

        // ====================================
        // BARRA DE NAVEGACION
        // ====================================

        bottomBar = {

            NavigationBar {

                TABS.forEach { tab ->

                    NavigationBarItem(
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),

                        selected =
                            currentRoute == tab.route,

                        onClick = {

                            navController.navigate(tab.route) {

                                popUpTo(
                                    navController.graph.startDestinationId
                                ) {
                                    saveState = true
                                }

                                launchSingleTop = true

                                restoreState = true
                            }
                        },

                        icon = {

                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },

                        label = {

                            Text(
                                text = tab.label,
                                fontSize = 10.sp
                            )
                        }
                    )
                }
            }
        }

    ) { innerPadding ->

        // ====================================
        // RUTAS DE LAS PANTALLAS
        // ====================================

        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {

            // ====================================
            // MENU EXPLORAR
            // ====================================

            composable(
                AppRoute.MainMenu.route
            ) {

                HomeBreedsView()
            }

            // ====================================
            // HOME - F11 EMPTY STATE
            // ====================================

            composable(
                AppRoute.Home.route
            ) {

                PetsHomeView(

                    // Al presionar "Iniciar paseo"
                    // ir directamente al Tracker F04.
                    onStartWalk = {

                        navController.navigate(
                            AppRoute.Tracker.route
                        ) {

                            popUpTo(
                                navController.graph.startDestinationId
                            ) {
                                saveState = true
                            }

                            launchSingleTop = true

                            restoreState = true
                        }
                    }
                )
            }

            // ====================================
            // PRIMERA API
            // ====================================

            composable(
                BREEDS_ROUTE
            ) {

                BreedsView(
                    onBack = {

                        navController.popBackStack()
                    }
                )
            }

            // ====================================
            // SALUD
            // ====================================

            composable(
                AppRoute.Health.route
            ) {

                HomeHealthView()
            }

            // ====================================
            // TRACKER - F04
            // ====================================

            composable(
                AppRoute.Tracker.route
            ) {

                HomeTrackerView(onOpenReminders = { navController.navigate("walk_reminders") })
            }

            composable("walk_reminders") {
                WalkRemindersView(onBack = { navController.popBackStack() })
            }

            // ====================================
            // PERFIL
            // ====================================

            composable(
                AppRoute.PersonalInfo.route
            ) {

                HomePersonalinformationView(
                    onLogout = onLogout,
                    onDogId = { navController.navigate("dog-id") { launchSingleTop = true } },
                    onMascotas = if (cuentaPawly) ({ navController.navigate("mis-mascotas") { launchSingleTop = true } }) else null,
                    onAlertas = if (cuentaPawly) ({ navController.navigate("alertas-extravios") { launchSingleTop = true } }) else null
                )
            }
            composable("mis-mascotas") {
                MascotasView(onBack = { navController.popBackStack() })
            }
            composable("alertas-extravios") {
                AlertasExtraviosView(onBack = { navController.popBackStack() })
            }
            composable("dog-id") {
                HomeDogidsView(onBack = { navController.popBackStack() })
            }
        }
    }
}
~~~

### app/src/main/java/com/example/pawlyapp/MainActivity.kt

~~~kotlin
package com.example.pawlyapp

import android.os.Bundle
import android.content.Intent
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.pawlyapp.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val homeViewModel: HomePersonalinformationViewModel by viewModels()

    private var abrirAlertas by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        abrirAlertas = intent.getBooleanExtra(AlertasExtraviosJob.OPEN_INBOX, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        abrirAlertas = savedInstanceState == null && intent.getBooleanExtra(AlertasExtraviosJob.OPEN_INBOX, false)
        if (savedInstanceState == null) lifecycleScope.launch(Dispatchers.IO) {
            runCatching { WalkReminderRepository(applicationContext).restore() }
        }

        setContent {

            val themeMode by homeViewModel.themeMode.collectAsState()

            val darkModeEnabled = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                ).isAppearanceLightStatusBars = !darkModeEnabled

                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                ).isAppearanceLightNavigationBars = !darkModeEnabled

                window.navigationBarColor = if (darkModeEnabled) {
                    Color.parseColor("#222929")
                } else {
                    Color.parseColor("#F8FAF9")
                }
            }


            PawlyAppTheme(darkTheme = darkModeEnabled) {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(abrirAlertas = abrirAlertas, alAbrirAlertas = { abrirAlertas = false })
                }
            }
        }
    }
}
~~~
