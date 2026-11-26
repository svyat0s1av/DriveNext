package com.example.rentcar

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        val email = getSharedPreferences("app_preferences", MODE_PRIVATE)
            .getString("session_email", "")
        findViewById<TextView>(R.id.tvHomeSubtitle).text =
            if (email.isNullOrBlank()) "Добро пожаловать!" else "Вы вошли как $email"
    }
}
