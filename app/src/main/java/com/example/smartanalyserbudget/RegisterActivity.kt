package com.example.smartanalyserbudget

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPass = findViewById<TextInputEditText>(R.id.etPassword)
        val etConfirm = findViewById<TextInputEditText>(R.id.etConfirm)

        findViewById<View>(R.id.btnRegister).setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString()
            val confirm = etConfirm.text.toString()

            val error = when {
                name.isEmpty() -> "Entrez votre nom"
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Email invalide"
                pass.length < 6 -> "Mot de passe : 6 caractères minimum"
                pass != confirm -> "Les mots de passe ne correspondent pas"
                else -> null
            }
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (DatabaseHelper(this).registerUser(name, email, pass)) {
                Session.save(this, name, email, true)
                Session.goToMain(this)
            } else {
                Toast.makeText(this, "Cet email est déjà utilisé", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.tvGoLogin).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
