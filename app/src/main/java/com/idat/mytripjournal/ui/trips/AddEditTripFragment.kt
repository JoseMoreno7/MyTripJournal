package com.idat.mytripjournal.ui.trips

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.idat.mytripjournal.R
import com.idat.mytripjournal.data.model.Trip
import com.idat.mytripjournal.data.repository.StorageRepository
import com.idat.mytripjournal.data.repository.TripRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

class AddEditTripFragment : Fragment(R.layout.fragment_add_edit_trip) {

    private val trips = TripRepository()
    private val storage = StorageRepository()

    private var imageUri: Uri? = null
    private var tempPhotoUri: Uri? = null
    private var editingId: String? = null
    private var existingImageUrl: String? = null

    private lateinit var iv: ImageView
    private lateinit var btnSave: Button

    private var progressDialog: AlertDialog? = null

    // --- Galería ---
    private val pickFromGallery =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                imageUri = uri
                iv.setImageURI(uri)
            }
        }

    // --- Cámara ---
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                imageUri = tempPhotoUri
                iv.setImageURI(imageUri)
            } else {
                tempPhotoUri = null
            }
        }

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCamera()
            } else {
                Toast.makeText(requireContext(), "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onViewCreated(v: View, s: Bundle?) {
        val etTitle = v.findViewById<EditText>(R.id.etTitle)
        val etDesc  = v.findViewById<EditText>(R.id.etDesc)
        val etCity  = v.findViewById<EditText>(R.id.etCity)
        iv = v.findViewById(R.id.ivPreview)
        btnSave = v.findViewById(R.id.btnSave)

        v.findViewById<Button>(R.id.btnPickImage).setOnClickListener { showImagePicker() }

        editingId = arguments?.getString("tripId")
        if (editingId != null) {
            lifecycleScope.launch {
                val t = trips.getTrip(editingId!!) ?: return@launch
                etTitle.setText(t.title)
                etDesc.setText(t.description)
                etCity.setText(t.city)
                existingImageUrl = t.imageUrl
                if (!existingImageUrl.isNullOrBlank()) {
                    Glide.with(iv).load(existingImageUrl).into(iv)
                }
            }
        }

        btnSave.setOnClickListener { btn ->
            // --- Validación simple ---
            val title = etTitle.text.toString().trim()
            val desc  = etDesc.text.toString().trim()
            val city  = etCity.text.toString().trim()

            if (title.isEmpty()) {
                Toast.makeText(requireContext(), "El título es obligatorio", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (city.isEmpty()) {
                Toast.makeText(requireContext(), "La ciudad es obligatoria", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (desc.length < 10) {
                Toast.makeText(requireContext(), "La descripción debe tener al menos 10 caracteres", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btn.isEnabled = false
            showLoading("Guardando...")
            lifecycleScope.launch {
                try {
                    val imgUrl = when {
                        imageUri != null -> storage.uploadTripImage(imageUri!!)
                        !existingImageUrl.isNullOrBlank() -> existingImageUrl!!
                        else -> ""
                    }
                    val trip = Trip(
                        id = editingId ?: "",
                        title = title,
                        description = desc,
                        city = city,
                        imageUrl = imgUrl
                    )
                    if (editingId == null) trips.createTrip(trip) else trips.updateTrip(trip)
                    findNavController().navigateUp()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), e.message ?: "Error al guardar", Toast.LENGTH_SHORT).show()
                } finally {
                    hideLoading()
                    btn.isEnabled = true
                }
            }
        }
    }


    // ---------- Loader ----------
    private fun showLoading(text: String) {
        if (progressDialog?.isShowing == true) return
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(48, 32, 48, 32)
            addView(ProgressBar(requireContext()))
            addView(TextView(requireContext()).apply {
                this.text = text
                textSize = 16f
                setPadding(32, 0, 0, 0)
            })
        }
        progressDialog = AlertDialog.Builder(requireContext())
            .setView(content)
            .setCancelable(false)
            .create().also { it.show() }
    }

    private fun hideLoading() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    // ---------- Helpers ----------
    private fun showImagePicker() {
        val opciones = arrayOf("Tomar foto", "Elegir de galería")
        AlertDialog.Builder(requireContext())
            .setTitle("Añadir foto")
            .setItems(opciones) { _, which ->
                when (which) {
                    0 -> {
                        if (ContextCompat.checkSelfPermission(
                                requireContext(), Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            launchCamera()
                        } else {
                            requestCameraPermission.launch(Manifest.permission.CAMERA)
                        }
                    }
                    1 -> pickFromGallery.launch("image/*")
                }
            }
            .show()
    }

    private fun launchCamera() {
        tempPhotoUri = createTempImageUri()
        takePicture.launch(tempPhotoUri)
    }

    private fun createTempImageUri(): Uri {
        val imagesDir = File(requireContext().cacheDir, "images").apply { mkdirs() }
        val image = File.createTempFile("trip_${System.currentTimeMillis()}_", ".jpg", imagesDir)
        return FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            image
        )
    }

    // --- Geocoding (sin deprecations en 33+) ---
    private suspend fun geocodeCity(name: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            try {
                val geo = Geocoder(requireContext(), Locale.getDefault())
                if (Build.VERSION.SDK_INT >= 33) {
                    suspendCancellableCoroutine { cont ->
                        geo.getFromLocationName(name, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(results: MutableList<Address>) {
                                val a = results.firstOrNull()
                                cont.resume(a?.let { it.latitude to it.longitude })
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
                    a?.let { it.latitude to it.longitude }
                }
            } catch (_: Exception) { null }
        }
}
