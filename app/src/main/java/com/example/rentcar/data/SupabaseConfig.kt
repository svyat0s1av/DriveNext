package com.example.rentcar.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.auth.FlowType

object SupabaseConfig {
    const val USE_DEMO_MODE = false
    val client = createSupabaseClient(
        supabaseUrl = "https://plonehclkexuulcmhekl.supabase.co",
        supabaseKey = "sb_publishable_P1J-QB1BQ8e5MuTGsK0l8Q_QTbYqe7J"
    ) {
        install(Auth) {
            scheme = "com.example.rentcar"
            host = "login-callback"
            flowType = FlowType.PKCE
        }
        install(Postgrest)
        install(Storage)
    }
}
