package com.idat.mytripjournal.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.idat.mytripjournal.R
import com.idat.mytripjournal.ui.main.MainActivity

class LoginFragment : Fragment(R.layout.fragment_login) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val email = view.findViewById<EditText>(R.id.etEmail)
        val pass  = view.findViewById<EditText>(R.id.etPass)
        view.findViewById<Button>(R.id.btnLogin).setOnClickListener {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(
                email.text.toString(), pass.text.toString()
            ).addOnSuccessListener {
                startActivity(Intent(requireContext(), MainActivity::class.java)); requireActivity().finish()
            }.addOnFailureListener { Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show() }
        }
        view.findViewById<TextView>(R.id.tvGoRegister).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.authHost, RegisterFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}