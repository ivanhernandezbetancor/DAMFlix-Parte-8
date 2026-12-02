package com.example.damflix.model.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Singleton: solo se crea el cliente la primera vez que se usa (by lazy)
object ApiClient {
    private const val BASE_URL = "https://api.tvmaze.com/"

    val apiService: PeliculaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PeliculaApiService::class.java)
    }
}