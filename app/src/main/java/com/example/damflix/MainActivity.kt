package com.example.damflix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.damflix.ui.screens.AppDAMFlixMainScreen
import com.example.damflix.ui.theme.DAMflixTheme
import com.example.damflix.viewmodel.ExplorarViewModel
import com.example.damflix.viewmodel.ExplorarViewModelFactory
import com.example.damflix.viewmodel.FirestorePeliculaViewModel
import com.example.damflix.viewmodel.FirestorePeliculaViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Obtenemos el contenedor global de la aplicación
        val app = application as DAMFlixApplication

        // 2. Creamos las fábricas con el repositorio de Firestore almacenado en Application
        val firestoreFactory = FirestorePeliculaViewModelFactory(app.firestoreRepository)
        val explorarFactory = ExplorarViewModelFactory(app.firestoreRepository)

        setContent {
            DAMflixTheme {
                // 3. Compose obtiene y mantiene los ViewModel retenidos ante rotaciones
                val firestoreViewModel: FirestorePeliculaViewModel = viewModel(factory = firestoreFactory)
                val explorarViewModel: ExplorarViewModel = viewModel(factory = explorarFactory)

                // 4. Invocamos la pantalla principal pasando los dos ViewModel
                AppDAMFlixMainScreen(
                    firestoreViewModel = firestoreViewModel,
                    explorarViewModel = explorarViewModel
                )
            }
        }
    }
}