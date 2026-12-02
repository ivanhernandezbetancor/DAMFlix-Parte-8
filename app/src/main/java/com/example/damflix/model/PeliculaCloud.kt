package com.example.damflix.model

import com.google.firebase.firestore.DocumentId

// Documento de la colección "peliculas" de Cloud Firestore.
// Todos los atributos llevan valor por defecto para que Firestore pueda
// crear el objeto (necesita un constructor vacío).
data class PeliculaCloud(
    @DocumentId val id: String = "", // Firestore inyecta aquí el ID único del documento
    val titulo: String = "",
    val director: String = "",
    val anio: Int = 0,
    val esVista: Boolean = false,
    val esFavorita: Boolean = false,
    val posterUrl: String = ""
)