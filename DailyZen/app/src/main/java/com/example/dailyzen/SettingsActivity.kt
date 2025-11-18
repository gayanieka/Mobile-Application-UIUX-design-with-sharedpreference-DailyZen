package com.example.dailyzen

import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.dailyzen.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private var onNotifGranted: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar
        setSupportActionBar(binding.toolbarTop)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarTop.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Ensure channels
        NotificationUtils.ensureChannels(this)

        // ========== Dark Mode ==========
        binding.swDarkMode.isChecked = Prefs.darkMode(this)
        binding.swDarkMode.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setDarkMode(this, isChecked)
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        // ========== Widget ==========
        binding.swWidget.isChecked = Prefs.widgetEnabled(this)
        binding.swWidget.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setWidgetEnabled(this, isChecked)
            Toast.makeText(
                this,
                if (isChecked) "Widget enabled" else "Widget disabled",
                Toast.LENGTH_SHORT
            ).show()
        }


        // ========== Habit Reminder ==========
        val (savedHour, savedMin) = Prefs.habitReminderTime(this)
        updateHabitTimeText(savedHour, savedMin)

        binding.swHabitReminder.isChecked = Prefs.habitReminderEnabled(this)
        binding.swHabitReminder.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setHabitReminderEnabled(this, isChecked)
            if (isChecked) {
                HabitReminderWorker.scheduleNext(this, savedHour, savedMin)
                Toast.makeText(this, "Habit reminder enabled", Toast.LENGTH_SHORT).show()
            } else {
                HabitReminderWorker.cancel(this)
                Toast.makeText(this, "Habit reminder disabled", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPickHabitTime.setOnClickListener {
            val picker = TimePickerDialog(
                this,
                { _, hour, minute ->
                    Prefs.setHabitReminderEnabled(this, true)
                    Prefs.setHabitReminderTime(this, hour, minute)
                    updateHabitTimeText(hour, minute)
                    HabitReminderWorker.cancel(this)
                    HabitReminderWorker.scheduleNext(this, hour, minute)
                    binding.swHabitReminder.isChecked = true
                    Toast.makeText(
                        this,
                        "Reminder set for %02d:%02d".format(hour, minute),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                savedHour,
                savedMin,
                true
            )
            picker.show()
        }

        binding.btnApplyHabitReminder.setOnClickListener {
            if (!Prefs.habitReminderEnabled(this)) {
                Toast.makeText(this, "Enable habit reminder first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val (hour, minute) = Prefs.habitReminderTime(this)
            HabitReminderWorker.cancel(this)
            HabitReminderWorker.scheduleNext(this, hour, minute)
            Toast.makeText(this, "Habit reminder applied", Toast.LENGTH_SHORT).show()
        }

        // ========== Open Notification Settings ==========
        binding.btnOpenNotifications.setOnClickListener {
            val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(i)
        }

        // ========== Export / Import / Reset ==========
        binding.btnExport.setOnClickListener {
            val uri = runCatching { ExportUtils.exportAppStatePdf(this) }.getOrNull()
            if (uri == null) {
                Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show()
            } else {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(share, "Share DailyZen export"))
            }
        }

        binding.btnImport.setOnClickListener {
            Toast.makeText(this, "Import (from clipboard) unchanged. Use your previous flow.", Toast.LENGTH_SHORT).show()
        }

        binding.btnResetAll.setOnClickListener {
            Prefs.logout(this)
            HydrationScheduler.cancel(this)
            HabitReminderWorker.cancel(this)
            Toast.makeText(this, "All data reset", Toast.LENGTH_SHORT).show()
        }
    }

    // Update time label
    private fun updateHabitTimeText(hour: Int, min: Int) {
        binding.tvHabitTime.text = "Time: %02d:%02d".format(hour, min)
    }

    // --- Notification permission (Android 13+) ---
    private fun requestPostNotificationsIfNeeded(onGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT < 33) {
            onGranted(); return
        }
        val perm = android.Manifest.permission.POST_NOTIFICATIONS
        if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
            onGranted(); return
        }
        onNotifGranted = onGranted
        requestPermissions(arrayOf(perm), 9911)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 9911) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted) onNotifGranted?.invoke()
            else Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
            onNotifGranted = null
        }
    }
}
