package com.example.pawlyapp.ui.dogids.homeDogids.model

import com.example.pawlyapp.BuildConfig
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.UUID

internal class DogIdPublicLink private constructor(val url: HttpUrl, val publicId: UUID) {
    companion object {
        fun parse(value: String): DogIdPublicLink? = parse(value, allowEmulatorPreview = false)

        fun localPreview(value: String): DogIdPublicLink? =
            if (BuildConfig.DEBUG) parse(value, allowEmulatorPreview = true) else null

        private fun parse(value: String, allowEmulatorPreview: Boolean): DogIdPublicLink? {
            val url = value.toHttpUrlOrNull() ?: return null
            val segments = url.encodedPathSegments
            val emulatorHttp = allowEmulatorPreview && url.host in setOf("10.0.2.2", "localhost", "127.0.0.1")
            if ((!url.isHttps && !emulatorHttp) || url.encodedUsername.isNotEmpty() || url.encodedPassword.isNotEmpty() ||
                url.query != null || url.fragment != null || segments.size != 2 || segments[0] != "p"
            ) {
                return null
            }

            val rawId = segments[1]
            val id = runCatching { UUID.fromString(rawId) }.getOrNull() ?: return null
            if (id.version() != 4 || id.variant() != 2 || !id.toString().equals(rawId, ignoreCase = true)) {
                return null
            }
            return DogIdPublicLink(url, id)
        }
    }
}
