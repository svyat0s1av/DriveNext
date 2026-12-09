package com.example.rentcar

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.rentcar.data.Car
import com.example.rentcar.presentation.rental.RentalViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

abstract class Lab4Activity : AppCompatActivity() {
    protected val model by lazy { ViewModelProvider(this)[RentalViewModel::class.java] }
    protected var busy = false
        private set

    protected fun setup(layout: Int, title: String, back: Boolean = true) {
        setContentView(layout)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.lab4Root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        findViewById<TextView>(R.id.lab4Title).text = title
        findViewById<MaterialButton>(R.id.lab4Back).apply {
            visibility = if (back) View.VISIBLE else View.GONE
            setOnClickListener { finish() }
        }
    }

    protected fun text(id: Int, value: String) { findViewById<TextView>(id).text = value }

    protected fun image(id: Int, url: String?) {
        findViewById<ImageView>(id).load(url?.takeIf { it.isNotBlank() }) {
            placeholder(R.drawable.ic_car_placeholder)
            error(R.drawable.ic_car_placeholder)
            fallback(R.drawable.ic_car_placeholder)
        }
    }

    protected fun <T> runRequest(error: String, work: suspend () -> T, success: (T) -> Unit) {
        if (busy) return
        busy = true
        findViewById<ProgressBar>(R.id.lab4Progress).visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val result = work()
                success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isFinishing) AlertDialog.Builder(this@Lab4Activity).setMessage(error)
                    .setPositiveButton("OK", null).show()
            } finally {
                busy = false
                findViewById<ProgressBar>(R.id.lab4Progress).visibility = View.GONE
            }
        }
    }

    protected fun openCar(destination: Class<out AppCompatActivity>, car: Car) {
        startActivity(Intent(this, destination).putExtra("car_id", car.id))
    }

    protected fun navigation(selected: Int) {
        val nav = findViewById<BottomNavigationView>(R.id.lab4Navigation)
        nav.selectedItemId = selected
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { home(); true }
                R.id.nav_bookmarks -> {
                    if (selected != R.id.nav_bookmarks) startActivity(Intent(this, FavoritesActivity::class.java))
                    false
                }
                R.id.nav_settings -> { startActivity(Intent(this, SettingsActivity::class.java)); false }
                else -> false
            }
        }
        nav.setOnItemReselectedListener { if (it.itemId == R.id.nav_home) home() }
    }

    protected fun home() {
        val prefs = getSharedPreferences("app_preferences", MODE_PRIVATE)
        val email = prefs.getString("session_email", "").orEmpty()
        prefs.edit().putBoolean("search_results_open_$email", false).apply()
        startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
