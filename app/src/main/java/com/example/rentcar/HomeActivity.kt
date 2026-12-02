package com.example.rentcar

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.rentcar.data.Car
import com.example.rentcar.data.CarRepository
import com.example.rentcar.presentation.home.CarAdapter
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : AppCompatActivity() {

    private lateinit var carAdapter: CarAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var searchView: SearchView
    private lateinit var emptyView: TextView

    private var allCars: List<Car> = emptyList()

    private val carRepository = CarRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val prefs = getSharedPreferences(
            "app_preferences",
            MODE_PRIVATE
        )

        val email = prefs.getString("session_email", "")

        findViewById<TextView>(R.id.tvHomeSubtitle).text =
            if (email.isNullOrBlank()) {
                "Добро пожаловать!"
            } else {
                "Вы вошли как $email"
            }

        recyclerView = findViewById(R.id.recyclerCars)
        searchView = findViewById(R.id.searchViewCars)
        emptyView = findViewById(R.id.tvEmptyCars)

        val bottomNavigation =
            findViewById<BottomNavigationView>(
                R.id.bottomNavigationView
            )

        carAdapter = CarAdapter(emptyList()) { car ->
            Toast.makeText(
                this,
                "${car.brand} ${car.model}",
                Toast.LENGTH_SHORT
            ).show()
        }

        recyclerView.layoutManager =
            LinearLayoutManager(this)

        recyclerView.adapter = carAdapter

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(
                    query: String?
                ): Boolean {
                    filterCars(query)
                    return true
                }

                override fun onQueryTextChange(
                    newText: String?
                ): Boolean {
                    filterCars(newText)
                    return true
                }
            }
        )

        bottomNavigation.selectedItemId = R.id.nav_home

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_home -> {
                    recyclerView.scrollToPosition(0)
                    true
                }

                R.id.nav_bookmarks -> {
                    Toast.makeText(
                        this,
                        "Раздел закладок добавим позже",
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                }

                R.id.nav_settings -> {
                    startActivity(
                        Intent(this, SettingsActivity::class.java)
                    )
                    true
                }

                else -> false
            }
        }

        loadCars()
    }

    private fun loadCars() {

        emptyView.text = "Загрузка автомобилей..."
        emptyView.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE

        lifecycleScope.launch {

            try {

                val cars = withContext(Dispatchers.IO) {
                    carRepository.getCars()
                }

                allCars = cars
                filterCars(searchView.query.toString())

            } catch (e: Exception) {

                Log.e("DriveNext", "Ошибка загрузки", e)

                emptyView.text =
                    "Не удалось загрузить данные. Попробуйте снова."

                emptyView.visibility = View.VISIBLE

                Toast.makeText(
                    this@HomeActivity,
                    "Ошибка загрузки автомобилей",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun filterCars(query: String?) {

        val filteredCars = if (query.isNullOrBlank()) {
            allCars
        } else {
            allCars.filter { car ->
                "${car.brand} ${car.model}".contains(
                    query.trim(),
                    ignoreCase = true
                )
            }
        }

        carAdapter.updateCars(filteredCars)

        recyclerView.visibility =
            if (filteredCars.isEmpty()) View.GONE else View.VISIBLE

        emptyView.visibility =
            if (filteredCars.isEmpty()) View.VISIBLE else View.GONE

        emptyView.text = if (allCars.isEmpty()) {
            "Автомобили не найдены"
        } else {
            "Автомобили не найдены"
        }
    }
}
