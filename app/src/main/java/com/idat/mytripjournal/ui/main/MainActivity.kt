package com.idat.mytripjournal.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.idat.mytripjournal.R
import com.idat.mytripjournal.ui.auth.AuthActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Redirige a Auth si no hay sesión
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        val navController = navHost.navController

        findViewById<BottomNavigationView>(R.id.bottomNav)
            .setupWithNavController(navController)

        val fab = findViewById<FloatingActionButton>(R.id.fabAdd)

        // Muestra FAB solo en el fragment de "Mis viajes"
        navController.addOnDestinationChangedListener { _, dest, _ ->
            fab.visibility = if (dest.id == R.id.tripsFragment) View.VISIBLE else View.GONE
        }
        fab.setOnClickListener {
            navController.navigate(R.id.addEditTripFragment)
        }
    }
}
