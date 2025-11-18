package com.example.dailyzen

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginpageActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.loginpage)

        val editTextEmail = findViewById<EditText>(R.id.editTextEmail)
        val editTextPassword = findViewById<EditText>(R.id.editTextPassword)
        val buttonLogin = findViewById<Button>(R.id.buttonLogin)
        val buttonGoSignup = findViewById<Button>(R.id.buttonGoSignup)

        buttonLogin.setOnClickListener {
            val email = editTextEmail.text?.toString()?.trim().orEmpty()
            val pass  = editTextPassword.text?.toString()?.trim().orEmpty()

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                editTextEmail.error = "Invalid email"; return@setOnClickListener
            }
            if (pass.isEmpty()) { editTextPassword.error = "Required"; return@setOnClickListener }

            if (AuthManager.login(this, email, pass)) {
                val name = AuthManager.getUserName(this, email)
                Toast.makeText(this, "Welcome $name!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show()
            }
        }

        buttonGoSignup.setOnClickListener {
            startActivity(Intent(this, SignuppageActivity::class.java))
        }
    }
}
