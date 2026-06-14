package dev.anish.macrolens.data.api

import dev.anish.macrolens.domain.Food
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FoodRemoteSource @Inject constructor(
    private val service: OpenFoodFactsService,
) {

    suspend fun fetch(barcode: String): Food? {
        return try {
            val response = service.getProduct(barcode)
            if (!response.isSuccessful) return null
            val body = response.body() ?: return null
            if (body.status != 1) return null
            val product = body.product ?: return null
            val name = product.productName?.takeIf { it.isNotBlank() } ?: return null
            val n = product.nutriments ?: return null
            Food(
                barcode          = barcode,
                name             = name,
                brand            = product.brands?.takeIf { it.isNotBlank() },
                kcalPer100g      = n.energyKcal100g ?: 0.0,
                proteinPer100g   = n.proteins100g ?: 0.0,
                carbsPer100g     = n.carbohydrates100g ?: 0.0,
                fatPer100g       = n.fat100g ?: 0.0,
                servingGrams     = product.servingQuantity,
            )
        } catch (e: IOException) {
            null
        } catch (e: HttpException) {
            null
        }
    }
}
