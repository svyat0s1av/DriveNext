package com.example.rentcar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.rentcar.data.SupabaseConfig
import com.google.android.material.button.MaterialButton
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

    private lateinit var avatar: ImageView

    private val avatarPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            prefs.edit()
                .putString("profile_photo_uri", uri.toString())
                .apply()

            avatar.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        avatar = findViewById(R.id.ivProfileAvatar)

        val firstName = prefs.getString(
            "registered_first_name", ""
        )

        val lastName = prefs.getString(
            "registered_last_name", ""
        )

        val email = prefs.getString(
            "session_email", ""
        )

        val name = listOf(firstName, lastName)
            .filter { !it.isNullOrBlank() }
            .joinToString(" ")
            .ifBlank {
                email?.substringBefore("@")
                    ?.ifBlank { "Пользователь" }
                    ?: "Пользователь"
            }

        findViewById<TextView>(R.id.tvProfileName).text = name

        findViewById<TextView>(R.id.tvProfileEmail).text =
            email ?: ""

        findViewById<TextView>(R.id.tvProfileBirthDate).text =
            prefs.getString("birth_date", "Не указана")

        val photo = prefs.getString(
            "profile_photo_uri", null
        )

        if (!photo.isNullOrBlank()) {
            try {
                avatar.setImageURI(Uri.parse(photo))
            } catch (_: Exception) {
                avatar.setImageResource(
                    android.R.drawable.ic_menu_myplaces
                )
            }
        }

        findViewById<MaterialButton>(R.id.btnProfileBack)
            .setOnClickListener {
                finish()
            }

        findViewById<MaterialButton>(R.id.btnChangeAvatar)
            .setOnClickListener {
                avatarPicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }

        avatar.setOnClickListener {
            avatarPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        findViewById<MaterialButton>(R.id.btnLogout)
            .setOnClickListener {
                logout()
            }
    }

    private fun logout() {

        val button = findViewById<MaterialButton>(
            R.id.btnLogout
        )

        button.isEnabled = false
        button.text = "Выход..."

        lifecycleScope.launch {

            try {
                if (!SupabaseConfig.USE_DEMO_MODE) {
                    withContext(Dispatchers.IO) {
                        SupabaseConfig.client.auth.signOut()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "DriveNext",
                    "Ошибка выхода с сервера",
                    e
                )
            }

            prefs.edit()
                .remove("session_email")
                .remove("access_token")
                .remove("demo_session")
                .remove("registered_first_name")
                .remove("registered_last_name")
                .remove("registered_middle_name")
                .remove("birth_date")
                .remove("gender")
                .remove("profile_photo_uri")
                .remove("license_photo_uri")
                .remove("passport_photo_uri")
                .apply()

            Toast.makeText(
                this@ProfileActivity,
                "Вы вышли из профиля",
                Toast.LENGTH_SHORT
            ).show()

            val intent = Intent(
                this@ProfileActivity,
                AuthActivity::class.java
            ).apply {
                putExtra("show_login", true)

                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            startActivity(intent)
            finish()
        }
    }
}
