package com.example.rentcar.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Car(
    val id: Long,
    val brand: String,
    val model: String,
    val year: Int,
    val transmission: String,
    @SerialName("price_per_day") val pricePerDay: Int,
    val fuel: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    val address: String? = null,
    val description: String? = null,
    @SerialName("insurance_per_day") val insurancePerDay: Int = 300,
    val deposit: Int = 1500
)
