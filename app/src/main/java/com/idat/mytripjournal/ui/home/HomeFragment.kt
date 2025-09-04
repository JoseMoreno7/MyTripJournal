package com.idat.mytripjournal.ui.home

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.idat.mytripjournal.R
import android.app.Activity
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.Autocomplete
import com.google.android.libraries.places.widget.AutocompleteActivity
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode


class HomeFragment : Fragment(R.layout.fragment_home) {
    private val vm: HomeViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val et = view.findViewById<EditText>(R.id.etCity)
        val btn = view.findViewById<Button>(R.id.btnSearch)
        val tv  = view.findViewById<TextView>(R.id.tvResult)

        val btnPlaces = view.findViewById<View>(R.id.btnPlaces)
        btnPlaces?.setOnClickListener {
            val fields = listOf(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.LAT_LNG,
                Place.Field.ADDRESS
            )

            val intent = Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields)
                // .setCountries(listOf("PE")) // <- si quieres limitar a Perú
                .build(requireContext())

            autocompleteLauncher.launch(intent)
        }

        vm.weatherText.observe(viewLifecycleOwner) { tv.text = it }
        btn.setOnClickListener { vm.search(et.text.toString().trim()) }

        view.findViewById<Button>(R.id.btnOpenMap)?.setOnClickListener {
            findNavController().navigate(R.id.mapFragment)
        }

    }

    private val autocompleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val place = Autocomplete.getPlaceFromIntent(data!!)
                val latLng = place.latLng
                if (latLng != null) {
                    // Navegamos a tu MapFragment con lat/lng y título
                    findNavController().navigate(
                        R.id.mapFragment,
                        bundleOf(
                            "lat" to latLng.latitude,
                            "lng" to latLng.longitude,
                            "title" to (place.name ?: place.address ?: "Lugar")
                        )
                    )
                } else {
                    Toast.makeText(requireContext(), "No se obtuvo lat/lng", Toast.LENGTH_SHORT).show()
                }
            }
            AutocompleteActivity.RESULT_ERROR -> {
                val status = Autocomplete.getStatusFromIntent(data!!)
                Toast.makeText(requireContext(), status.statusMessage ?: "Error en Autocomplete", Toast.LENGTH_SHORT).show()
            }
            Activity.RESULT_CANCELED -> { /* usuario canceló */ }
        }
    }

}
