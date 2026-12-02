package com.example.damflix.model.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface PeliculaApiService {

    // Catálogo inicial: https://api.tvmaze.com/shows
    @GET("shows")
    suspend fun obtenerCatalogoRemoto(): List<PeliculaDto>

    // Búsqueda por título: https://api.tvmaze.com/search/shows?q=batman
    @GET("search/shows")
    suspend fun buscarProducciones(@Query("q") consulta: String): List<SearchResultDto>
}