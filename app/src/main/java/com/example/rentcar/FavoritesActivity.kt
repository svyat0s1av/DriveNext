package com.example.rentcar

import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.rentcar.presentation.home.CarAdapter
import com.google.android.material.button.MaterialButton

class FavoritesActivity : BaseRentalActivity() {
    private lateinit var adapter: CarAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_favorites, "Избранное", false)
        navigation(R.id.nav_bookmarks)
        adapter = CarAdapter(emptyList(), { openCar(CarDetailsActivity::class.java, it) }, { openCar(RentalActivity::class.java, it) })
        findViewById<RecyclerView>(R.id.recyclerFavorites).apply {
            layoutManager = LinearLayoutManager(this@FavoritesActivity)
            adapter = this@FavoritesActivity.adapter
        }
        findViewById<MaterialButton>(R.id.btnFavoritesRetry).setOnClickListener { refresh() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        runRequest("Не удалось загрузить данные. Попробуйте снова.", { model.favorites() }) { cars ->
            adapter.updateCars(cars)
            findViewById<View>(R.id.btnFavoritesRetry).visibility = View.GONE
            findViewById<View>(R.id.tvFavoritesEmpty).visibility = if (cars.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
