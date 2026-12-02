package com.example.rentcar.presentation.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.rentcar.R
import com.example.rentcar.data.Car

class CarAdapter(
    private var cars: List<Car>,
    private val onDetailsClick: (Car) -> Unit
) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

    class CarViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val carImage =
            itemView.findViewById<TextView>(R.id.tvCarImage)

        private val carName =
            itemView.findViewById<TextView>(R.id.tvCarName)

        private val carYear =
            itemView.findViewById<TextView>(R.id.tvCarYear)

        private val carTransmission =
            itemView.findViewById<TextView>(R.id.tvCarTransmission)

        private val carPrice =
            itemView.findViewById<TextView>(R.id.tvCarPrice)

        private val detailsButton =
            itemView.findViewById<Button>(R.id.btnCarDetails)

        fun bind(car: Car, onDetailsClick: (Car) -> Unit) {
            carImage.text = "🚘"
            carName.text = "${car.brand} ${car.model}"
            carYear.text = "${car.year} год"
            carTransmission.text = car.transmission
            carPrice.text = "${car.pricePerDay} ₽ / день"

            detailsButton.setOnClickListener {
                onDetailsClick(car)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)

        return CarViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: CarViewHolder,
        position: Int
    ) {
        holder.bind(cars[position], onDetailsClick)
    }

    override fun getItemCount(): Int = cars.size

    fun updateCars(newCars: List<Car>) {
        cars = newCars
        notifyDataSetChanged()
    }
}
