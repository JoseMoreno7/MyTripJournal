package com.idat.mytripjournal.ui.profile

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.BuildConfig
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.idat.mytripjournal.R
import com.idat.mytripjournal.data.repository.StorageRepository
import com.idat.mytripjournal.data.repository.TripRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.tasks.await

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val storage by lazy { StorageRepository() }
    private val tripsRepo by lazy { TripRepository() }

    private lateinit var ivAvatar: ImageView
    private lateinit var tvEmail: TextView
    private lateinit var etDisplayName: EditText
    private lateinit var tvTripsCount: TextView
    private lateinit var tvLastTrip: TextView
    private lateinit var tvVersion: TextView
    private lateinit var btnChangeAvatar: View
    private lateinit var btnSaveDisplayName: View
    private lateinit var btnResetPassword: View
    private lateinit var btnDeleteAccount: View
    private lateinit var btnSignOut: View

    private var tempPhotoUri: Uri? = null
    private var pickedImageUri: Uri? = null

    // --- Galería ---
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                pickedImageUri = uri
                ivAvatar.setImageURI(uri)
                uploadAvatarAndUpdateProfile(uri)
            }
        }

    // --- Cámara ---
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            if (ok && tempPhotoUri != null) {
                pickedImageUri = tempPhotoUri
                ivAvatar.setImageURI(tempPhotoUri)
                uploadAvatarAndUpdateProfile(tempPhotoUri!!)
            } else {
                tempPhotoUri = null
            }
        }

    private val askCameraPerm =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCamera() else toast("Permiso de cámara denegado")
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ivAvatar = view.findViewById(R.id.ivAvatar)
        tvEmail = view.findViewById(R.id.tvEmail)
        etDisplayName = view.findViewById(R.id.etDisplayName)
        tvTripsCount = view.findViewById(R.id.tvTripsCount)
        tvLastTrip = view.findViewById(R.id.tvLastTrip)
        tvVersion = view.findViewById(R.id.tvVersion)
        btnChangeAvatar = view.findViewById(R.id.btnChangeAvatar)
        btnSaveDisplayName = view.findViewById(R.id.btnSaveDisplayName)
        btnResetPassword = view.findViewById(R.id.btnResetPassword)
        btnDeleteAccount = view.findViewById(R.id.btnDeleteAccount)
        btnSignOut = view.findViewById(R.id.btnSignOut)

        // Datos usuario
        val u = auth.currentUser
        tvEmail.text = u?.email ?: "-"
        etDisplayName.setText(u?.displayName ?: "")
        tvVersion.text = "Versión ${BuildConfig.VERSION_NAME}"

        // Avatar actual
        val photo = u?.photoUrl
        Glide.with(ivAvatar)
            .load(photo)
            .circleCrop()
            .placeholder(R.mipmap.ic_launcher_round)
            .into(ivAvatar)

        // Cambiar avatar (cámara o galería)
        btnChangeAvatar.setOnClickListener { showImagePicker() }

        // Guardar display name
        btnSaveDisplayName.setOnClickListener {
            val name = etDisplayName.text.toString().trim()
            if (name.isEmpty()) {
                etDisplayName.error = "Obligatorio"
                return@setOnClickListener
            }
            lifecycleScope.launch {
                try {
                    val req = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    auth.currentUser?.updateProfile(req)?.addOnSuccessListener {
                        Snackbar.make(view, "Nombre actualizado", Snackbar.LENGTH_SHORT).show()
                    }?.addOnFailureListener { e ->
                        Snackbar.make(view, e.message ?: "Error", Snackbar.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Snackbar.make(view, e.message ?: "Error", Snackbar.LENGTH_LONG).show()
                }
            }
        }

        // Reset password por email
        btnResetPassword.setOnClickListener {
            val email = auth.currentUser?.email
            if (email.isNullOrBlank()) {
                toast("Tu cuenta no tiene email")
                return@setOnClickListener
            }
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener { toast("Correo enviado a $email") }
                .addOnFailureListener { e -> toast(e.message ?: "Error al enviar correo") }
        }

        // Eliminar cuenta (con reauth)
        btnDeleteAccount.setOnClickListener { confirmDeleteAccount(view) }

        // Cerrar sesión
        btnSignOut.setOnClickListener {
            auth.signOut()
            toast("Sesión cerrada")
            // Tu flujo ya muestra Auth al reiniciar app o al volver a Main
            requireActivity().recreate()
        }

        // Stats de viajes
        lifecycleScope.launch {
            tripsRepo.getTripsFlow().collectLatest { list ->
                tvTripsCount.text = "Viajes: ${list.size}"
                val last = list.maxByOrNull { it.createdAt }
                tvLastTrip.text = if (last != null) {
                    "Último viaje: " + formatDate(last.createdAt)
                } else {
                    "Último viaje: -"
                }
            }
        }
    }

    // ---------- Helpers ----------

    private fun showImagePicker() {
        val opciones = arrayOf("Tomar foto", "Elegir de galería")
        AlertDialog.Builder(requireContext())
            .setTitle("Actualizar foto de perfil")
            .setItems(opciones) { _, which ->
                when (which) {
                    0 -> {
                        val granted = ContextCompat.checkSelfPermission(
                            requireContext(), Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchCamera() else askCameraPerm.launch(Manifest.permission.CAMERA)
                    }
                    1 -> pickImage.launch("image/*")
                }
            }
            .show()
    }

    private fun launchCamera() {
        tempPhotoUri = createTempImageUri()
        takePicture.launch(tempPhotoUri)
    }

    private fun createTempImageUri(): Uri {
        val imagesDir = File(requireContext().cacheDir, "avatars").apply { mkdirs() }
        val image = File.createTempFile("avatar_${System.currentTimeMillis()}_", ".jpg", imagesDir)
        return FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            image
        )
    }

    private fun uploadAvatarAndUpdateProfile(localUri: Uri) {
        val root = view ?: return
        (root.findViewById<Button>(R.id.btnChangeAvatar))?.isEnabled = false
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val url = storage.uploadAvatarImage(localUri)
                val req = UserProfileChangeRequest.Builder()
                    .setPhotoUri(Uri.parse(url))
                    .build()
                auth.currentUser?.updateProfile(req)?.awaitUnit()
                launch(Dispatchers.Main) {
                    Snackbar.make(root, "Foto de perfil actualizada", Snackbar.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Snackbar.make(root, e.message ?: "Error subiendo avatar", Snackbar.LENGTH_LONG).show()
                }
            } finally {
                launch(Dispatchers.Main) {
                    (root.findViewById<Button>(R.id.btnChangeAvatar))?.isEnabled = true
                }
            }
        }
    }

    private fun confirmDeleteAccount(anchor: View) {
        val email = auth.currentUser?.email
        if (email.isNullOrBlank()) {
            toast("No se puede eliminar: sin email")
            return
        }

        val input = EditText(requireContext()).apply {
            hint = "Tu contraseña"
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar cuenta")
            .setMessage("Esta acción es permanente. Ingresa tu contraseña para continuar.")
            .setView(input)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                val pwd = input.text.toString()
                if (pwd.isBlank()) {
                    toast("Contraseña requerida")
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    try {
                        val cred = EmailAuthProvider.getCredential(email, pwd)
                        auth.currentUser?.reauthenticate(cred)?.awaitUnit()
                        auth.currentUser?.delete()?.awaitUnit()
                        toast("Cuenta eliminada")
                        requireActivity().finish()
                    } catch (e: Exception) {
                        Snackbar.make(anchor, e.message ?: "No se pudo eliminar", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            .show()
    }

    private fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    private fun toast(msg: String) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
}

/** Await para Tasks<Void> y devolver Unit sin warnings */
private suspend fun com.google.android.gms.tasks.Task<Void>.awaitUnit() {
    this.await()
}

