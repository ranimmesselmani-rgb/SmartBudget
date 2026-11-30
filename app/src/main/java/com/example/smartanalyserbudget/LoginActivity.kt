package com.example.smartanalyserbudget

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etId = findViewById<TextInputEditText>(R.id.etId)
        val etPass = findViewById<TextInputEditText>(R.id.etPassword)
        val cbRemember = findViewById<CheckBox>(R.id.cbRemember)

        findViewById<View>(R.id.btnLogin).setOnClickListener {
            val id = etId.text.toString().trim()
            val pass = etPass.text.toString()
            if (id.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Remplissez tous les champs", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val user = DatabaseHelper(this).login(id, pass)
            if (user == null) {
                Toast.makeText(this, "Identifiants incorrects", Toast.LENGTH_SHORT).show()
            } else {
                Session.save(this, user.first, user.second, cbRemember.isChecked)
                Session.goToMain(this)
            }
        }

        findViewById<View>(R.id.tvForgot).setOnClickListener {
            Toast.makeText(this, "Bientôt disponible", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnCreate).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        findViewById<View>(R.id.btnGoogle).setOnClickListener {
            Toast.makeText(this, "Connexion Google : bientôt disponible", Toast.LENGTH_SHORT).show()
        }
    }
}
