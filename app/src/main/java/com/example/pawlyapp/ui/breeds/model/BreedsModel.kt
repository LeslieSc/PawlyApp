package com.example.pawlyapp.ui.breeds.model

data class RazaPerro(
    val id: Int,
    val nombre: String,
    val origen: String,
    val tamano: String,
    val temperamento: String,
    val nivelCuidado: String,
    val descripcion: String,
    val recomendaciones: String,
    val imagenUrl: String? = null,
    // Las medidas pueden ser valores o intervalos. La ficha agrega las unidades.
    val pesoKg: String? = null,
    val alturaCm: String? = null,
    val esperanzaVidaAnos: String? = null,
    val personalidad: String? = null,
    val historia: String? = null,
    val datosCuriosos: List<String>? = null,
    val nivelActividad: String? = null,
    val notaMedidas: String? = null,
    val fuentes: List<FuenteRaza>? = null,
    val creditoImagen: CreditoImagen? = null,
    val dogCeoRaza: String? = null,
    val fotosDogCeo: List<FotoRaza>? = null,
    val imagenRespaldo: FotoRaza? = null,
    val imagenLocal: String? = null
)

data class FuenteRaza(val nombre: String, val url: String)

data class CreditoImagen(
    val titulo: String,
    val autor: String,
    val licencia: String,
    val urlLicencia: String,
    val urlArchivo: String
)

data class FotoRaza(val url: String, val credito: CreditoImagen?)

data class RazaPerroResponse(
    val breeds: List<RazaPerro>
)
