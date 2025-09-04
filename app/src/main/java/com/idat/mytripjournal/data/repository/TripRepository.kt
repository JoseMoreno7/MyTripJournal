package com.idat.mytripjournal.data.repository

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.ktx.toObject
import com.idat.mytripjournal.data.model.Trip
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TripRepository {

    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val storageRepo = StorageRepository()

    private fun tripsCol() = db.collection("trips")

    suspend fun createTrip(trip: Trip) {
        val uid = auth.currentUser?.uid ?: error("Usuario no autenticado")
        val doc = if (trip.id.isBlank()) tripsCol().document() else tripsCol().document(trip.id)

        val now = System.currentTimeMillis()
        val data = trip.copy(
            id = doc.id,
            uid = uid,
            createdAt = if (trip.createdAt == 0L) now else trip.createdAt,
            updatedAt = now
        )
        doc.set(data, SetOptions.merge()).await()
    }

    suspend fun updateTrip(trip: Trip) {
        val uid = auth.currentUser?.uid ?: error("Usuario no autenticado")
        require(trip.id.isNotBlank()) { "Trip.id vacío" }

        val now = System.currentTimeMillis()
        val data = trip.copy(uid = uid, updatedAt = now)
        tripsCol().document(trip.id).set(data, SetOptions.merge()).await()
    }

    /** Borra doc + imagen inmediatamente (NO se usa en el flujo con Deshacer). */
    suspend fun deleteTrip(id: String) {
        require(id.isNotBlank())
        val docRef = tripsCol().document(id)
        val snap = docRef.get().await()

        val imgUrl = snap.getString("imageUrl")
        if (!imgUrl.isNullOrBlank()) {
            storageRepo.deleteByUrl(imgUrl)
        }
        docRef.delete().await()
    }

    /** Solo borra el documento (para usar con Snackbar y Deshacer). */
    suspend fun deleteTripDocOnly(id: String) {
        require(id.isNotBlank())
        tripsCol().document(id).delete().await()
    }

    suspend fun getTrip(id: String): Trip? {
        val snap = tripsCol().document(id).get().await()
        return snap.toObject<Trip>() // KTX (sin deprecated)
    }

    /** Stream de viajes del usuario actual, ordenado en cliente por createdAt desc */
    fun getTripsFlow(): Flow<List<Trip>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val reg = tripsCol()
            .whereEqualTo("uid", uid) // sin orderBy → no requiere índice
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.e("TripRepo", "listen error", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject<Trip>() }   // KTX (sin deprecated)
                    ?.sortedByDescending { it.createdAt }   // orden en cliente
                    ?: emptyList()
                trySend(list)
            }

        awaitClose { reg.remove() }
    }
}
