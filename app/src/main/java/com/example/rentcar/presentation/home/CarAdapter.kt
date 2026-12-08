package com.example.rentcar.presentation.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.rentcar.R
import com.example.rentcar.data.Car
import com.google.android.material.button.MaterialButton

class CarAdapter(
    private var cars: List<Car>,
    private val onDetailsClick: (Car) -> Unit,
    private val onBookClick: (Car) -> Unit
) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

    class CarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val image = itemView.findViewById<ImageView>(R.id.ivCarImage)
        private val name = itemView.findViewById<TextView>(R.id.tvCarName)
        private val year = itemView.findViewById<TextView>(R.id.tvCarYear)
        private val transmission = itemView.findViewById<TextView>(R.id.tvCarTransmission)
        private val price = itemView.findViewById<TextView>(R.id.tvCarPrice)
        private val details = itemView.findViewById<MaterialButton>(R.id.btnCarDetails)
        private val book = itemView.findViewById<MaterialButton>(R.id.btnCarBook)

        fun bind(car: Car, onDetailsClick: (Car) -> Unit, onBookClick: (Car) -> Unit) {
            name.text = "${car.brand} ${car.model}"
            year.text = "${car.year} год"
            transmission.text = listOfNotNull(car.transmission, car.fuel?.takeIf { it.isNotBlank() }).joinToString(" · ")
            price.text = "${car.pricePerDay} ₽ / день"
            image.contentDescription = "${car.brand} ${car.model}"
            image.load(car.imageUrl?.takeIf { it.isNotBlank() }) {
                placeholder(R.drawable.ic_car_placeholder)
                error(R.drawable.ic_car_placeholder)
                fallback(R.drawable.ic_car_placeholder)
            }
            details.setOnClickListener { onDetailsClick(car) }
            book.setOnClickListener { onBookClick(car) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_car, parent, false)
        return CarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(cars[position], onDetailsClick, onBookClick)
    }

    override fun getItemCount(): Int = cars.size

    fun updateCars(newCars: List<Car>) {
        cars = newCars
        notifyDataSetChanged()
    }
}
