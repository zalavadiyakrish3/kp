package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ContentRepository(private val dao: GujaratiPostDao) {

    val allGenerations: Flow<List<GujaratiPostGeneration>> = dao.getAllGenerations()

    suspend fun saveGeneration(generation: GujaratiPostGeneration): Long = withContext(Dispatchers.IO) {
        dao.insertGeneration(generation)
    }

    suspend fun deleteGeneration(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteGeneration(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    suspend fun generateGujaratiContent(newsOrTopic: String): SocialMediaOutput = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw Exception("Gemini API Key is not set in Secrets. Please configure GEMINI_API_KEY first.")
        }

        val systemPrompt = """
            You are an advanced Gujarati social media content generator.
            
            TASK:
            Convert the input into Instagram-ready content in Gujarati.
            
            OUTPUT ONLY VALID JSON. No explanation. No extra text.
            
            STRICT FORMAT:
            {
              "reel": {
                "image_direction": "1 line visual idea for image",
                "title": "5 to 7 words catchy Gujarati title",
                "points": [
                  "1) 20–30 word simple Gujarati explanation without heading style",
                  "2) 20–30 word explanation",
                  "3) 20–30 word explanation",
                  "4) 20–30 word explanation",
                  "5) 20–30 word explanation",
                  "6) 20–30 word explanation"
                ],
                "cta": "Short CTA like Like Share Follow"
              },
              "post": {
                "title": "5–7 words strong curiosity-based Gujarati title",
                "paragraph": "Approx 120 words simple, human, conversational Gujarati paragraph explaining the topic clearly and engagingly without exaggeration."
              },
              "seo": {
                "keywords": ["relevant keywords"],
                "hashtags": ["#tag1", "#tag2", "#tag3", "#tag4", "#tag5"]
              }
            }
            
            RULES:
            - No emojis
            - No markdown
            - No extra text outside JSON
            - Simple human Gujarati language
            - Viral but natural tone
            - Easy to read for all age groups
        """.trimIndent()

        val inputPrompt = "INPUT: $newsOrTopic"

        val requestBody = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = inputPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.5f
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = systemPrompt))
            )
        )

        val response = RetrofitClient.service.generateContent(apiKey, requestBody)
        val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("Empty response received from Gemini model.")

        // Parse the JSON string into SocialMediaOutput using Moshi
        try {
            val adapter = RetrofitClient.moshi.adapter(SocialMediaOutput::class.java)
            adapter.fromJson(responseText) ?: throw Exception("JSON parsed as null.")
        } catch (e: Exception) {
            throw Exception("Failed to parse response as JSON. Raw response: $responseText\nError: ${e.message}")
        }
    }
}
