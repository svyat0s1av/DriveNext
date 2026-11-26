package com.example.rentcar.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject

object AuthRepository {

    fun signIn(
        email: String,
        password: String
    ): JSONObject = runBlocking {

        SupabaseConfig.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }

        val token = SupabaseConfig.client.auth.currentAccessTokenOrNull()

        JSONObject().put("access_token", token ?: "")
    }

    fun signUp(
        email: String,
        password: String,
        metadata: JSONObject
    ): JSONObject = runBlocking {

        SupabaseConfig.client.auth.signUpWith(Email) {
            this.email = email
            this.password = password

            data = buildJsonObject {
                put("last_name", metadata.optString("last_name"))
                put("first_name", metadata.optString("first_name"))
                put("middle_name", metadata.optString("middle_name"))
                put("birth_date", metadata.optString("birth_date"))
                put("gender", metadata.optString("gender"))
                put("license_number", metadata.optString("license_number"))
                put("license_issue_date", metadata.optString("license_issue_date"))
            }
        }

        val token = SupabaseConfig.client.auth.currentAccessTokenOrNull()

        JSONObject().put("access_token", token ?: "")
    }
}
