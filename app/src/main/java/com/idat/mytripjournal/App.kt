package com.idat.mytripjournal

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.android.libraries.places.api.Places

class App : Application() {
    override fun onCreate() {
        super.onCreate()

        Firebase.firestore.firestoreSettings = firestoreSettings {
            // Nueva forma recomendada (persistencia ON):
            setLocalCacheSettings(
                PersistentCacheSettings.newBuilder()
                    // .setSizeBytes(PersistentCacheSettings.DEFAULT_SIZE_BYTES) // opcional
                    .build()
            )
        }
        if (!Places.isInitialized()) {
            Places.initialize(this, getString(R.string.google_maps_key))
        }
    }
}
