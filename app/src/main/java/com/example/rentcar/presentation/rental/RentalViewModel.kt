package com.example.rentcar.presentation.rental

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.rentcar.data.Car
import com.example.rentcar.data.RentalRepository
import java.time.Duration
import java.time.Instant

class RentalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RentalRepository(application)

    data class Cost(val days: Long, val rent: Long, val insurance: Long, val total: Long, val deposit: Int)

    suspend fun car(id: Long) = repository.getCar(id)
    suspend fun isFavorite(id: Long) = repository.isFavorite(id)
    suspend fun toggleFavorite(car: Car) = repository.toggleFavorite(car)
    suspend fun favorites() = repository.favorites()
    fun driver() = repository.driver()
    suspend fun bookings() = repository.bookings()
    suspend fun booking(id: Long) = repository.booking(id)
    suspend fun cancel(id: Long) = repository.cancel(id)

    fun cost(car: Car, start: Instant, end: Instant): Cost? {
        if (!end.isAfter(start)) return null
        val seconds = Duration.between(start, end).seconds
        val days = (seconds + 86399L) / 86400L
        if (days !in 1..365) return null
        val rent = car.pricePerDay.toLong() * days
        val insurance = car.insurancePerDay.toLong() * days
        return Cost(days, rent, insurance, rent + insurance, car.deposit)
    }

    suspend fun create(car: Car, start: Instant, end: Instant, name: String, license: String) {
        require(start.isAfter(Instant.now()) && cost(car, start, end) != null)
        require(name.isNotBlank() && license.length == 10)
        repository.createBooking(car.id, start, end, name, license)
    }
}
