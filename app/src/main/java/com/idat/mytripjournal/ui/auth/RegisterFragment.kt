package com.idat.mytripjournal.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.idat.mytripjournal.R
import com.idat.mytripjournal.ui.main.MainActivity

class RegisterFragment : Fragment(R.layout.fragment_register) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val email = view.findViewById<EditText>(R.id.etEmail)
        val pass  = view.findViewById<EditText>(R.id.etPass)
        view.findViewById<Button>(R.id.btnRegister).setOnClickListener {
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(
                email.text.toString(), pass.text.toString()
            ).addOnSuccessListener {
                startActivity(Intent(requireContext(), MainActivity::class.java)); requireActivity().finish()
            }.addOnFailureListener { Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show() }
        }
    }
}
