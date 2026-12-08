package com.example.rentcar.data

import io.github.jan.supabase.postgrest.from

class CarRepository {

    suspend fun getCars(): List<Car> {
        return SupabaseConfig.client
            .from("cars")
            .select()
            .decodeList<Car>()
    }

    suspend fun searchCars(query: String): List<Car> {
        if (query.isBlank()) return getCars()

        val terms = Regex("[\\p{L}\\p{N}-]+")
            .findAll(query)
            .map { it.value }
            .toList()

        if (terms.isEmpty()) return emptyList()

        return SupabaseConfig.client
            .from("cars")
            .select {
                filter {
                    and {
                        terms.forEach { term ->
                            or {
                                ilike("brand", "%$term%")
                                ilike("model", "%$term%")
                            }
                        }
                    }
                }
            }
            .decodeList<Car>()
    }
}
