package com.example.ui

import android.app.Application
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val tag = "DialerViewModel"
    private val database = DialerDatabase.getDatabase(application)
    private val repository = DialerRepository(database.dialerDao())
    private val geminiService = GeminiService()

    // UI state flows
    val allContacts: StateFlow<List<Contact>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteContacts: StateFlow<List<Contact>> = repository.favoriteContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCallLogs: StateFlow<List<CallLogEntity>> = repository.allCallLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGroups: StateFlow<List<ContactGroup>> = repository.allGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCrossRefs: StateFlow<List<ContactGroupCrossRef>> = repository.allCrossRefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Navigation/View States
    private val _selectedTab = MutableStateFlow("Keypad") // Keypad, Recents, Contacts, Favorites
    val selectedTab: StateFlow<String> = _selectedTab.asStateFlow()

    private val _dialInput = MutableStateFlow("") // Up to 12 digit input
    val dialInput: StateFlow<String> = _dialInput.asStateFlow()

    // Smart T9 filtered contacts
    val t9FilteredContacts: StateFlow<List<Contact>> = combine(allContacts, _dialInput) { contacts, query ->
        if (query.isEmpty()) {
            emptyList()
        } else {
            contacts.filter { contact ->
                contact.phoneNumber.replace(Regex("[^0-9+]"), "").contains(query) ||
                        nameMatchesT9(contact.name, query)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Call States
    private val _isCallActive = MutableStateFlow(false)
    val isCallActive: StateFlow<Boolean> = _isCallActive.asStateFlow()

    private val _activeCallNumber = MutableStateFlow("")
    val activeCallNumber: StateFlow<String> = _activeCallNumber.asStateFlow()

    private val _activeCallName = MutableStateFlow<String?>(null)
    val activeCallName: StateFlow<String?> = _activeCallName.asStateFlow()

    private val _isConferenceCall = MutableStateFlow(false)
    val isConferenceCall: StateFlow<Boolean> = _isConferenceCall.asStateFlow()

    private val _conferenceParticipants = MutableStateFlow<List<Pair<String, String>>>(emptyList()) // Name to Status
    val conferenceParticipants: StateFlow<List<Pair<String, String>>> = _conferenceParticipants.asStateFlow()

    private val _activeCallType = MutableStateFlow("OUTGOING") // OUTGOING, INCOMING
    val activeCallType: StateFlow<String> = _activeCallType.asStateFlow()

    private val _isCallRecording = MutableStateFlow(false)
    val isCallRecording: StateFlow<Boolean> = _isCallRecording.asStateFlow()

    private val _isCallMuted = MutableStateFlow(false)
    val isCallMuted: StateFlow<Boolean> = _isCallMuted.asStateFlow()

    private val _isCallSpeaker = MutableStateFlow(false)
    val isCallSpeaker: StateFlow<Boolean> = _isCallSpeaker.asStateFlow()

    private val _callDuration = MutableStateFlow(0L) // Seconds
    val callDuration: StateFlow<Long> = _callDuration.asStateFlow()

    private val _isAITranslationEnabled = MutableStateFlow(false)
    val isAITranslationEnabled: StateFlow<Boolean> = _isAITranslationEnabled.asStateFlow()

    private val _translationLanguage = MutableStateFlow("Spanish") // Spanish, German, French
    val translationLanguage: StateFlow<String> = _translationLanguage.asStateFlow()

    // Real-time conversation scripts
    private val _liveTranscript = MutableStateFlow<List<Pair<String, String>>>(emptyList()) // Speaker to Text
    val liveTranscript: StateFlow<List<Pair<String, String>>> = _liveTranscript.asStateFlow()

    private val _liveSubtitles = MutableStateFlow<String?>(null) // Real-time translated subtitle line
    val liveSubtitles: StateFlow<String?> = _liveSubtitles.asStateFlow()

    // Selected Contact Details View Modal
    private val _selectedContact = MutableStateFlow<Contact?>(null)
    val selectedContact: StateFlow<Contact?> = _selectedContact.asStateFlow()

    // Selected Call Log details View Modal
    private val _selectedCallLog = MutableStateFlow<CallLogEntity?>(null)
    val selectedCallLog: StateFlow<CallLogEntity?> = _selectedCallLog.asStateFlow()

    // Blocked numbers configuration list
    val allBlockedNumbers: StateFlow<List<BlockedNumber>> = repository.allBlockedNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Voicemails configuration list
    val allVoicemails: StateFlow<List<Voicemail>> = repository.allVoicemails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _blockUnknownNumbers = MutableStateFlow(false)
    val blockUnknownNumbers: StateFlow<Boolean> = _blockUnknownNumbers.asStateFlow()

    // Transient call blocking notifications
    private val _blockedCallNotification = MutableStateFlow<String?>(null)
    val blockedCallNotification: StateFlow<String?> = _blockedCallNotification.asStateFlow()

    // Vibrator for ColorOS/OxygenOS premium tight haptics
    private val vibrator = application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    var callTimerJob: Job? = null
    var transcriptJob: Job? = null

    init {
        // Run database prepopulate
        viewModelScope.launch {
            repository.prepopulateDatabaseIfEmpty()
        }
    }

    fun selectTab(tab: String) {
        _selectedTab.value = tab
    }

    fun selectContact(contact: Contact?) {
        _selectedContact.value = contact
    }

    fun selectCallLog(callLog: CallLogEntity?) {
        _selectedCallLog.value = callLog
    }

    // --- Dialpad and Haptics ---
    fun appendDialDigit(digit: Char) {
        triggerDialHaptic()
        _dialInput.value = _dialInput.value + digit
        // If we type, make sure Keypad tab is active so we see the matching T9 results immediately
        if (_selectedTab.value != "Keypad") {
            _selectedTab.value = "Keypad"
        }
    }

    fun deleteDialDigit() {
        triggerDialHaptic()
        val current = _dialInput.value
        if (current.isNotEmpty()) {
            _dialInput.value = current.dropLast(1)
        }
    }

    fun clearDialInput() {
        triggerDialHaptic()
        _dialInput.value = ""
    }

    private fun triggerDialHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Low latency click feedback for OnePlus feel
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(12)
            }
        } catch (e: Exception) {
            // Ignore haptic failures (e.g. permission or device lacks vib)
        }
    }

    fun triggerSoftHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(6)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    // --- Contact CRUD ---
    fun createContact(name: String, phone: String, email: String?, company: String?, notes: String?, isFavorite: Boolean) {
        viewModelScope.launch {
            val randomColors = listOf("#0C7DFA", "#00A36C", "#E0115F", "#8A2BE2", "#708090", "#FF5F1F", "#FF2E93", "#00CCD6")
            val color = randomColors.random()
            val newContact = Contact(
                name = name,
                phoneNumber = phone,
                email = email,
                company = company,
                notes = notes,
                isFavorite = isFavorite,
                profileColorHex = color
            )
            repository.insertContact(newContact)
        }
    }

    fun updateContact(contact: Contact) {
        viewModelScope.launch {
            repository.updateContact(contact)
            if (_selectedContact.value?.id == contact.id) {
                _selectedContact.value = contact
            }
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            if (_selectedContact.value?.id == contact.id) {
                _selectedContact.value = null
            }
        }
    }

    fun toggleContactFavorite(contact: Contact) {
        viewModelScope.launch {
            val updated = contact.copy(isFavorite = !contact.isFavorite)
            repository.updateContact(updated)
            if (_selectedContact.value?.id == contact.id) {
                _selectedContact.value = updated
            }
        }
    }

    // --- Contact Group CRUD Operations ---
    fun createGroup(name: String, description: String?, colorHex: String) {
        viewModelScope.launch {
            repository.insertGroup(ContactGroup(name = name, description = description, colorHex = colorHex))
        }
    }

    fun updateGroup(group: ContactGroup) {
        viewModelScope.launch {
            repository.updateGroup(group)
        }
    }

    fun deleteGroup(group: ContactGroup) {
        viewModelScope.launch {
            repository.deleteGroup(group)
        }
    }

    fun updateContactGroups(contactId: Int, groupIds: List<Int>) {
        viewModelScope.launch {
            repository.updateContactGroups(contactId, groupIds)
        }
    }

    // --- Group Action Simulations ---
    fun callGroup(group: ContactGroup, contacts: List<Contact>) {
        if (contacts.isEmpty()) return
        triggerSoftHaptic()
        _isConferenceCall.value = true
        _isCallActive.value = true
        _activeCallName.value = "${group.name} Conference"
        _activeCallNumber.value = "${contacts.size} participants"
        _isCallRecording.value = false
        _isCallMuted.value = false
        _isCallSpeaker.value = true // Group conference starts on speaker default
        _callDuration.value = 0L
        _liveTranscript.value = emptyList()
        _liveSubtitles.value = null

        // Populate initial participant statuses
        _conferenceParticipants.value = contacts.map { Pair(it.name, "Ringing...") }

        // Start call duration stopwatch
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_isCallActive.value) {
                delay(1000)
                _callDuration.value += 1
            }
        }

        // Simulate conference participants connecting one by one
        transcriptJob?.cancel()
        transcriptJob = viewModelScope.launch {
            delay(1500)
            val currentParticipants = _conferenceParticipants.value.toMutableList()

            for (i in contacts.indices) {
                if (!_isCallActive.value) break
                val p = currentParticipants[i]
                currentParticipants[i] = Pair(p.first, "Connected")
                _conferenceParticipants.value = currentParticipants.toList()

                val message = when (p.first) {
                    "Mom" -> "Hello everyone! Happy to join the family group call!"
                    "Alice Johnson" -> "Hey guys! Group call is working beautifully."
                    "Bob Miller" -> "Hi all, Bob here. Thanks for adding me to the conference."
                    "Ehsan Wani" -> "Hi everybody, glad you could make it!"
                    else -> "Hello, joined the group call!"
                }
                val currentList = _liveTranscript.value.toMutableList()
                currentList.add(Pair(p.first, message))
                _liveTranscript.value = currentList

                delay(2500)
            }
        }
    }

    fun sendMessageToGroup(
        group: ContactGroup,
        contacts: List<Contact>,
        messageText: String,
        onProgress: (String) -> Unit,
        onComplete: (successCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            triggerSoftHaptic()
            var successes = 0
            for (contact in contacts) {
                onProgress("Sending message to ${contact.name}...")
                delay(1000)
                successes++
            }
            onComplete(successes)
        }
    }

    // --- Call Log Ops ---
    fun deleteCallLog(log: CallLogEntity) {
        viewModelScope.launch {
            repository.deleteCallLog(log)
            if (_selectedCallLog.value?.id == log.id) {
                _selectedCallLog.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearCallHistory()
            _selectedCallLog.value = null
        }
    }

    // --- Blocked Number Operations ---
    fun toggleBlockUnknownNumbers() {
        triggerSoftHaptic()
        _blockUnknownNumbers.value = !_blockUnknownNumbers.value
    }

    fun blockNumber(number: String) {
        viewModelScope.launch {
            triggerSoftHaptic()
            val clean = number.replace(Regex("[^0-9+]"), "")
            if (clean.isNotEmpty()) {
                repository.insertBlockedNumber(BlockedNumber(clean))
            }
        }
    }

    fun unblockNumber(blockedNumber: BlockedNumber) {
        viewModelScope.launch {
            triggerSoftHaptic()
            repository.deleteBlockedNumber(blockedNumber)
        }
    }

    // --- Voicemail Operations ---
    fun deleteVoicemail(voicemail: Voicemail) {
        viewModelScope.launch {
            triggerSoftHaptic()
            repository.deleteVoicemail(voicemail)
        }
    }

    fun markVoicemailAsRead(voicemail: Voicemail) {
        viewModelScope.launch {
            repository.updateVoicemail(voicemail.copy(isRead = true))
        }
    }

    fun simulateIncomingVoicemail(number: String, customName: String? = null) {
        viewModelScope.launch {
            triggerSoftHaptic()
            val contacts = repository.allContacts.first()
            val cleanNumber = number.replace(Regex("[^0-9+]"), "")
            val resolvedName = customName ?: contacts.find {
                it.phoneNumber.replace(Regex("[^0-9+]"), "") == cleanNumber || it.phoneNumber == number
            }?.name

            val transcription = geminiService.generateVoicemailText(resolvedName ?: number)
            val voicemail = Voicemail(
                phoneNumber = number,
                callerName = resolvedName,
                durationSeconds = (10..45).random(),
                transcription = transcription,
                timestamp = System.currentTimeMillis()
            )
            repository.insertVoicemail(voicemail)

            // Save call log as missed
            val callLog = CallLogEntity(
                phoneNumber = number,
                callerName = resolvedName,
                durationSeconds = 0,
                callType = "MISSED",
                timestamp = System.currentTimeMillis()
            )
            repository.insertCallLog(callLog)
        }
    }

    // --- Call Recording & Simulation Engine ---
    fun initiateCall(number: String, isIncoming: Boolean = false) {
        if (number.trim().isEmpty()) return
        triggerSoftHaptic()

        viewModelScope.launch {
            val cleanNumber = number.replace(Regex("[^0-9+]"), "")
            val isExplicitlyBlocked = repository.isNumberBlocked(cleanNumber) || repository.isNumberBlocked(number)

            val contacts = repository.allContacts.first()
            val foundContact = contacts.find {
                it.phoneNumber.replace(Regex("[^0-9+]"), "") == cleanNumber ||
                        it.phoneNumber == number
            }
            val hasContact = foundContact != null
            val isUnknown = !hasContact

            val shouldBlock = isExplicitlyBlocked || (_blockUnknownNumbers.value && isUnknown && isIncoming)

            if (shouldBlock) {
                // Insert a blocked call log!
                val blockLog = CallLogEntity(
                    phoneNumber = number,
                    callerName = foundContact?.name,
                    durationSeconds = 0,
                    callType = "BLOCKED",
                    timestamp = System.currentTimeMillis()
                )
                repository.insertCallLog(blockLog)

                // Show notification banner transiently
                _blockedCallNotification.value = "Call from ${foundContact?.name ?: number} Blocked by Rule"
                delay(3000)
                _blockedCallNotification.value = null
                return@launch
            }

            // Otherwise, start active call!
            _isCallActive.value = true
            _activeCallNumber.value = number
            _activeCallType.value = if (isIncoming) "INCOMING" else "OUTGOING"
            _isCallRecording.value = false
            _isCallMuted.value = false
            _isCallSpeaker.value = false
            _callDuration.value = 0L
            _liveTranscript.value = emptyList()
            _liveSubtitles.value = null
            _activeCallName.value = foundContact?.name

            // Start call duration timer
            callTimerJob?.cancel()
            callTimerJob = launch {
                while (_isCallActive.value) {
                    delay(1000)
                    _callDuration.value += 1
                }
            }

            // Start transcript simulator
            simulateTranscript(isIncoming)
        }
    }

    fun toggleCallRecording() {
        triggerSoftHaptic()
        _isCallRecording.value = !_isCallRecording.value
    }

    fun toggleCallMuted() {
        triggerSoftHaptic()
        _isCallMuted.value = !_isCallMuted.value
    }

    fun toggleCallSpeaker() {
        triggerSoftHaptic()
        _isCallSpeaker.value = !_isCallSpeaker.value
    }

    fun toggleTranslate() {
        triggerSoftHaptic()
        _isAITranslationEnabled.value = !_isAITranslationEnabled.value
        if (!_isAITranslationEnabled.value) {
            _liveSubtitles.value = null
        }
    }

    fun setTranslationLanguage(lang: String) {
        triggerSoftHaptic()
        _translationLanguage.value = lang
        // Re-translate last line if speaking
        _liveTranscript.value.lastOrNull()?.let { lastPart ->
            if (lastPart.first != "You" && _isAITranslationEnabled.value) {
                viewModelScope.launch {
                    val translated = geminiService.translateText(lastPart.second, lang)
                    _liveSubtitles.value = translated
                }
            }
        }
    }

    private fun simulateTranscript(isIncoming: Boolean) {
        transcriptJob?.cancel()
        transcriptJob = viewModelScope.launch {
            val name = _activeCallName.value ?: "Caller"
            val userLabel = "You"
            val callerLabel = name

            val scripts = getScriptsForCaller(name)
            var scriptIndex = 0

            // Keep simulating dialogue turns
            while (_isCallActive.value && scriptIndex < scripts.size) {
                val delayTime = scripts[scriptIndex].first
                delay(delayTime)

                if (!_isCallActive.value) break

                val isMe = scripts[scriptIndex].second
                val message = scripts[scriptIndex].third
                val speaker = if (isMe) userLabel else callerLabel

                val currentList = _liveTranscript.value.toMutableList()
                currentList.add(Pair(speaker, message))
                _liveTranscript.value = currentList

                // Real-time translate if enabled and speaking is external
                if (!isMe && _isAITranslationEnabled.value) {
                    _liveSubtitles.value = "Translating..."
                    val translated = geminiService.translateText(message, _translationLanguage.value)
                    _liveSubtitles.value = translated
                }

                scriptIndex++
            }
        }
    }

    private fun getScriptsForCaller(name: String): List<Triple<Long, Boolean, String>> {
        return when {
            name.contains("Alice", ignoreCase = true) -> listOf(
                Triple(3000L, false, "Hey there! Thanks for calling to inspect the premium layout."),
                Triple(4000L, true, "Of course. How is the 12-button haptic dialpad coming along?"),
                Triple(5000L, false, "It feels incredibly crispy and minimalist under the fingers. Almost like real physical buttons."),
                Triple(6000L, true, "Perfect! I'll test the smart T9 search bar above it next."),
                Triple(5000L, false, "Awesome. Let's make sure the call recorder and translation functions work smoothly. Are you recording this?"),
                Triple(4000L, true, "Yes, single-tap call recording is active without any warning announcement sound."),
                Triple(4000L, false, "Perfect. Feel free to hang up and request the AI Call summary.")
            )
            name.contains("Mom", ignoreCase = true) -> listOf(
                Triple(2500L, false, "Hello sweetie! Is everything going well with your work today?"),
                Triple(4000L, true, "Yes Mom, I'm building a brand new elegant dialer app!"),
                Triple(5000L, false, "Oh that sounds wonderul. Make sure you take a break and eat some delicious dinner!"),
                Triple(4000L, true, "I will, I'm ordering some food right after I secure these database changes."),
                Triple(4000L, false, "Great. Call me tomorrow. Lots of love!"),
                Triple(3000L, true, "Love you too Mom, bye!")
            )
            else -> listOf(
                Triple(3000L, false, "Hello, thank you for using the secure interactive dialer service."),
                Triple(4000L, true, "Hi! I am calling to evaluate the AI Summarization feature."),
                Triple(5000L, false, "Acknowledged. Built-in recording is enabled, and all call audio is processed securely."),
                Triple(5000L, false, "When you end the call, select the Recents item to see your automatic bulleted briefing."),
                Triple(4000L, true, "Excellent! This is a robust implementation. Hanging up now.")
            )
        }
    }

    fun hangUpCall() {
        if (!_isCallActive.value) return
        triggerSoftHaptic()
        _isCallActive.value = false
        callTimerJob?.cancel()
        transcriptJob?.cancel()

        val finalNumber = _activeCallNumber.value
        val finalName = _activeCallName.value
        val duration = _callDuration.value
        val isRecorded = _isCallRecording.value
        val conversationText = _liveTranscript.value.joinToString("\n") { "${it.first}: ${it.second}" }

        // Fetch last subtitle translation if we translated any
        val finalTranslation = _liveSubtitles.value

        viewModelScope.launch {
            var summaryText: String? = null
            var translatedSample: String? = null

            if (isRecorded && conversationText.isNotEmpty()) {
                summaryText = "Generating AI Summary..."
                // Save Call Log with placeholder first
                val tempLog = CallLogEntity(
                    phoneNumber = finalNumber,
                    callerName = finalName,
                    durationSeconds = duration,
                    callType = _activeCallType.value,
                    isRecorded = true,
                    recordingDurationSeconds = duration.toInt(),
                    transcript = conversationText,
                    summary = summaryText,
                    translation = finalTranslation ?: if (_isAITranslationEnabled.value) "In progress..." else null
                )
                val logId = repository.insertCallLog(tempLog)

                // Async AI generate call summary using Gemini
                viewModelScope.launch {
                    val summary = geminiService.summarizeCall(finalName ?: finalNumber, conversationText)
                    var updatedLog = tempLog.copy(id = logId.toInt(), summary = summary)

                    // If translated requested but not saved, save translation of entire dialogue
                    if (_isAITranslationEnabled.value && finalTranslation == null) {
                        val fullTranslation = geminiService.translateText(conversationText, _translationLanguage.value)
                        updatedLog = updatedLog.copy(translation = fullTranslation)
                    }

                    repository.updateCallLog(updatedLog)
                }
            } else {
                // Normal unrecorded call
                val normalLog = CallLogEntity(
                    phoneNumber = finalNumber,
                    callerName = finalName,
                    durationSeconds = duration,
                    callType = _activeCallType.value,
                    isRecorded = false
                )
                repository.insertCallLog(normalLog)
            }
        }

        // Clean query dial input
        _dialInput.value = ""
        _isConferenceCall.value = false
        _conferenceParticipants.value = emptyList()
    }

    // --- Smart T9 Match Helpers ---
    private fun nameMatchesT9(name: String, t9Digits: String): Boolean {
        if (t9Digits.isEmpty()) return true
        val sanitizedDigits = t9Digits.filter { it.isDigit() }
        if (sanitizedDigits.isEmpty()) return true

        val t9Map = charArrayOf(
            ' ', // a (not mapped directly or maps to '2' in custom index calculations)
            ' ',
            '2', '2', '2', // a, b, c (index 2)
            '3', '3', '3', // d, e, f (index 3)
            '4', '4', '4', // g, h, i
            '5', '5', '5', // j, k, l
            '6', '6', '6', // m, n, o
            '7', '7', '7', '7', // p, q, r, s
            '8', '8', '8', // t, u, v
            '9', '9', '9', '9'  // w, x, y, z
        )

        val numericNameBuilder = StringBuilder()
        for (char in name.lowercase()) {
            if (char in 'a'..'z') {
                val index = char - 'a'
                // Map character index to T9 digit
                val t9Char = when (char) {
                    in 'a'..'c' -> '2'
                    in 'd'..'f' -> '3'
                    in 'g'..'i' -> '4'
                    in 'j'..'l' -> '5'
                    in 'm'..'o' -> '6'
                    in 'p'..'s' -> '7'
                    in 't'..'v' -> '8'
                    in 'w'..'z' -> '9'
                    else -> ' '
                }
                numericNameBuilder.append(t9Char)
            } else if (char.isDigit()) {
                numericNameBuilder.append(char)
            } else {
                numericNameBuilder.append(' ')
            }
        }
        val numericName = numericNameBuilder.toString()

        val tokens = numericName.split(" ")
        for (token in tokens) {
            if (token.contains(sanitizedDigits)) {
                return true
            }
        }
        return numericName.replace(" ", "").contains(sanitizedDigits)
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        transcriptJob?.cancel()
    }
}
