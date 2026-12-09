package com.example.rentcar.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class Booking(
    val id: Long,
    @SerialName("car_id") val carId: Long,
    val brand: String,
    val model: String,
    @SerialName("image_url") val imageUrl: String? = null,
    val address: String,
    @SerialName("start_at") val startAt: String,
    @SerialName("end_at") val endAt: String,
    @SerialName("driver_name") val driverName: String,
    @SerialName("license_number") val licenseNumber: String,
    @SerialName("price_per_day") val pricePerDay: Int,
    @SerialName("rental_cost") val rentalCost: Long,
    @SerialName("insurance_cost") val insuranceCost: Long,
    @SerialName("total_cost") val totalCost: Long,
    val deposit: Int,
    val status: String
) {
    fun isActive(): Boolean = status == "approved" && Instant.parse(endAt).isAfter(Instant.now())
    fun statusLabel(): String = when {
        status == "cancelled" -> "Отменено"
        isActive() -> "Одобрено"
        else -> "Завершено"
    }
}
