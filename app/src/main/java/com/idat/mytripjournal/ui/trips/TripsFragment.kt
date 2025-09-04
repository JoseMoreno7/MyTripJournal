package com.idat.mytripjournal.ui.trips

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.snackbar.Snackbar
import com.idat.mytripjournal.R
import com.idat.mytripjournal.data.model.Trip
import com.idat.mytripjournal.data.repository.TripRepository
import com.idat.mytripjournal.data.repository.StorageRepository
import kotlinx.coroutines.launch

class TripsFragment : Fragment(R.layout.fragment_trips) {
    private val vm: TripsViewModel by viewModels()
    private lateinit var adapter: TripAdapter
    private val repo = TripRepository()
    private val storage = StorageRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val rv = view.findViewById<RecyclerView>(R.id.rvTrips)
        rv.layoutManager = LinearLayoutManager(requireContext())

        adapter = TripAdapter(
            onEdit = { trip ->
                findNavController().navigate(
                    R.id.addEditTripFragment,
                    bundleOf("tripId" to trip.id)
                )
            },
            onDelete = { trip ->
                confirmDelete(view, trip)
            },
            onMap = { trip ->
                val args =
                    if (trip.lat != null && trip.lng != null)
                        bundleOf("lat" to trip.lat, "lng" to trip.lng, "title" to trip.title)
                    else
                        bundleOf("query" to trip.city, "title" to trip.title)
                findNavController().navigate(R.id.mapFragment, args)
            }
        )
        rv.adapter = adapter

        vm.items.observe(viewLifecycleOwner) { adapter.submitList(it) }
        vm.start()
    }

    private fun confirmDelete(anchor: View, trip: Trip) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar viaje")
            .setMessage("¿Seguro que deseas eliminar \"${trip.title}\"?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        // 1) Elimina SOLO el documento (para que desaparezca de la lista)
                        repo.deleteTripDocOnly(trip.id)

                        // 2) Snackbar con DESHACER. Si no se deshace, borramos la imagen al cerrar.
                        var undone = false
                        val bar = Snackbar.make(anchor, "Viaje eliminado", Snackbar.LENGTH_LONG)
                            .setAction("DESHACER") {
                                undone = true
                                lifecycleScope.launch {
                                    // Restaurar el documento con la misma ID
                                    repo.createTrip(trip.copy(id = trip.id))
                                }
                            }

                        bar.addCallback(object : Snackbar.Callback() {
                            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                                // Si NO se deshizo y hay imagen => borrar en Storage
                                if (!undone && trip.imageUrl.isNotBlank()) {
                                    lifecycleScope.launch {
                                        storage.deleteByUrl(trip.imageUrl)
                                    }
                                }
                            }
                        })

                        bar.show()
                    } catch (e: Exception) {
                        Snackbar.make(anchor, e.message ?: "Error al eliminar", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            .show()
    }
}
