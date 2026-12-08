package com.example.rentcar

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.rentcar.data.Car
import com.example.rentcar.data.CarRepository
import com.example.rentcar.presentation.home.CarAdapter
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

abstract class CatalogActivity : AppCompatActivity() {

    protected abstract val isSearchResults: Boolean

    private val repository = CarRepository()
    private val prefs by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

    private lateinit var adapter: CarAdapter
    private lateinit var recycler: RecyclerView
    private lateinit var search: SearchView
    private lateinit var message: TextView
    private lateinit var progress: ProgressBar
    private lateinit var retry: MaterialButton
    private var request: Job? = null

    private val queryKey: String
        get() = "last_car_query_" + prefs.getString("session_email", "").orEmpty()

    private val openKey: String
        get() = "search_results_open_" + prefs.getString("session_email", "").orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.catalogRoot)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            insets
        }

        recycler = findViewById(R.id.recyclerCars)
        search = findViewById(R.id.searchViewCars)
        message = findViewById(R.id.tvEmptyCars)
        progress = findViewById(R.id.progressCars)
        retry = findViewById(R.id.btnRetryCars)

        adapter = CarAdapter(
            emptyList(),
            onDetailsClick = { car -> openCar(CarDetailsActivity::class.java, car) },
            onBookClick = { car -> openCar(RentalActivity::class.java, car) }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        val title = findViewById<TextView>(R.id.tvCatalogTitle)
        val back = findViewById<MaterialButton>(R.id.btnCatalogBack)
        val subtitle = findViewById<TextView>(R.id.tvHomeSubtitle)
        val initialQuery = if (isSearchResults) {
            savedInstanceState?.getString("query")
                ?: intent.getStringExtra("query")
                ?: prefs.getString(queryKey, "").orEmpty()
        } else {
            prefs.getString(queryKey, "").orEmpty()
        }

        if (isSearchResults) {
            title.text = "Результаты поиска"
            subtitle.visibility = View.GONE
            back.visibility = View.VISIBLE
            back.setOnClickListener { closeResults() }
            prefs.edit().putBoolean(openKey, true).apply()
            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    closeResults()
                }
            })
        } else {
            subtitle.text = "Давайте найдем автомобиль"
        }

        search.setQuery(initialQuery, false)
        search.clearFocus()

        search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val value = query.orEmpty().trim()
                search.clearFocus()
                if (isSearchResults) {
                    loadCars(value)
                } else if (value.isNotEmpty()) {
                    openResults(value)
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (isSearchResults) {
                    loadCars(newText.orEmpty().trim(), 350)
                }
                return true
            }
        })

        retry.setOnClickListener {
            loadCars(if (isSearchResults) search.query.toString().trim() else "")
        }

        val navigation = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        navigation.selectedItemId = R.id.nav_home
        navigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    if (isSearchResults) closeResults() else recycler.scrollToPosition(0)
                    true
                }
                R.id.nav_bookmarks -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    false
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    false
                }
                else -> false
            }
        }
        navigation.setOnItemReselectedListener { item ->
            if (item.itemId == R.id.nav_home) {
                if (isSearchResults) closeResults() else recycler.scrollToPosition(0)
            }
        }

        if (!isSearchResults && savedInstanceState == null &&
            prefs.getBoolean(openKey, false) && initialQuery.isNotBlank()
        ) {
            openResults(initialQuery)
        }

        loadCars(if (isSearchResults) initialQuery else "")
    }

    private fun openCar(destination: Class<out AppCompatActivity>, car: Car) {
        startActivity(Intent(this, destination).apply {
            putExtra("car_id", car.id)
            putExtra("car_name", "${car.brand} ${car.model}")
            putExtra("car_price", car.pricePerDay)
            putExtra("car_image_url", car.imageUrl)
        })
    }

    private fun openResults(query: String) {
        prefs.edit().putString(queryKey, query).apply()
        startActivity(Intent(this, SearchResultsActivity::class.java).putExtra("query", query))
    }

    private fun closeResults() {
        prefs.edit().putBoolean(openKey, false).apply()
        finish()
    }

    private fun loadCars(query: String, debounce: Long = 0) {
        request?.cancel()
        if (isSearchResults) prefs.edit().putString(queryKey, query).apply()

        progress.visibility = View.VISIBLE
        recycler.visibility = View.GONE
        message.visibility = View.GONE
        retry.visibility = View.GONE

        request = lifecycleScope.launch {
            try {
                if (debounce > 0) delay(debounce)
                val cars = if (isSearchResults) repository.searchCars(query) else repository.getCars()
                adapter.updateCars(cars)
                progress.visibility = View.GONE
                recycler.visibility = if (cars.isEmpty()) View.GONE else View.VISIBLE
                if (cars.isEmpty()) {
                    message.text = "Автомобили не найдены"
                    message.visibility = View.VISIBLE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DriveNext", "Ошибка загрузки каталога", e)
                progress.visibility = View.GONE
                message.text = if (isSearchResults) {
                    "Не удалось выполнить поиск. Попробуйте снова."
                } else {
                    "Не удалось загрузить данные. Попробуйте снова."
                }
                message.visibility = View.VISIBLE
                retry.visibility = View.VISIBLE
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("query", search.query.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        request?.cancel()
        if (isSearchResults && isFinishing) {
            prefs.edit().putBoolean(openKey, false).apply()
        }
        super.onDestroy()
    }
}
