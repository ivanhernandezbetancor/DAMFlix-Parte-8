package com.example.damflix.model

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestorePeliculaRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val coleccionPeliculas = db.collection("peliculas")

    // 1. READ: listado reactivo en tiempo real
    fun observarPeliculas(): Flow<List<PeliculaCloud>> = callbackFlow {
        val listener = coleccionPeliculas.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.toObjects(PeliculaCloud::class.java).orEmpty()
            trySend(lista)
        }
        // Se quita el listener cuando el Flow deja de recogerse
        awaitClose { listener.remove() }
    }

    // 2. READ: consulta puntual de un documento por su ID
    suspend fun obtenerPorId(id: String): PeliculaCloud? {
        if (id.isEmpty()) return null
        val snapshot = coleccionPeliculas.document(id).get().await()
        return snapshot.toObject(PeliculaCloud::class.java)
    }

    // 3. CREATE: nuevo documento (Firestore genera el ID)
    suspend fun guardarPelicula(pelicula: PeliculaCloud) {
        coleccionPeliculas.add(pelicula).await()
    }

    // 4a. UPDATE parcial: solo cambia el campo esFavorita
    suspend fun conmutarFavorito(pelicula: PeliculaCloud) {
        if (pelicula.id.isNotEmpty()) {
            coleccionPeliculas.document(pelicula.id)
                .update("esFavorita", !pelicula.esFavorita)
                .await()
        }
    }

    // 4b. UPDATE completo: sobrescribe el documento con los datos editados
    suspend fun actualizarPelicula(pelicula: PeliculaCloud) {
        if (pelicula.id.isNotEmpty()) {
            coleccionPeliculas.document(pelicula.id)
                .set(pelicula)
                .await()
        }
    }

    // 5. DELETE
    suspend fun eliminarPelicula(peliculaId: String) {
        if (peliculaId.isNotEmpty()) {
            coleccionPeliculas.document(peliculaId).delete().await()
        }
    }
}