package com.example.smartanalyserbudget

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val bottom = findViewById<View>(R.id.splashBottom)

        if (false && Session.isLoggedIn(this)) {
            // Déjà connecté : on entre directement après le logo
            bottom.visibility = View.INVISIBLE
            Handler(Looper.getMainLooper()).postDelayed({ Session.goToMain(this) }, 1300)
        } else {
            findViewById<View>(R.id.btnStart).setOnClickListener {
                startActivity(Intent(this, RegisterActivity::class.java))
            }
            findViewById<View>(R.id.btnLogin).setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
            }
        }
    }
}
