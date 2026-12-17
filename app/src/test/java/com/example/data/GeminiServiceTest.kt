package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GeminiServiceTest {
    @Test
    fun `parses a complete plan returned inside a JSON code fence`() {
        val response = """
            ```json
            {"meals":[
              {"mealType":"Breakfast","mealName":"Idli and sambar","calories":300,"proteinGrams":10,"carbsGrams":40,"fatGrams":8},
              {"mealType":"Mid Morning","mealName":"Guava","calories":100,"proteinGrams":2,"carbsGrams":20,"fatGrams":1},
              {"mealType":"Lunch","mealName":"Dal and roti","calories":500,"proteinGrams":20,"carbsGrams":65,"fatGrams":12},
              {"mealType":"Evening Snack","mealName":"Roasted chana","calories":150,"proteinGrams":8,"carbsGrams":20,"fatGrams":4},
              {"mealType":"Dinner","mealName":"Paneer and vegetables","calories":450,"proteinGrams":25,"carbsGrams":30,"fatGrams":18}
            ]}
            ```
        """.trimIndent()

        val meals = GeminiService.parseGeneratedMeals(response)

        assertEquals(5, meals.size)
        assertEquals("Breakfast", meals.first().mealType)
        assertEquals("Idli and sambar", meals.first().mealName)
    }

    @Test
    fun `rejects incomplete plans instead of presenting them as AI generated`() {
        val response = """{"meals":[
          {"mealType":"Breakfast","mealName":"Idli","calories":300,"proteinGrams":10,"carbsGrams":40,"fatGrams":8}
        ]}"""

        assertThrows(IllegalArgumentException::class.java) {
            GeminiService.parseGeneratedMeals(response)
        }
    }
}
