package com.example.data.remote

import com.example.data.local.FoodItemEntity
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OffSearchResponse(
    @Json(name = "products") val products: List<OffProduct>? = null
)

@JsonClass(generateAdapter = true)
data class OffProduct(
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "nutriments") val nutriments: OffNutriments? = null
)

@JsonClass(generateAdapter = true)
data class OffNutriments(
    @Json(name = "energy-kcal_100g") val kcal100g: Double? = null,
    @Json(name = "proteins_100g") val protein100g: Double? = null,
    @Json(name = "carbohydrates_100g") val carbs100g: Double? = null,
    @Json(name = "fat_100g") val fat100g: Double? = null,
    @Json(name = "fiber_100g") val fiber100g: Double? = null
)

interface OpenFoodFactsService {
    @GET("cgi/search.pl")
    suspend fun searchFoods(
        @Query("search_terms") query: String,
        @Query("search_simple") simple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 12
    ): OffSearchResponse
}

object OnlineFoodLookupClient {
    private val service: OpenFoodFactsService by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenFoodFactsService::class.java)
    }

    suspend fun search(query: String): Result<List<FoodItemEntity>> {
        if (query.isBlank()) return Result.success(emptyList())
        return try {
            val response = service.searchFoods(query = query.trim())
            val foods = response.products.orEmpty().mapNotNull { product ->
                val name = product.productName?.trim().orEmpty()
                val kcal = product.nutriments?.kcal100g ?: return@mapNotNull null
                if (name.isBlank() || kcal <= 0.0) return@mapNotNull null
                FoodItemEntity(
                    id = "off_${UUID.randomUUID().toString().take(12)}",
                    name = name,
                    category = "Online Lookup",
                    servingSize = 100.0,
                    servingUnit = "g",
                    calories = kcal,
                    proteinG = product.nutriments.protein100g ?: 0.0,
                    carbsG = product.nutriments.carbs100g ?: 0.0,
                    fatG = product.nutriments.fat100g ?: 0.0,
                    fiberG = product.nutriments.fiber100g ?: 0.0,
                    custom = false,
                    estimated = true
                )
            }
            Result.success(foods)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
