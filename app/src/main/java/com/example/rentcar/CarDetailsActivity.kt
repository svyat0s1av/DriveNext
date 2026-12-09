package com.example.rentcar

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import com.example.rentcar.data.Car
import com.google.android.material.button.MaterialButton

class CarDetailsActivity : BaseRentalActivity() {
    private var car: Car? = null
    private var favorite = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_car_details, "Детали")
        navigation(R.id.nav_home)
        findViewById<MaterialButton>(R.id.btnDetailsRetry).setOnClickListener { load() }
        findViewById<MaterialButton>(R.id.btnDetailsBook).setOnClickListener {
            car?.let { openCar(RentalActivity::class.java, it) }
        }
        findViewById<MaterialButton>(R.id.btnFavorite).setOnClickListener {
            val current = car ?: return@setOnClickListener
            runRequest("Не удалось добавить в избранное. Попробуйте снова.", { model.toggleFavorite(current) }) {
                favorite = it
                renderFavorite()
            }
        }
        load()
    }

    private fun load() {
        runRequest("Не удалось загрузить данные. Попробуйте снова.", {
            val item = model.car(intent.getLongExtra("car_id", -1))
            item to model.isFavorite(item.id)
        }) { (item, saved) ->
            car = item
            favorite = saved
            image(R.id.ivDetailsCar, item.imageUrl)
            text(R.id.tvDetailsName, "${item.brand} ${item.model} ${item.year}")
            text(R.id.tvDetailsAddress, item.address ?: "Адрес не указан")
            text(R.id.tvDetailsDescription, item.description?.takeIf { it.isNotBlank() }
                ?: listOfNotNull("Год выпуска: ${item.year}", "КПП: ${item.transmission}", item.fuel?.let { "Топливо: $it" }).joinToString("\n"))
            text(R.id.tvDetailsPrice, "${item.pricePerDay} ₽ / день")
            findViewById<View>(R.id.detailsContent).visibility = View.VISIBLE
            findViewById<View>(R.id.btnDetailsRetry).visibility = View.GONE
            renderFavorite()
        }
    }

    private fun renderFavorite() {
        findViewById<MaterialButton>(R.id.btnFavorite).apply {
            setIconResource(if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
            iconTint = ColorStateList.valueOf(Color.parseColor(if (favorite) "#B3261E" else "#291642"))
            contentDescription = if (favorite) "Удалить из избранного" else "Добавить в избранное"
        }
    }
}
