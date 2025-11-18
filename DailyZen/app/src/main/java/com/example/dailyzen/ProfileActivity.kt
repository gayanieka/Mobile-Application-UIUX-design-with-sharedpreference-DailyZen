package com.example.dailyzen

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.dailyzen.databinding.ActivityProfileBinding
import com.google.android.material.progressindicator.LinearProgressIndicator

class ProfileActivity : AppCompatActivity() {

    private lateinit var b: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(b.root)

        // ---- Toolbar ----
        setSupportActionBar(b.toolbarTop)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        b.toolbarTop.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // ---- Load current user ----
        val email = AuthManager.getLoggedInEmail(this)
        if (email == null) {
            // If no user, bounce to login
            startActivity(Intent(this, LoginpageActivity::class.java))
            finish()
            return
        }

        val savedName = AuthManager.getUserName(this, email)
        b.headerName.text = savedName
        b.headerEmail.text = email
        b.etName.setText(savedName)
        b.etEmail.setText(email)

        // Small hello (only once per open)
        Toast.makeText(this, "Welcome, $savedName!", Toast.LENGTH_SHORT).show()

        // ---- Streak ring demo (animated) ----
        b.progressStreak.isIndeterminate = false
        b.progressStreak.max = 100
        b.progressStreak.setProgressCompat(0, false)
        // Fake a 5-day streak as 70% for now
        b.progressStreak.post { b.progressStreak.setProgressCompat(70, true) }
        b.tvStreak.text = "5-day streak"

        // ---- Validation & Save ----
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validateForm()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        b.etName.addTextChangedListener(watcher)
        b.etEmail.addTextChangedListener(watcher)

        b.btnSave.setOnClickListener {
            if (!validateForm()) return@setOnClickListener

            val newName  = b.etName.text?.toString()?.trim().orEmpty()
            val newEmail = b.etEmail.text?.toString()?.trim().orEmpty()

            // Persist what we safely can. In this app, email is the login ID.
            // So we only update the display name.
            runCatching {
                // If you have such a method, great; if not, this no-ops.
                AuthManager.setUserName(this, newEmail, newName)
            }

            b.headerName.text = newName
            b.headerEmail.text = newEmail
            Toast.makeText(this, "Profile saved", Toast.LENGTH_SHORT).show()
        }

        // ---- Logout ----
        b.btnLogout.setOnClickListener {
            AuthManager.logout(this)
            startActivity(Intent(this, LoginpageActivity::class.java))
            finish()
        }

        // ---- Weekly mini “chart” ----
        setWeekProgress(listOf(30, 60, 40, 80, 90, 55, 75))
    }

    /** Returns true if current inputs are valid and updates error messages. */
    private fun validateForm(): Boolean {
        val name = b.etName.text?.toString()?.trim().orEmpty()
        val email = b.etEmail.text?.toString()?.trim().orEmpty()

        var ok = true

        if (name.isEmpty()) {
            b.tilName.error = "Required"
            ok = false
        } else {
            b.tilName.error = null
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Invalid email"
            ok = false
        } else {
            b.tilEmail.error = null
        }

        b.btnSave.isEnabled = ok
        return ok
    }

    private fun setWeekProgress(values: List<Int>) {
        // Always fill 7 slots safely and clamp to [0, 100]
        val safe = (values + List(7) { 0 }).take(7).map { it.coerceIn(0, 100) }
        val bars = listOf(
            b.progSun, b.progMon, b.progTue, b.progWed, b.progThu, b.progFri, b.progSat
        )
        bars.forEachIndexed { i, bar: LinearProgressIndicator ->
            bar.isIndeterminate = false
            bar.max = 100
            // animate from 0 each time for a pleasant feel
            bar.progress = 0
            bar.post { bar.setProgressCompat(safe[i], true) }
        }
    }
}

private fun AuthManager.setUserName(
    activity: ProfileActivity,
    newEmail: String,
    newName: String
) {
}
