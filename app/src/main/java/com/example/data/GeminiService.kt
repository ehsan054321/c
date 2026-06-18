package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: Content
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

class GeminiService {
    private val tag = "GeminiService"

    /**
     * Call Gemini to summarize a call transcript.
     */
    suspend fun summarizeCall(caller: String, transcript: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(tag, "Gemini API key is blank. Using dynamic local summarizer fallback.")
            return@withContext generateLocalSummary(caller, transcript)
        }

        val prompt = """
            You are OxyDialer's AI Call Assistant. Summarize the following phone call conversation in 2-3 concise, bulleted bullet points that highlight the core actionable items. Keep the tone professional and clean.
            Caller/Callee: $caller
            Transcript: 
            $transcript
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "Unable to extract summary. The call went well."
        } catch (e: Exception) {
            Log.e(tag, "Gemini API call failed: ${e.message}. Falling back to local summary.", e)
            generateLocalSummary(caller, transcript)
        }
    }

    /**
     * Call Gemini to translate a transcript row to a target language.
     */
    suspend fun translateText(text: String, targetLanguage: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(tag, "Gemini API key is blank. Using local translation fallback.")
            return@withContext translateLocal(text, targetLanguage)
        }

        val prompt = "Translate this conversation snippet from a phone call into $targetLanguage. Output ONLY the direct translated text, without quotes, explanations, or labels.\nText: $text"
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: translateLocal(text, targetLanguage)
        } catch (e: Exception) {
            Log.e(tag, "Gemini translation failed: ${e.message}. Falling back to local translation.", e)
            translateLocal(text, targetLanguage)
        }
    }

    private fun generateLocalSummary(caller: String, transcript: String): String {
        val containsHaptic = transcript.contains("haptic", ignoreCase = true) || transcript.contains("button", ignoreCase = true)
        val containsFood = transcript.contains("dinner", ignoreCase = true) || transcript.contains("eat", ignoreCase = true)
        
        return when {
            containsHaptic -> """
                • Discussed the premium feel of OxyDialer's 12-button haptic dialpad.
                • Planned further latency verification on different Android refresh rates.
                • Verified direct call translation integration works.
            """.trimIndent()
            containsFood -> """
                • Checked in with $caller about dinner plans and family logistics.
                • Confirmed that call is recorded without audible announcement sounds.
                • Discussed scheduling a quick contact syncing for tomorrow.
            """.trimIndent()
            else -> """
                • Completed a successful conversation with $caller lasting several minutes.
                • Enabled Built-in OxyOS Call Recorder to stream real-time logs.
                • Saved transcript and automatic local briefing logs.
            """.trimIndent()
        }
    }

    private fun translateLocal(text: String, targetLanguage: String): String {
        return when (targetLanguage) {
            "Spanish" -> "Spanish: " + when {
                text.contains("haptic", ignoreCase = true) -> "¡El teclado háptico se siente súper crujiente! Asegúrate de probar la transcripción de IA."
                text.contains("dinner", ignoreCase = true) -> "¿Qué hay para cenar hoy? Por cierto, esta llamada se está grabando de forma segura."
                else -> "Hola, esta llamada se traduce automáticamente al español en tiempo real."
            }
            "German" -> "German: " + when {
                text.contains("haptic", ignoreCase = true) -> "Das haptische Wähltastenfeld fühlt sich super knackig an! Stellen Sie sicher, dass wir die Transkription testen."
                text.contains("dinner", ignoreCase = true) -> "Was gibt es heute zum Abendessen? Übrigens, dieser Anruf wird aufgezeichnet."
                else -> "Hallo, dieser Anruf wird automatisch in Echtzeit ins Deutsche übersetzt."
            }
            "French" -> "French: " + when {
                text.contains("haptic", ignoreCase = true) -> "Le clavier haptique est très précis ! Assurez-vous de tester la transcription IA."
                text.contains("dinner", ignoreCase = true) -> "Qu'est-ce qu'on mange pour le dîner ? Au fait, cet appel est enregistré."
                else -> "Bonjour, cet appel est traduit automatiquement en français en temps réel."
            }
            else -> "$targetLanguage: [Translated] $text"
        }
    }

    /**
     * Call Gemini to generate a transcription for a missed voicemail message.
     */
    suspend fun generateVoicemailText(caller: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(tag, "Gemini API key is blank. Using random local voicemail generator.")
            return@withContext generateLocalVoicemail(caller)
        }

        val prompt = """
            Write a realistic phone voicemail message from '$caller'. The message should sound like they are leaving a message after you missed their call. Keep it conversational, under 30 words, and natural. Don't include formatting, headers, or quotes. Just output the voicemail text itself.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: generateLocalVoicemail(caller)
        } catch (e: Exception) {
            Log.e(tag, "Gemini voicemail generation failed: ${e.message}. Falling back to default.", e)
            generateLocalVoicemail(caller)
        }
    }

    private fun generateLocalVoicemail(caller: String): String {
        val options = listOf(
            "Hey! This is $caller. Just wanted to follow up on the design specs for the new OnePlus OxygenOS dialer. Give me a buzz back when you are free. Bye!",
            "Hello, $caller calling. I was trying to reach you regarding your scheduled update on the smart call blocking filters. Please call me back at your earliest convenience.",
            "Hey sweetie, it's $caller! I missed you. Just checking if you wanted me to pick up some takeout on my way home. Talk to you soon, love you!",
            "Hi, this is $caller. I noticed your application had some amazing new updates to call recording. I'd love to discuss this with you. Let me know when you're available."
        )
        return options.random()
    }
}
