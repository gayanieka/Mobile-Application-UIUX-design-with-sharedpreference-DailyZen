package com.example.dailyzen

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

/** For Activities */
fun AppCompatActivity.setupTopBar(toolbar: MaterialToolbar, title: String? = null) {
    if (!title.isNullOrBlank()) toolbar.title = title
    toolbar.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            R.id.action_open_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> false
        }
    }
}

/** For Fragments */
fun setupTopBarForFragment(ctx: Context, toolbar: MaterialToolbar, title: String? = null) {
    if (!title.isNullOrBlank()) toolbar.title = title
    toolbar.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            R.id.action_open_settings -> {
                ctx.startActivity(Intent(ctx, SettingsActivity::class.java))
                true
            }
            else -> false
        }
    }
}
