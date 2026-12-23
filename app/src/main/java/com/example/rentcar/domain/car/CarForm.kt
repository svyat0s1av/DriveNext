package com.example.rentcar.domain.car

data class CarForm(
    val address: String,
    val year: String,
    val brand: String,
    val model: String,
    val transmission: String,
    val mileage: String,
    val description: String
) {
    fun isComplete(): Boolean = listOf(
        address, year, brand, model, transmission, mileage, description
    ).all { it.isNotBlank() }

    companion object {
        const val MAX_CAR_PHOTOS = 5
    }
}
