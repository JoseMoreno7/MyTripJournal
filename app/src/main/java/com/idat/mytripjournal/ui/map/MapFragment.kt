package com.idat.mytripjournal.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.idat.mytripjournal.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class MapFragment : Fragment(R.layout.fragment_map) {

    private var map: GoogleMap? = null
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(requireActivity()) }

    private val argQuery get() = arguments?.getString("query")
    private val argTitle get() = arguments?.getString("title")
    private val hasLatLng get() = arguments?.containsKey("lat") == true && arguments?.containsKey("lng") == true
    private val argLat get() = arguments?.getDouble("lat")
    private val argLng get() = arguments?.getDouble("lng")

    private val DEFAULT_LIMA = LatLng(-12.0464, -77.0428)

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private val askPerms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        val granted = (res[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                (res[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        if (granted) afterMapReadyFlow()
        else {
            Toast.makeText(requireContext(), "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
            center(DEFAULT_LIMA, "Lima")
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mapFrag = childFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction()
                    .replace(R.id.mapContainer, it)
                    .commitNow()
            }

        mapFrag.getMapAsync { gMap ->
            map = gMap
            gMap.uiSettings.isZoomControlsEnabled = true
            gMap.uiSettings.isMyLocationButtonEnabled = true
            checkPermsThenProceed()
        }
    }

    private fun checkPermsThenProceed() {
        if (hasLocationPermission()) afterMapReadyFlow()
        else askPerms.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    @SuppressLint("MissingPermission")
    private fun afterMapReadyFlow() {
        if (hasLocationPermission()) {
            try { map?.isMyLocationEnabled = true } catch (_: SecurityException) {}
        }
        when {
            hasLatLng -> {
                val lat = argLat ?: return
                val lng = argLng ?: return
                center(LatLng(lat, lng), argTitle ?: "Ubicación")
            }
            !argQuery.isNullOrBlank() -> geocodeAndCenter(argQuery!!, argTitle)
            else -> centerOnCurrentLocation()
        }
    }

    @SuppressLint("MissingPermission")
    private fun centerOnCurrentLocation() {
        if (!hasLocationPermission()) { center(DEFAULT_LIMA, "Lima"); return }
        fused.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                center(LatLng(loc.latitude, loc.longitude), "Estás aquí")
            } else {
                val req = CurrentLocationRequest.Builder()
                    .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                    .build()
                fused.getCurrentLocation(req, null).addOnSuccessListener { l ->
                    if (l != null) center(LatLng(l.latitude, l.longitude), "Estás aquí")
                    else center(DEFAULT_LIMA, "Lima")
                }.addOnFailureListener { center(DEFAULT_LIMA, "Lima") }
            }
        }.addOnFailureListener { center(DEFAULT_LIMA, "Lima") }
    }

    private fun geocodeAndCenter(query: String, title: String?) {
        viewLifecycleOwner.lifecycleScope.launch {
            val latLng = geocodeName(query)
            if (latLng != null) {
                center(latLng, title ?: query)
            } else {
                Toast.makeText(requireContext(), "No se pudo ubicar \"$query\"", Toast.LENGTH_SHORT).show()
                centerOnCurrentLocation()
            }
        }
    }

    private suspend fun geocodeName(name: String): LatLng? =
        withContext(Dispatchers.IO) {
            try {
                val geo = Geocoder(requireContext(), Locale.getDefault())
                if (Build.VERSION.SDK_INT >= 33) {
                    suspendCancellableCoroutine { cont ->
                        geo.getFromLocationName(name, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(results: MutableList<Address>) {
                                val a = results.firstOrNull()
                                cont.resume(a?.let { LatLng(it.latitude, it.longitude) })
                            }
                            override fun onError(errorMessage: String?) {
                                cont.resume(null)
                            }
                        })
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val res = geo.getFromLocationName(name, 1)
                    val a = res?.firstOrNull()
                    a?.let { LatLng(it.latitude, it.longitude) }
                }
            } catch (_: Exception) { null }
        }

    private fun center(latLng: LatLng, title: String) {
        map?.apply {
            moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
            clear()
            addMarker(MarkerOptions().position(latLng).title(title))
        }
    }
}
