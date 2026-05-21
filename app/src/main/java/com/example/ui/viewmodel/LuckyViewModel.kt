package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.Affirmation
import com.example.data.database.AppDatabase
import com.example.data.repository.AffirmationRepository
import com.example.data.utils.AffirmationTemplates
import com.example.receiver.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LuckyViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AffirmationRepository(db.affirmationDao())

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _todayAffirmation = MutableStateFlow<Affirmation?>(null)
    val todayAffirmation: StateFlow<Affirmation?> = _todayAffirmation.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(false)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _notifHour = MutableStateFlow(8)
    val notifHour: StateFlow<Int> = _notifHour.asStateFlow()

    private val _notifMinute = MutableStateFlow(0)
    val notifMinute: StateFlow<Int> = _notifMinute.asStateFlow()

    val history: StateFlow<List<Affirmation>> = repository.allAffirmations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favorites: StateFlow<List<Affirmation>> = repository.favoriteAffirmations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        loadSchedulerSettings()
        loadOrCreateTodayAffirmation()
    }

    private fun loadSchedulerSettings() {
        val prefs = getApplication<Application>().getSharedPreferences("lucky_presets", Context.MODE_PRIVATE)
        _notificationsEnabled.value = prefs.getBoolean("notifications_enabled", false)
        _notifHour.value = prefs.getInt("notif_hour", 8)
        _notifMinute.value = prefs.getInt("notif_minute", 0)
    }

    fun updateNotificationSchedule(enabled: Boolean, hour: Int, minute: Int) {
        val context = getApplication<Application>()
        if (enabled) {
            AlarmScheduler.scheduleDailyNotification(context, hour, minute)
        } else {
            AlarmScheduler.cancelDailyNotification(context)
        }
        _notificationsEnabled.value = enabled
        _notifHour.value = hour
        _notifMinute.value = minute
    }

    fun isGeminiApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotEmpty() && key != "MY_GEMINI_API_KEY" && !key.startsWith("placeholder", ignoreCase = true)
    }

    fun loadOrCreateTodayAffirmation() {
        viewModelScope.launch {
            val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val existing = repository.getAffirmationForDate(todayString)
            if (existing != null) {
                _todayAffirmation.value = existing
            } else {
                generateTodayAffirmation(todayString, forced = false)
            }
        }
    }

    fun forceGenerateNewTodayAffirmation() {
        val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        generateTodayAffirmation(todayString, forced = true)
    }

    private fun generateTodayAffirmation(dateString: String, forced: Boolean) {
        viewModelScope.launch {
            _isGenerating.value = true
            _errorMessage.value = null
            
            try {
                if (isGeminiApiKeyConfigured()) {
                    val prompt = """
                        Generate a daily blessing package for $dateString near morning sunrise.
                        Create a highly personalized package containing:
                        1. An inspiring positive daily mental affirmation (under 120 chars).
                        2. An integer percentage of daily luck alignment (from 50 to 100).
                        3. A bright, descriptive lucky morning color.
                        4. A single-digit lucky number (1 to 9).
                        5. A favorable lucky hour of the day (e.g. 09:15 AM).
                        6. A warm, heartwarming lucky greeting or morning wish (under 150 chars) that brings smiles.
                    """.trimIndent()

                    val sysInstructionText = """
                        You are "Aura", a warm morning guide. You MUST respond with a single, valid JSON object containing exactly these fields in lowecase/camelCase format:
                        {
                          "text": "positive affirmation here",
                          "luckPercent": 88,
                          "luckyColor": "Golden Apricot",
                          "luckyNumber": 7,
                          "luckyHour": "08:45 AM",
                          "luckyWish": "A warm sunrise wish that wishes the user absolute luck, success, and happy moments."
                        }
                        Do NOT include any markdown code blocks, backticks, or any leading/trailing text. Return ONLY raw valid JSON.
                    """.trimIndent()

                    val response = withContext(Dispatchers.IO) {
                        try {
                            val request = GenerateContentRequest(
                                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                                generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.85),
                                systemInstruction = Content(parts = listOf(Part(text = sysInstructionText)))
                            )
                            RetrofitClient.apiService.generateContent(BuildConfig.GEMINI_API_KEY, request)
                        } catch (e: Exception) {
                            Log.e("LuckyViewModel", "Gemini call failed", e)
                            null
                        }
                    }

                    val jsonText = response?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (!jsonText.isNullOrEmpty()) {
                        val parsed = parseGeminiResponse(jsonText)
                        if (parsed != null) {
                            val newEntry = Affirmation(
                                text = parsed.text,
                                dateString = dateString,
                                luckPercent = parsed.luckPercent,
                                luckyColor = parsed.luckyColor,
                                luckyNumber = parsed.luckyNumber,
                                luckyHour = parsed.luckyHour,
                                luckyWish = parsed.luckyWish
                            )
                            val insertedId = repository.insertAffirmation(newEntry)
                            _todayAffirmation.value = newEntry.copy(id = insertedId)
                            _isGenerating.value = false
                            return@launch
                        }
                    }
                }
                
                // Fallback / Prototyping path when Key is not configured or network fails
                Log.d("LuckyViewModel", "Using template fallback for daily blessing")
                val fallback = AffirmationTemplates.getRandomAffirmation(dateString)
                val insertedId = repository.insertAffirmation(fallback)
                _todayAffirmation.value = fallback.copy(id = insertedId)
                
                if (!isGeminiApiKeyConfigured()) {
                    _errorMessage.value = "Demo Mode: Utilizing curated local library. Configure Gemini API Key in the UI Secrets Panel to awaken cosmic neural forecasts!"
                }
            } catch (e: Exception) {
                Log.e("LuckyViewModel", "Generation failed", e)
                _errorMessage.value = "Unable to reach cosmic alignments. Delivering native morning blessing instead!"
                val fallback = AffirmationTemplates.getRandomAffirmation(dateString)
                val insertedId = repository.insertAffirmation(fallback)
                _todayAffirmation.value = fallback.copy(id = insertedId)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun parseGeminiResponse(rawJson: String): com.example.data.api.GeminiJsonResponse? {
        return try {
            // Clean up if the model wrapped it in markdown code blocks despite strict system prompt
            var cleaned = rawJson.trim()
            if (cleaned.startsWith("```json")) {
                cleaned = cleaned.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (cleaned.startsWith("```")) {
                cleaned = cleaned.substringAfter("```").substringBeforeLast("```").trim()
            }
            RetrofitClient.responseMoshiAdapter.fromJson(cleaned)
        } catch (e: Exception) {
            Log.e("LuckyViewModel", "Parsing JSON response failed: $rawJson", e)
            null
        }
    }

    fun toggleFavorite(affirmation: Affirmation) {
        viewModelScope.launch {
            val updated = affirmation.copy(isFavorite = !affirmation.isFavorite)
            repository.updateAffirmation(updated)
            if (_todayAffirmation.value?.dateString == affirmation.dateString) {
                _todayAffirmation.value = updated
            }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteAffirmation(id)
        }
    }
}
