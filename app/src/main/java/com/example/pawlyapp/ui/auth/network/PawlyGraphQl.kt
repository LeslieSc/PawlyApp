package com.example.pawlyapp.ui.auth.network

import com.example.pawlyapp.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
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
    private val endpoint = BuildConfig.PAWLY_GRAPHQL_URL.toHttpUrlOrNull()?.takeIf { url ->
        val allowEmulator = BuildConfig.DEBUG && url.host in setOf("10.0.2.2", "localhost", "127.0.0.1")
        (url.isHttps || allowEmulator) && url.username.isEmpty() && url.password.isEmpty() &&
            url.query == null && url.fragment == null
    }
    val isConfigured: Boolean get() = endpoint != null
    private val gson = Gson()

    private interface GraphQlService {
        @POST
        suspend fun execute(
            @Url url: HttpUrl,
            @Header("Authorization") authorization: String?,
            @Body request: GraphQlRequest
        ): Response<JsonObject>
    }

    private data class GraphQlRequest(val query: String, val variables: Map<String, Any?>)

    private val service by lazy {
        val url = checkNotNull(endpoint)
        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(url.newBuilder().encodedPath("/").build())
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(GraphQlService::class.java)
    }

    fun localPublicPreview(id: String): String? {
        val actual = endpoint ?: return null
        if (!BuildConfig.DEBUG || actual.host !in setOf("10.0.2.2", "localhost", "127.0.0.1")) return null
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
