package com.idat.mytripjournal.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.idat.mytripjournal.data.model.Trip
import com.idat.mytripjournal.data.repository.TripRepository

class TripsViewModel : ViewModel() {
    private val repo = TripRepository()
    val items = repo.getTripsFlow().asLiveData()

    fun start() { /* no-op; mantenemos la firma que usas en el Fragment */ }
}
