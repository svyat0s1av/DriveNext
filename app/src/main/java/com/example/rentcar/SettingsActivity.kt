package com.example.rentcar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class SettingsActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        setupMenu()
        setupBottomNavigation()
        findViewById<View>(R.id.cardSettingsProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        setupProfile()
    }

    private fun setupProfile() {
        val firstName = prefs.getString("registered_first_name", "").orEmpty()
        val lastName = prefs.getString("registered_last_name", "").orEmpty()
        val email = prefs.getString("session_email", "").orEmpty()
        val fullName = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email.substringBefore("@").ifBlank { "Пользователь" } }

        findViewById<TextView>(R.id.tvSettingsName).text = fullName
        findViewById<TextView>(R.id.tvSettingsEmail).text = email

        val avatar = findViewById<ImageView>(R.id.ivSettingsAvatar)
        avatar.setImageResource(android.R.drawable.ic_menu_myplaces)
        val photo = prefs.getString("profile_photo_uri", null)
        if (!photo.isNullOrBlank()) {
            try {
                avatar.setImageURI(Uri.parse(photo))
                if (avatar.drawable == null) {
                    avatar.setImageResource(android.R.drawable.ic_menu_myplaces)
                }
            } catch (_: Exception) {
                avatar.setImageResource(android.R.drawable.ic_menu_myplaces)
            }
        }
    }

    private fun setupMenu() {
        val menuItems = mapOf(
            R.id.rowMyBookings to "Мои бронирования",
            R.id.rowTheme to "Тема",
            R.id.rowNotifications to "Уведомления",
            R.id.rowAddCar to "Подключить свой автомобиль",
            R.id.rowHelp to "Помощь",
            R.id.rowInviteFriend to "Пригласи друга"
        )
        menuItems.forEach { (id, title) ->
            findViewById<View>(id).setOnClickListener {
                when (id) {
                    R.id.rowMyBookings -> startActivity(Intent(this, BookingsActivity::class.java))
                    R.id.rowAddCar -> startActivity(Intent(this, AddCarActivity::class.java))
                    else -> Toast.makeText(this, "$title: раздел будет реализован далее", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupBottomNavigation() {
        val navigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        navigation.selectedItemId = R.id.nav_settings
        navigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    ))
                    finish()
                    true
                }
                R.id.nav_bookmarks -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    false
                }
                R.id.nav_settings -> true
                else -> false
            }
        }
    }
}
