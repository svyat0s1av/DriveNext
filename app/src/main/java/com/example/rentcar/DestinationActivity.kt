package com.example.rentcar

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import coil.load
import com.google.android.material.button.MaterialButton

abstract class DestinationActivity : AppCompatActivity() {
    protected abstract val screenTitle: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_destination)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.destinationRoot)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val padding = (20 * resources.displayMetrics.density).toInt()
            view.setPadding(padding + bars.left, padding + bars.top, padding + bars.right, padding + bars.bottom)
            insets
        }
        findViewById<TextView>(R.id.tvDestinationTitle).text = screenTitle
        val carName = intent.getStringExtra("car_name")
        val name = findViewById<TextView>(R.id.tvDestinationCar)
        val price = findViewById<TextView>(R.id.tvDestinationPrice)
        val image = findViewById<ImageView>(R.id.ivDestinationCar)
        if (carName != null) {
            name.text = carName
            price.text = "${intent.getIntExtra("car_price", 0)} ₽ / день"
            image.visibility = View.VISIBLE
            image.load(intent.getStringExtra("car_image_url")) {
                placeholder(R.drawable.ic_car_placeholder)
                error(R.drawable.ic_car_placeholder)
                fallback(R.drawable.ic_car_placeholder)
            }
        }
        findViewById<MaterialButton>(R.id.btnDestinationBack).setOnClickListener { finish() }
    }
}

class CarDetailsActivity : DestinationActivity() {
    override val screenTitle = "Детали"
}

class RentalActivity : DestinationActivity() {
    override val screenTitle = "Оформление аренды"
}

class BookingsActivity : DestinationActivity() {
    override val screenTitle = "Мои бронирования"
}

class FavoritesActivity : DestinationActivity() {
    override val screenTitle = "Избранное"
}

class AddCarActivity : DestinationActivity() {
    override val screenTitle = "Подключить свой автомобиль"
}
