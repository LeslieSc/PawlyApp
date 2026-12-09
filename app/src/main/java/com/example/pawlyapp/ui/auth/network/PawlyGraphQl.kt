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
    ): T = requestOrNull(document, field, type, token, variables) ?: throw PawlyGraphQlError(null)

    /** Igual que [request], pero devuelve null cuando la API responde explícitamente `field: null`. */
    suspend fun <T> requestOrNull(
        document: String,
        field: String,
        type: Class<T>,
        token: String? = null,
        variables: Map<String, Any?> = emptyMap()
    ): T? {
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
        if (data.isJsonNull) return null
        return gson.fromJson(data, type) ?: throw PawlyGraphQlError(null)
    }
}
