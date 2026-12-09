package com.example.pawlyapp.ui.breeds.network

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.pawlyapp.ui.breeds.model.FotoRaza
import com.example.pawlyapp.ui.breeds.model.RazaPerro
import com.google.gson.JsonParseException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

internal object BreedPhotos {
    private val breedPath = Regex("[a-z]+(?:/[a-z]+)?")
    private val localPhotoPath = Regex("breeds/[0-9]+\\.webp")
    private val selected = ConcurrentHashMap<RazaPerro, FotoRaza>()
    private val photoLocks = ConcurrentHashMap<Int, Mutex>()
    private val dogLists = mutableMapOf<String, Set<String>>()
    private val dogListLock = Mutex()
    private val dogCeo by lazy {
        Retrofit.Builder()
            .baseUrl("https://dog.ceo/")
            .client(OkHttpClient.Builder().callTimeout(7, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DogCeoService::class.java)
    }

    fun request(context: Context, photo: FotoRaza): ImageRequest =
        ImageRequest.Builder(context)
            .data(photo.url)
            .size(768)
            .memoryCacheKey(photo.url)
            .diskCacheKey(photo.url)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()

    suspend fun load(context: Context, breed: RazaPerro): FotoRaza? =
        photoLocks.computeIfAbsent(breed.id) { Mutex() }.withLock { resolve(context, breed) }

    private suspend fun resolve(context: Context, breed: RazaPerro): FotoRaza? {
        val loader = context.imageLoader
        suspend fun ready(photo: FotoRaza): Boolean =
            loader.execute(request(context, photo)) is SuccessResult

        val previous = selected[breed]
        if (previous != null && ready(previous)) return previous
        val original = breed.imagenUrl?.takeIf { it.isNotBlank() }?.let {
            FotoRaza(it, breed.creditoImagen)
        }
        if (original != null && original != previous && ready(original)) {
            selected[breed] = original
            return original
        }
        val fromDogCeo = approvedDogCeo(breed).firstOrNull { it != previous && ready(it) }
        val local = breed.imagenLocal?.takeIf(localPhotoPath::matches)?.let {
            FotoRaza("file:///android_asset/$it", breed.creditoImagen)
        }
        val backup = fromDogCeo
            ?: breed.imagenRespaldo?.takeIf { it != previous && ready(it) }
            ?: local?.takeIf { it != previous && ready(it) }
        if (backup != null) selected[breed] = backup
        return backup
    }

    private suspend fun approvedDogCeo(breed: RazaPerro): List<FotoRaza> {
        val matches = breed.fotosDogCeo.orEmpty().filter { photo ->
            photo.credito != null && photo.url.startsWith("https://images.dog.ceo/breeds/")
        }
        val route = breed.dogCeoRaza
        if (matches.isEmpty() || route == null || !breedPath.matches(route)) return emptyList()
        val published = dogListLock.withLock {
            dogLists[route] ?: try {
                val response = dogCeo.images(route)
                if (response.status == "success") {
                    response.message.toSet().also { dogLists[route] = it }
                } else emptySet()
            } catch (_: IOException) {
                emptySet()
            } catch (_: HttpException) {
                emptySet()
            } catch (_: JsonParseException) {
                emptySet()
            }
        }
        return matches.filter { it.url in published }
    }
}

private interface DogCeoService {
    @GET("api/breed/{breed}/images")
    suspend fun images(@Path(value = "breed", encoded = true) breed: String): DogCeoImages
}

private data class DogCeoImages(val status: String, val message: List<String>)
