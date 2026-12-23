package com.example.rentcar.data

import com.example.rentcar.domain.car.CarForm
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

class AddCarRepository {
    private val client = SupabaseConfig.client

    suspend fun saveCarDraft(draftId: String, car: CarForm) {
        client.postgrest.rpc("drivenext_save_car_draft", buildJsonObject {
            put("p_id", draftId)
            put("p_address", car.address)
            put("p_year", car.year.toInt())
            put("p_brand", car.brand)
            put("p_model", car.model)
            put("p_transmission", car.transmission)
            put("p_mileage", car.mileage.toLong())
            put("p_description", car.description)
        })
    }

    suspend fun publishCar(draftId: String, photoPaths: List<String>) = withContext(Dispatchers.IO) {
        val ownerId = checkNotNull(client.auth.currentUserOrNull()).id
        val draftRecord = client.from("drivenext_car_drafts").select {
            filter { eq("id", draftId) }
        }.decodeSingle<JsonObject>()
        if (draftRecord["car_id"]?.jsonPrimitive?.contentOrNull != null) return@withContext
        val photoBucket = client.storage.from("drivenext-cars")
        photoPaths.forEachIndexed { photoIndex, localPath ->
            val storagePath = "$ownerId/$draftId/$photoIndex.jpg"
            photoBucket.upload(storagePath, File(localPath).readBytes()) {
                upsert = true
                contentType = ContentType.Image.JPEG
            }
        }
        client.postgrest.rpc("drivenext_publish_car", buildJsonObject {
            put("p_id", draftId)
            put("p_count", photoPaths.size)
        })
        Unit
    }
}
