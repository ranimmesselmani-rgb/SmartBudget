package com.example.smartanalyserbudget

import android.app.Activity
import android.content.Context
import android.content.Intent

object Session {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun save(ctx: Context, name: String, email: String, remember: Boolean) {
        prefs(ctx).edit()
            .putString("name", name)
            .putString("email", email)
            .putBoolean("logged_in", remember)
            .apply()
    }

    fun isLoggedIn(ctx: Context) = prefs(ctx).getBoolean("logged_in", false)

    fun name(ctx: Context) = prefs(ctx).getString("name", "") ?: ""

    fun email(ctx: Context) = prefs(ctx).getString("email", "") ?: ""

    fun setName(ctx: Context, name: String) {
        prefs(ctx).edit().putString("name", name).apply()
    }

    fun goToMain(a: Activity) {
        a.startActivity(Intent(a, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        a.finish()
    }

    fun logout(a: Activity) {
        prefs(a).edit().clear().apply()
        a.startActivity(Intent(a, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        a.finish()
    }
}
