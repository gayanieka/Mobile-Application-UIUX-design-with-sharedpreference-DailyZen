package com.example.dailyzen

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home)

        // --- Notifications + habit reminder ---
        NotificationUtils.ensureChannels(this)
        if (!Prefs.habitReminderEnabled(this)) {
            HabitReminderWorker.cancel(this)
        } else {
            val (h, m) = Prefs.habitReminderTime(this)
            HabitReminderWorker.scheduleNext(this, h, m)
        }

        // --- Must be logged in ---
        val email = AuthManager.getLoggedInEmail(this)
        if (email == null) {
            startActivity(Intent(this, LoginpageActivity::class.java))
            finish()
            return
        }

        // --- Header row: greeting + inline buttons ---
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val btnProfile = findViewById<ImageButton>(R.id.btnProfile)
        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)

        val displayName = Prefs.userName(this).ifEmpty {
            email.substringBefore('@', "there")
        }
        tvWelcome.text = "Embrace Peace Everyday..."

        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // --- "Today" chip text ---
        runCatching {
            val df = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
            findViewById<Chip>(R.id.chipToday).text = df.format(Date())
        }

        // --- Bottom navigation + NavController ---
        val navHost =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        bottomNav = findViewById(R.id.bottom_navigation)
        bottomNav.setupWithNavController(navController)
        bottomNav.setOnItemReselectedListener { /* no-op */ }
    }

    /** Allow fragments to switch tabs by menu item id */
    fun selectTab(itemId: Int) {
        if (::bottomNav.isInitialized) bottomNav.selectedItemId = itemId
    }
}
