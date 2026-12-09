package com.example.pawlyapp.ui.breeds.network

import android.content.res.AssetManager
import com.example.pawlyapp.ui.breeds.model.RazaPerro
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal class BreedsCatalog(private val assets: AssetManager) {
    suspend fun load(): List<RazaPerro> {
        val bundled = withContext(Dispatchers.IO) {
            try {
                assets.open("razas_pawly.json").bufferedReader(Charsets.UTF_8).use { reader ->
                    Gson().fromJson(reader, Array<RazaPerro>::class.java)?.toList().orEmpty()
                }
            } catch (_: IOException) {
                emptyList()
            } catch (_: JsonParseException) {
                emptyList()
            }
        }
        return bundled.ifEmpty { RetrofitClient.gistService.getBreeds() }
    }
}
