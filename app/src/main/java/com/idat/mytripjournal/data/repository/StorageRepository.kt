package com.idat.mytripjournal.data.repository

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

class StorageRepository {

    private val storageRoot = FirebaseStorage.getInstance()
    private val storageRef = storageRoot.reference
    private val auth = FirebaseAuth.getInstance()

    suspend fun uploadTripImage(local: Uri): String {
        val uid = auth.currentUser?.uid.orEmpty()
        val ref = storageRef.child("images/$uid/${System.currentTimeMillis()}.jpg")
        ref.putFile(local).await()
        return ref.downloadUrl.await().toString()
    }

    /** Borra un archivo en Storage a partir de su download URL. */
    suspend fun deleteByUrl(downloadUrl: String) {
        try {
            storageRoot.getReferenceFromUrl(downloadUrl).delete().await()
        } catch (_: Exception) {
            // Ignoramos errores para no bloquear otros procesos
        }
    }

    /** Sube/actualiza el avatar del usuario en avatars/<uid>.jpg y devuelve la download URL. */
    suspend fun uploadAvatarImage(local: Uri): String {
        val uid = auth.currentUser?.uid.orEmpty()
        require(uid.isNotBlank()) { "Usuario no autenticado" }
        val ref = storageRef.child("avatars/$uid.jpg")
        ref.putFile(local).await()
        return ref.downloadUrl.await().toString()
    }
}
