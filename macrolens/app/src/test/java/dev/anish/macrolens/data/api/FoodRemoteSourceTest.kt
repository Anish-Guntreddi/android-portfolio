package dev.anish.macrolens.data.api

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FoodRemoteSourceTest {

    private val gson = Gson()

    private val nutellaJson = """
        {
          "status": 1,
          "product": {
            "product_name": "Nutella",
            "brands": "Ferrero",
            "serving_quantity": 15.0,
            "nutriments": {
              "energy-kcal_100g": 539.0,
              "proteins_100g": 6.3,
              "carbohydrates_100g": 57.5,
              "fat_100g": 30.9
            }
          }
        }
    """.trimIndent()

    @Test
    fun parseNutella_status1_returnsFood() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(1, response.status)
        assertNotNull(response.product)
    }

    @Test
    fun parseNutella_productName() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals("Nutella", response.product?.productName)
    }

    @Test
    fun parseNutella_brand() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals("Ferrero", response.product?.brands)
    }

    @Test
    fun parseNutella_servingQuantity() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(15.0, response.product?.servingQuantity ?: 0.0, 0.001)
    }

    @Test
    fun parseNutella_kcal100g() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(539.0, response.product?.nutriments?.energyKcal100g ?: 0.0, 0.001)
    }

    @Test
    fun parseNutella_proteins100g() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(6.3, response.product?.nutriments?.proteins100g ?: 0.0, 0.001)
    }

    @Test
    fun parseNutella_carbs100g() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(57.5, response.product?.nutriments?.carbohydrates100g ?: 0.0, 0.001)
    }

    @Test
    fun parseNutella_fat100g() {
        val response = gson.fromJson(nutellaJson, ProductResponse::class.java)
        assertEquals(30.9, response.product?.nutriments?.fat100g ?: 0.0, 0.001)
    }

    @Test
    fun parseStatus0_returnsStatus0() {
        val json = """{"status": 0, "product": null}"""
        val response = gson.fromJson(json, ProductResponse::class.java)
        assertEquals(0, response.status)
    }

    @Test
    fun parseMissingProductName_productNameNull() {
        val json = """
            {
              "status": 1,
              "product": {
                "brands": "Ferrero",
                "nutriments": {
                  "energy-kcal_100g": 539.0,
                  "proteins_100g": 6.3,
                  "carbohydrates_100g": 57.5,
                  "fat_100g": 30.9
                }
              }
            }
        """.trimIndent()
        val response = gson.fromJson(json, ProductResponse::class.java)
        assertNull(response.product?.productName)
    }
}
