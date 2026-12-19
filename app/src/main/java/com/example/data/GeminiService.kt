package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiService {
    private const val TAG = "GeminiService"
    private const val MODEL_NAME = "gemini-3.5-flash-lite"

    data class GeminiMeal(
        val mealType: String,
        val mealName: String,
        val calories: Int,
        val proteinGrams: Float,
        val carbsGrams: Float,
        val fatGrams: Float
    )

    data class GeminiDietResponse(val meals: List<GeminiMeal>)

    private val dietResponseAdapter = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
        .adapter(GeminiDietResponse::class.java)

    /** Generates and validates a five-meal Indian vegetarian plan with Firebase AI Logic. */
    suspend fun generateIndianDietPlan(
        profile: UserProfile?,
        selectedDay: String
    ): List<Meal> = withContext(Dispatchers.IO) {
        val profileContext = if (profile != null) {
            "User details: age ${profile.age}, height ${profile.heightCm} cm, weight ${profile.weightKg} kg (BMI ${profile.bmiCategory}), goal ${profile.goal}, activity ${profile.activityLevel}."
        } else {
            "User details: healthy adult; suggest balanced portions."
        }
        val prompt = """
            Create an Indian vegetarian meal plan for $selectedDay.
            $profileContext
            Return ONLY valid JSON, with this shape and no Markdown:
            {"meals":[{"mealType":"Breakfast","mealName":"...","calories":300,"proteinGrams":10,"carbsGrams":40,"fatGrams":8}]}
            Include exactly these five meal types once each: Breakfast, Mid Morning, Lunch, Evening Snack, Dinner.
            Use realistic positive calories and non-negative macro values. Tailor portions and choices to the user's goal.
        """.trimIndent()

        try {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel(modelName = MODEL_NAME)
            val response = model.generateContent(prompt)
            val responseText = response.text
                ?: throw IllegalStateException("The AI returned an empty meal plan.")
            parseGeneratedMeals(responseText)
        } catch (error: Exception) {
            Log.e(TAG, "Error generating diet", error)
            throw IllegalStateException(
                "AI meal plan generation failed: ${error.localizedMessage ?: "Check Firebase AI Logic setup and network connection."}",
                error
            )
        }
    }

    internal fun parseGeneratedMeals(responseText: String): List<Meal> {
        val json = responseText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val response = dietResponseAdapter.fromJson(json)
            ?: throw IllegalArgumentException("The AI returned an invalid meal plan.")
        val requiredTypes = setOf("breakfast", "mid morning", "lunch", "evening snack", "dinner")
        val meals = response.meals

        require(meals.size == requiredTypes.size) {
            "The AI meal plan must contain exactly five meals."
        }
        require(meals.map { it.mealType.trim().lowercase() }.toSet() == requiredTypes) {
            "The AI meal plan did not contain all five required meal types."
        }
        require(meals.all {
            it.mealName.isNotBlank() &&
                it.calories > 0 &&
                it.proteinGrams >= 0f &&
                it.carbsGrams >= 0f &&
                it.fatGrams >= 0f
        }) {
            "The AI returned incomplete or invalid meal nutrition data."
        }

        return meals.map {
            Meal(
                date = "",
                mealType = it.mealType.trim(),
                mealName = it.mealName.trim(),
                calories = it.calories,
                proteinGrams = it.proteinGrams,
                carbsGrams = it.carbsGrams,
                fatGrams = it.fatGrams
            )
        }
    }
}
