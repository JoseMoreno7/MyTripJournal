package com.idat.mytripjournal.ui.auth

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.idat.mytripjournal.R

class AuthActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)
        supportFragmentManager.beginTransaction()
            .replace(R.id.authHost, LoginFragment())
            .commit()
    }
}