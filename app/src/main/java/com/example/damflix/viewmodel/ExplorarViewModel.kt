package com.example.damflix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damflix.R
import com.example.damflix.model.FirestorePeliculaRepository
import com.example.damflix.model.PeliculaCloud
import com.example.damflix.model.remote.ApiClient
import com.example.damflix.model.remote.toDomain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class ExplorarViewModel(
    private val firestoreRepository: FirestorePeliculaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExplorarUiState>(ExplorarUiState.Cargando)
    val uiState: StateFlow<ExplorarUiState> = _uiState.asStateFlow()

    init {
        cargarPeliculasOnline()
    }

    fun cargarPeliculasOnline() {
        viewModelScope.launch {
            _uiState.value = ExplorarUiState.Cargando
            try {
                val dtos = ApiClient.apiService.obtenerCatalogoRemoto()
                val peliculasLimpias = dtos.map { it.toDomain() }
                _uiState.value = ExplorarUiState.Exito(peliculasLimpias)
            } catch (e: IOException) {
                // Fallo físico de red: sin conexión, modo avión...
                _uiState.value = ExplorarUiState.Error(R.string.error_sin_conexion)
            } catch (e: HttpException) {
                // El servidor respondió con un error HTTP (404, 500...)
                _uiState.value = ExplorarUiState.Error(R.string.error_servidor_http)
            }
        }
    }

    fun buscarOnline(query: String) {
        if (query.isBlank()) {
            cargarPeliculasOnline()
            return
        }
        viewModelScope.launch {
            _uiState.value = ExplorarUiState.Cargando
            try {
                val resultados = ApiClient.apiService.buscarProducciones(query)
                val listaLimpia = resultados.map { it.show.toDomain() }
                _uiState.value = ExplorarUiState.Exito(listaLimpia)
            } catch (e: IOException) {
                _uiState.value = ExplorarUiState.Error(R.string.error_sin_conexion)
            } catch (e: HttpException) {
                _uiState.value = ExplorarUiState.Error(R.string.error_servidor_http)
            }
        }
    }

    fun importarAFirestore(pelicula: PeliculaCloud) {
        viewModelScope.launch {
            firestoreRepository.guardarPelicula(pelicula)
        }
    }
}