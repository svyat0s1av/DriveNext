package com.example.rentcar.data

import android.content.Context
import com.example.rentcar.data.local.AppDatabase
import com.example.rentcar.data.local.FavoriteEntity
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.time.Instant

class RentalRepository(context: Context) {
    private val dao = AppDatabase.getInstance(context).favoriteDao()
    private val client = SupabaseConfig.client
    private val json = Json { ignoreUnknownKeys = true }

    private fun owner(): String = requireNotNull(client.auth.currentUserOrNull()?.id) { "Войдите в аккаунт" }

    suspend fun getCar(id: Long): Car = client.from("cars").select {
        filter { eq("id", id) }
    }.decodeSingle<Car>()

    suspend fun isFavorite(id: Long): Boolean = dao.contains(owner(), id)

    suspend fun toggleFavorite(car: Car): Boolean {
        val user = owner()
        return if (dao.contains(user, car.id)) {
            dao.delete(user, car.id)
            false
        } else {
            dao.insert(FavoriteEntity(user, car.id, json.encodeToString(Car.serializer(), car)))
            true
        }
    }

    suspend fun favorites(): List<Car> = dao.getAll(owner()).map {
        json.decodeFromString(Car.serializer(), it.carJson)
    }

    fun driver(): Pair<String, String> {
        val data = client.auth.currentUserOrNull()?.userMetadata
        fun value(key: String) = data?.get(key)?.jsonPrimitive?.contentOrNull.orEmpty()
        val name = listOf(value("last_name"), value("first_name"), value("middle_name"))
            .filter { it.isNotBlank() }.joinToString(" ").ifBlank { value("full_name").ifBlank { value("name") } }
        return name to value("license_number")
    }

    suspend fun createBooking(carId: Long, start: Instant, end: Instant, name: String, license: String) {
        owner()
        client.postgrest.rpc("drivenext_create_booking", buildJsonObject {
            put("p_car_id", carId)
            put("p_start_at", start.toString())
            put("p_end_at", end.toString())
            put("p_driver_name", name)
            put("p_license_number", license)
        })
    }

    suspend fun bookings(): List<Booking> {
        val user = owner()
        return client.from("bookings").select { filter { eq("user_id", user) } }
            .decodeList<Booking>().sortedByDescending { Instant.parse(it.startAt) }
    }

    suspend fun booking(id: Long): Booking {
        val user = owner()
        return client.from("bookings").select { filter { eq("id", id); eq("user_id", user) } }.decodeSingle<Booking>()
    }

    suspend fun cancel(id: Long) {
        owner()
        client.postgrest.rpc("drivenext_cancel_booking", buildJsonObject { put("p_booking_id", id) })
    }
}
