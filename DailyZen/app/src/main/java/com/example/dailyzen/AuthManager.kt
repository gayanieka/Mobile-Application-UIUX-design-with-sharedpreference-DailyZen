package com.example.dailyzen

import android.content.Context

object AuthManager {
    private const val PREFS = "user_prefs"
    private const val KEY_USERS = "users"       // Set<String>: "email|password|name"
    private const val KEY_LOGGED_IN = "logged_in_email"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun signup(ctx: Context, name: String, email: String, password: String): Boolean {
        val p = prefs(ctx)
        val users = p.getStringSet(KEY_USERS, emptySet())!!.toMutableSet()
        if (users.any { it.startsWith("$email|") }) return false
        users.add("$email|$password|$name")
        p.edit().putStringSet(KEY_USERS, users).apply()
        return true
    }

    fun login(ctx: Context, email: String, password: String): Boolean {
        val users = prefs(ctx).getStringSet(KEY_USERS, emptySet())!!
        val rec = users.find { it.startsWith("$email|") } ?: return false
        val parts = rec.split("|")
        val ok = parts.getOrNull(1) == password
        if (ok) prefs(ctx).edit().putString(KEY_LOGGED_IN, email).apply()
        return ok
    }

    fun logout(ctx: Context) { prefs(ctx).edit().remove(KEY_LOGGED_IN).apply() }
    fun getLoggedInEmail(ctx: Context): String? = prefs(ctx).getString(KEY_LOGGED_IN, null)
    fun getUserName(ctx: Context, email: String): String {
        val users = prefs(ctx).getStringSet(KEY_USERS, emptySet())!!
        val rec = users.find { it.startsWith("$email|") }
        return rec?.split("|")?.getOrNull(2) ?: "User"
    }
}
