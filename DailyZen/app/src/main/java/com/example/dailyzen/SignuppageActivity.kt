package com.example.dailyzen

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SignuppageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.signuppage) // <-- match your layout file name

        val editTextUsername = findViewById<EditText>(R.id.editTextUsername)
        val editTextEmail = findViewById<EditText>(R.id.editTextEmail)
        val editTextPassword = findViewById<EditText>(R.id.editTextPassword)
        val buttonSignup = findViewById<Button>(R.id.buttonSignup)
        val textViewLogin = findViewById<TextView>(R.id.textViewLogin) // 👈

        buttonSignup.setOnClickListener {
            val name = editTextUsername.text?.toString()?.trim().orEmpty()
            val email = editTextEmail.text?.toString()?.trim().orEmpty()
            val pass = editTextPassword.text?.toString()?.trim().orEmpty()

            if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "All fields required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val ok = AuthManager.signup(this, name, email, pass)
            if (ok) {
                Toast.makeText(this, "Signup successful! Please login.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginpageActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Email already exists", Toast.LENGTH_SHORT).show()
            }
        }

        textViewLogin.setOnClickListener {
            startActivity(Intent(this, LoginpageActivity::class.java)) // 👈 go to Login page
            finish()
        }
    }
}
