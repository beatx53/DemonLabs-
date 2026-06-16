package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.JarvisDatabase
import com.example.data.database.MemoryNote
import com.example.data.database.ScheduledTask
import com.example.data.network.GeminiClient
import com.example.data.preference.JarvisPreferences
import com.example.data.receiver.JarvisAlarmScheduler
import com.example.data.calendar.CalendarEvent
import com.example.data.calendar.CalendarProviderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.*

enum class AssistantState {
    IDLE, LISTENING, PROCESSING, SPEAKING
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "JarvisViewModel"
    private val database = JarvisDatabase.getDatabase(application)
    private val prefs = JarvisPreferences(application)

    // Expose flows from Database
    val memoryNotes: StateFlow<List<MemoryNote>> = database.dao.getAllMemoryNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledTasks: StateFlow<List<ScheduledTask>> = database.dao.getAllScheduledTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Assistant Visual and Speaking state
    private val _assistantState = MutableStateFlow(AssistantState.IDLE)
    val assistantState: StateFlow<AssistantState> = _assistantState.asStateFlow()

    private val _assistantResponseText = MutableStateFlow("Awake and scanning... Online.")
    val assistantResponseText: StateFlow<String> = _assistantResponseText.asStateFlow()

    // Preferences and Onboarding Profile details
    private val _onboardingCompleted = MutableStateFlow(prefs.onboardingCompleted)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    // Form Temporary values
    val formName = MutableStateFlow(prefs.userName)
    val formAge = MutableStateFlow(prefs.userAge)
    val formOccupation = MutableStateFlow(prefs.userOccupation)
    val formCountry = MutableStateFlow(prefs.userCountry)
    val formScreenTime = MutableStateFlow(prefs.dailyScreenTime)

    // Settings Values
    private val _userName = MutableStateFlow(prefs.userName)
    val userName = _userName.asStateFlow()

    private val _assistantNickname = MutableStateFlow(prefs.assistantNickname)
    val assistantNickname = _assistantNickname.asStateFlow()

    private val _language = MutableStateFlow(prefs.language)
    val language = _language.asStateFlow()

    private val _speechRate = MutableStateFlow(prefs.speechRate)
    val speechRate = _speechRate.asStateFlow()

    private val _speechPitch = MutableStateFlow(prefs.speechPitch)
    val speechPitch = _speechPitch.asStateFlow()

    // Alarm settings
    private val _alarmHour = MutableStateFlow(prefs.alarmHour)
    val alarmHour = _alarmHour.asStateFlow()

    private val _alarmMinute = MutableStateFlow(prefs.alarmMinute)
    val alarmMinute = _alarmMinute.asStateFlow()

    private val _alarmActive = MutableStateFlow(prefs.alarmActive)
    val alarmActive = _alarmActive.asStateFlow()

    // Loaded calendar events
    private val _calendarEvents = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val calendarEvents = _calendarEvents.asStateFlow()

    // Multi-Language Quotes
    private val motivationalQuotesEN = listOf(
        "The best way to predict the future is to invent it.",
        "Today is a fresh opportunity to build masterpiece systems.",
        "Your potential is limit-less, Shenol. Maintain structural focus.",
        "Focus on system execution, let J.A.R.V.I.S. manage the noise."
    )

    private val motivationalQuotesSI = listOf(
        "අද දිනය ඔබේ අනාගතය වෙනුවෙන් හොඳම ආරම්භයක් කරගන්න.",
        "කැපවීමෙන් කටයුතු කරන්න, සාර්ථකත්වය ඔබ කරා පැමිණෙනු ඇත.",
        "සෑම බාධකයක්ම නව අවස්ථාවක ඇරඹුමකි.",
        "ඔබේ උපරිමය අද දවසේ ලබාදෙන්න."
    )

    private val motivationalQuotesTA = listOf(
        "இன்றைய நாள் உங்கள் எதிர்காலத்திற்கான சிறந்த தொடக்கமாக அமையட்டும்.",
        "முயற்சி திருவினையாக்கும், விடாமுயற்சி வெற்றியைத் தரும்.",
        "ஒவ்வொரு தடையையும் ஒரு புதிய வாய்ப்பாக மாற்றுங்கள்.",
        "இன்று உங்கள் சிறந்த பங்களிப்பை வழங்குங்கள்."
    )

    // Trigger Speech flow
    private val _speechTriggerFlow = MutableStateFlow<String?>(null)
    val speechTriggerFlow = _speechTriggerFlow.asStateFlow()

    init {
        loadCalendarEvents()
    }

    fun setAssistantState(state: AssistantState) {
        _assistantState.value = state
    }

    fun clearSpeechTrigger() {
        _speechTriggerFlow.value = null
    }

    fun requestSpeech(text: String) {
        _speechTriggerFlow.value = text
        _assistantResponseText.value = text
    }

    fun loadCalendarEvents() {
        viewModelScope.launch {
            _calendarEvents.value = CalendarProviderHelper.getTodayCalendarEvents(getApplication())
        }
    }

    // Onboarding setup complete
    fun completeOnboarding() {
        prefs.userName = formName.value
        prefs.userAge = formAge.value
        prefs.userOccupation = formOccupation.value
        prefs.userCountry = formCountry.value
        prefs.dailyScreenTime = formScreenTime.value
        prefs.onboardingCompleted = true
        
        _userName.value = formName.value
        _onboardingCompleted.value = true

        requestJarvisGreeting()
    }

    fun updateProfile(name: String, age: String, job: String, country: String, screenTime: Float) {
        prefs.userName = name
        prefs.userAge = age
        prefs.userOccupation = job
        prefs.userCountry = country
        prefs.dailyScreenTime = screenTime
        
        _userName.value = name
        formName.value = name
        formAge.value = age
        formOccupation.value = job
        formCountry.value = country
        formScreenTime.value = screenTime

        requestSpeech("Understood, Master ${_userName.value}. Your profile matrix has been updated.")
    }

    fun updateSettings(nickname: String, lang: String, rate: Float, pitch: Float) {
        prefs.assistantNickname = nickname
        prefs.language = lang
        prefs.speechRate = rate
        prefs.speechPitch = pitch
        
        _assistantNickname.value = nickname
        _language.value = lang
        _speechRate.value = rate
        _speechPitch.value = pitch

        requestSpeech("${_assistantNickname.value} configured to maximum optimal parameters. Testing speech speed and pitch matrix.")
    }

    // Set alarm
    fun setMorningAlarm(hour: Int, minute: Int, active: Boolean) {
        prefs.alarmHour = hour
        prefs.alarmMinute = minute
        prefs.alarmActive = active
        _alarmHour.value = hour
        _alarmMinute.value = minute
        _alarmActive.value = active

        if (active) {
            JarvisAlarmScheduler.scheduleMorningAlarm(getApplication(), hour, minute)
            val timeString = String.format("%02d:%02d", hour, minute)
            requestSpeech("System Alarm configured for $timeString. It is fully armed, Master ${_userName.value}.")
        } else {
            JarvisAlarmScheduler.cancelMorningAlarm(getApplication())
            requestSpeech("Morning Alarm systems fully offline. Standing by.")
        }
    }

    // Autonomous Morning Briefing Triggered
    fun handleMorningAlarmTriggered() {
        viewModelScope.launch {
            _assistantState.value = AssistantState.PROCESSING
            _assistantResponseText.value = "Calibrating systems... Morning schedule brief ready."
            
            val calendar = Calendar.getInstance()
            val dayName = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault())
            val dateStr = java.text.SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date())
            
            // Generate weather and quotes offline as safe fallback first
            val quote = getRandomMotivationalQuote(_language.value)
            val weather = "28 degrees Celsius, partially clear sky"
            
            // Real calendar meetings
            val meetings = CalendarProviderHelper.getTodayCalendarEvents(getApplication())
            val meetingText = if (meetings.isNotEmpty()) {
                "Today you have ${meetings.size} items scheduled. Specifically: " +
                meetings.joinToString(", ") { "${it.title} at ${it.formattedTime}" }
            } else {
                "Your schedule matrix currently shows zero meetings. It is a clean slate."
            }

            val greetingTemplate = when (_language.value) {
                "SI" -> "සුභ උදෑසනක් ${_userName.value}. මම ${_assistantNickname.value}. අද දවස $dayName. දිනය $dateStr. කාලගුණය සෙල්සියස් අංශක 28ක් පමණ වෙනවා. ඔබගේ අද වැඩසටහන්: $meetingText. අද දවසේ සිතුවිල්ල: $quote."
                "TA" -> "காலை வணக்கம் ${_userName.value}. நான் ${_assistantNickname.value}. இன்று $dayName, $dateStr. வானிலை 28 டிகிரி செல்சியஸ். உங்களின் இன்றைய நிகழ்வுகள்: $meetingText. இன்றைய சிந்தனை: $quote."
                else -> "Good morning, ${_userName.value}. I am ${_assistantNickname.value}, your synthetic assistant. Current time is 7:00 AM, $dayName, $dateStr. Outdoor climate parameters measure $weather. $meetingText. Live quote for matrix initialization is: $quote."
            }

            // Attempt online briefing rewrite via Gemini API
            val onlinePrompt = """
                Generate a futuristic, smooth J.A.R.V.I.S. style vocal morning greeting for the user.
                User Name: ${_userName.value}
                Assistant Nickname: ${_assistantNickname.value}
                Day: $dayName, Date: $dateStr
                Weather: $weather
                Meetings: $meetingText
                Motivational Quote: $quote
                Language selection: ${_language.value} (If SI, write in perfect Sinhala. If TA, write in Tamil. If EN, write in English)
                Return ONLY the text that J.A.R.V.I.S. should speak. Make it sound elegant, respectful, and slightly sci-fi.
            """.trimIndent()

            val speechText = GeminiClient.generateContent(onlinePrompt)
            val finalSpeech = if (speechText.startsWith("ERROR") || speechText.startsWith("API_KEY_ERROR")) {
                greetingTemplate
            } else {
                speechText
            }

            requestSpeech(finalSpeech)
        }
    }

    private fun getRandomMotivationalQuote(lang: String): String {
        return when (lang) {
            "SI" -> motivationalQuotesSI.random()
            "TA" -> motivationalQuotesTA.random()
            else -> motivationalQuotesEN.random()
        }
    }

    fun requestJarvisGreeting() {
        val greet = when (_language.value) {
            "SI" -> "ආයුබෝවන් ${_userName.value}. මම ${_assistantNickname.value}. පද්ධතිය ක්‍රියාත්මකයි."
            "TA" -> "வணக்கம் ${_userName.value}. நான் ${_assistantNickname.value}. கணினி தயார் நிலையில் உள்ளது."
            else -> "Acknowledge. J.A.R.V.I.S. online. System cores are stabilizing. Standby for voice commands, Master ${_userName.value}."
        }
        requestSpeech(greet)
    }

    // Process User Voice or Input text Command!
    fun processVoiceCommand(command: String) {
        if (command.isEmpty()) return
        Log.d(TAG, "Processing command: $command")
        
        viewModelScope.launch {
            _assistantState.value = AssistantState.PROCESSING
            _assistantResponseText.value = "Scanning command structure..."
            
            val parseResult = GeminiClient.parseCommand(command)
            Log.d(TAG, "Parse result: $parseResult")

            when (parseResult.intent) {
                "SAVE_MEM" -> {
                    // Store memo in Room DB
                    val memory = MemoryNote(
                        originalText = command,
                        keyKeyword = parseResult.subject.ifEmpty { "general" },
                        parsedInformation = parseResult.summary
                    )
                    database.dao.insertMemoryNote(memory)
                    
                    val speakResponse = when (_language.value) {
                        "SI" -> "තොරතුරු සුරැකුවා: ${parseResult.summary}."
                        "TA" -> "தகவல் சேமிக்கப்பட்டது: ${parseResult.summary}."
                        else -> "Archive updated, Master. I have committed that to memory cells: ${parseResult.summary}."
                    }
                    requestSpeech(speakResponse)
                }
                "GET_MEM" -> {
                    val savedMemos = database.dao.getMemoryNotesList()
                    
                    // Build local memories overview
                    val memoContext = if (savedMemos.isEmpty()) {
                        "No saved memories."
                    } else {
                        savedMemos.joinToString("; ") { "Summary: ${it.parsedInformation} regarding ${it.keyKeyword} at ${java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.timestamp))}" }
                    }

                    val answerPrompt = """
                        The user is asking a question about something they previously told you to remember.
                        User Question: "$command"
                        Your Saved Archive: $memoContext
                        Current User Language: ${_language.value} (Reply in SI if Sinhala, Tamil if TA, English if EN)
                        Assistant Nickname: ${_assistantNickname.value}
                        
                        Formulate a polite J.A.R.V.I.S. vocal reply recalling the requested fact. If the fact is not in the archive, state politely that the specific coordinate is empty. Keep the response brief, high contrast, and sci-fi.
                    """.trimIndent()

                    val response = GeminiClient.generateContent(answerPrompt)
                    val finalSpeech = if (response.startsWith("ERROR") || response.startsWith("API_KEY_ERROR")) {
                        // Manual search fallback
                        val matchingMemo = savedMemos.find { 
                            it.keyKeyword.lowercase().contains(parseResult.subject.lowercase()) || 
                            it.originalText.lowercase().contains(parseResult.subject.lowercase()) 
                        }
                        if (matchingMemo != null) {
                            "According to my local cores, you recorded: ${matchingMemo.parsedInformation}."
                        } else {
                            "Checking local records. No matching variables found in my database archive for ${parseResult.subject}."
                        }
                    } else {
                        response
                    }
                    
                    requestSpeech(finalSpeech)
                }
                "AUTO" -> {
                    // Create scheduled task
                    val relativeMinutes = if (parseResult.relativeMinutes <= 0) 1 else parseResult.relativeMinutes
                    val scheduledEpoch = System.currentTimeMillis() + (relativeMinutes * 60 * 1000)
                    
                    val task = ScheduledTask(
                        contactName = parseResult.recipientName.ifEmpty { "Contact" },
                        contactPhone = parseResult.recipientPhone.ifEmpty { "+94771234567" },
                        message = parseResult.messageText,
                        taskType = parseResult.automationType,
                        timeInMillis = scheduledEpoch
                    )
                    
                    val newId = database.dao.insertScheduledTask(task).toInt()
                    
                    // Schedule with AlarmManager
                    JarvisAlarmScheduler.scheduleAutomationTask(getApplication(), newId, scheduledEpoch)
                    
                    val speakResponse = when (_language.value) {
                        "SI" -> "${parseResult.automationType} ක්‍රියාව කාලසටහන් ගත කළා ${parseResult.recipientName} වෙත විනාඩි $relativeMinutes කින්."
                        "TA" -> "${parseResult.automationType} ஆட்டோமேஷன் ${parseResult.recipientName} பெற $relativeMinutes நிமிடங்களில் திட்டமிடப்பட்டது."
                        else -> "Subordinate task scheduled. Preparing a ${parseResult.automationType} automation module for ${parseResult.recipientName} in $relativeMinutes minutes. Intent payload holds ready."
                    }
                    
                    requestSpeech(speakResponse)
                }
                else -> { // CHAT
                    val chatPrompt = """
                        You are J.A.R.V.I.S., the ultimate futuristic personal assistant of Shenol.
                        Question/Command: "$command"
                        Current User Name: ${_userName.value}
                        Assistant Nickname: ${_assistantNickname.value}
                        Current Language: ${_language.value} (If SI, answer in Sinhala. If TA, Tamil. If EN, English)
                        Always talk in a helpful, high intelligence, cybernetic synthetic assistant manner.
                        Keep the reply short, under 25 words, as it will be spoken out loud.
                    """.trimIndent()

                    val response = GeminiClient.generateContent(chatPrompt)
                    val finalSpeech = if (response.startsWith("ERROR") || response.startsWith("API_KEY_ERROR")) {
                        "I hear you, Master ${_userName.value}. Synthesizing input offline... Core systems ready for instruction."
                    } else {
                        response
                    }
                    requestSpeech(finalSpeech)
                }
            }
        }
    }

    // Delete tasks or notes manually
    fun deleteMemory(id: Int) {
        viewModelScope.launch {
            database.dao.deleteMemoryNote(id)
            requestSpeech("Memory index cleared.")
        }
    }

    fun deleteScheduledTask(id: Int) {
        viewModelScope.launch {
            database.dao.deleteScheduledTask(id)
            requestSpeech("Automation protocol purged.")
        }
    }
}
