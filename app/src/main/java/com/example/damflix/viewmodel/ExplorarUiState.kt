package com.example.damflix.viewmodel

import com.example.damflix.model.PeliculaCloud

// Estados inmutables de la pantalla Explorar.
// El error guarda el id del string (no el texto) porque el ViewModel no puede usar stringResource().
sealed interface ExplorarUiState {
    object Cargando : ExplorarUiState
    data class Exito(val peliculas: List<PeliculaCloud>) : ExplorarUiState
    data class Error(val mensajeResId: Int) : ExplorarUiState
}