package com.example.rentcar.data

import io.github.jan.supabase.postgrest.from

class CarRepository {

    suspend fun getCars(): List<Car> {

        return SupabaseConfig.client
            .from("cars")
            .select()
            .decodeList<Car>()

    }
}
