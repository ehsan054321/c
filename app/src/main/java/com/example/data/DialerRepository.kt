package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class DialerRepository(private val dialerDao: DialerDao) {

    val allContacts: Flow<List<Contact>> = dialerDao.getAllContacts()
    val favoriteContacts: Flow<List<Contact>> = dialerDao.getFavoriteContacts()
    val allCallLogs: Flow<List<CallLogEntity>> = dialerDao.getAllCallLogs()
    val allGroups: Flow<List<ContactGroup>> = dialerDao.getAllGroups()
    val allCrossRefs: Flow<List<ContactGroupCrossRef>> = dialerDao.getAllCrossRefs()
    val allBlockedNumbers: Flow<List<BlockedNumber>> = dialerDao.getAllBlockedNumbers()
    val allVoicemails: Flow<List<Voicemail>> = dialerDao.getAllVoicemails()

    suspend fun getContactById(id: Int): Contact? {
        return dialerDao.getContactById(id)
    }

    suspend fun insertContact(contact: Contact): Long {
         return dialerDao.insertContact(contact)
    }

    suspend fun updateContact(contact: Contact) {
         dialerDao.updateContact(contact)
    }

    suspend fun deleteContact(contact: Contact) {
         dialerDao.deleteCrossRefsByContactId(contact.id)
         dialerDao.deleteContact(contact)
    }

    // --- Group Operations ---
    suspend fun insertGroup(group: ContactGroup): Long {
        return dialerDao.insertGroup(group)
    }

    suspend fun updateGroup(group: ContactGroup) {
        dialerDao.updateGroup(group)
    }

    suspend fun deleteGroup(group: ContactGroup) {
        dialerDao.deleteCrossRefsByGroupId(group.id)
        dialerDao.deleteGroup(group)
    }

    suspend fun insertCrossRef(contactId: Int, groupId: Int) {
        dialerDao.insertCrossRef(ContactGroupCrossRef(contactId, groupId))
    }

    suspend fun deleteCrossRef(contactId: Int, groupId: Int) {
        dialerDao.deleteCrossRef(contactId, groupId)
    }

    suspend fun updateContactGroups(contactId: Int, groupIds: List<Int>) {
        dialerDao.deleteCrossRefsByContactId(contactId)
        for (gId in groupIds) {
            dialerDao.insertCrossRef(ContactGroupCrossRef(contactId, gId))
        }
    }

    suspend fun insertCallLog(callLog: CallLogEntity): Long {
         return dialerDao.insertCallLog(callLog)
    }

    suspend fun updateCallLog(callLog: CallLogEntity) {
         dialerDao.updateCallLog(callLog)
    }

    suspend fun deleteCallLog(callLog: CallLogEntity) {
         dialerDao.deleteCallLog(callLog)
    }

    suspend fun clearCallHistory() {
         dialerDao.clearCallHistory()
    }

    // --- Blocked Number Repository operations ---
    suspend fun insertBlockedNumber(blockedNumber: BlockedNumber) {
        dialerDao.insertBlockedNumber(blockedNumber)
    }

    suspend fun deleteBlockedNumber(blockedNumber: BlockedNumber) {
        dialerDao.deleteBlockedNumber(blockedNumber)
    }

    suspend fun isNumberBlocked(phone: String): Boolean {
        return dialerDao.isNumberBlocked(phone)
    }

    // --- Voicemail Repository operations ---
    suspend fun insertVoicemail(voicemail: Voicemail): Long {
        return dialerDao.insertVoicemail(voicemail)
    }

    suspend fun updateVoicemail(voicemail: Voicemail) {
        dialerDao.updateVoicemail(voicemail)
    }

    suspend fun deleteVoicemail(voicemail: Voicemail) {
        dialerDao.deleteVoicemail(voicemail)
    }

    /**
     * Pre-populates beautiful OxygenOS themed contacts is the database is empty.
     */
    suspend fun prepopulateDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        val contacts = dialerDao.getAllContacts().first()
        if (contacts.isEmpty()) {
            val sampleContacts = listOf(
                Contact(
                    name = "Ehsan Wani",
                    phoneNumber = "+1 (555) 0192",
                    isFavorite = true,
                    label = "Mobile",
                    email = "ehsan.wani@gmail.com",
                    company = "Google AI Studio",
                    notes = "OxyDialer Lead",
                    profileColorHex = "#E0115F" // Ruby Red
                ),
                Contact(
                    name = "Alice Johnson",
                    phoneNumber = "+1 (555) 0145",
                    isFavorite = true,
                    label = "Mobile",
                    email = "alice@design.co",
                    company = "OnePlus design",
                    notes = "Fluid Dialpad Interaction lead",
                    profileColorHex = "#0C7DFA" // Fluid Blue
                ),
                Contact(
                    name = "Mom",
                    phoneNumber = "+1 (555) 0188",
                    isFavorite = true,
                    label = "Home",
                    email = "mom@family.org",
                    company = "Family",
                    notes = "Urgent dials only",
                    profileColorHex = "#8A2BE2" // Purple
                ),
                Contact(
                    name = "Bob Miller",
                    phoneNumber = "5551234",
                    isFavorite = false,
                    label = "Work",
                    email = "bob.m@work.net",
                    company = "Engineering Corp",
                    notes = "Requires Call Translations testing",
                    profileColorHex = "#00A36C" // Jade Green
                ),
                Contact(
                    name = "Tech Support",
                    phoneNumber = "18005550199",
                    isFavorite = false,
                    label = "Work",
                    email = "support@oxydialer.com",
                    company = "OxyDialer Corp",
                    notes = "Automated test number for Call Recording & AI Transcription",
                    profileColorHex = "#708090" // Slate
                )
            )
            dialerDao.insertContacts(sampleContacts)

            // Prepopulate some beautiful default groups
            val familyGroupId = dialerDao.insertGroup(ContactGroup(name = "Family", description = "Closest family contacts", colorHex = "#8A2BE2")).toInt()
            val workGroupId = dialerDao.insertGroup(ContactGroup(name = "Work", description = "Professional connections", colorHex = "#0C7DFA")).toInt()

            // Fetch inserted contacts to get their real auto-generated IDs
            val dbContacts = dialerDao.getAllContacts().first()
            for (contact in dbContacts) {
                when (contact.name) {
                    "Mom" -> {
                        dialerDao.insertCrossRef(ContactGroupCrossRef(contact.id, familyGroupId))
                    }
                    "Ehsan Wani" -> {
                        dialerDao.insertCrossRef(ContactGroupCrossRef(contact.id, familyGroupId))
                        dialerDao.insertCrossRef(ContactGroupCrossRef(contact.id, workGroupId))
                    }
                    "Alice Johnson", "Bob Miller", "Tech Support" -> {
                        dialerDao.insertCrossRef(ContactGroupCrossRef(contact.id, workGroupId))
                    }
                }
            }

            // Dynamic past calling records
            val sampleLogs = listOf(
                CallLogEntity(
                    phoneNumber = "+1 (555) 0145",
                    callerName = "Alice Johnson",
                    timestamp = System.currentTimeMillis() - 7200000, // 2 hrs ago
                    durationSeconds = 142,
                    callType = "OUTGOING",
                    isRecorded = true,
                    recordingDurationSeconds = 142,
                    transcript = "Hey, the haptic dialpad feels super crisp! Make sure we test the AI Transcription properly. The Translation hook is ready too.",
                    summary = "Alice Johnson reported that the 12-button dialpad has excellent low-latency haptic response. Confirmed readiness of AI Transcription and translation systems.",
                    translation = "Spanish: Hola, ¡el teclado háptico se siente súper crujiente! Asegúrate de probar la transcripción de IA correctamente. El gancho de traducción también está listo."
                ),
                CallLogEntity(
                    phoneNumber = "+1 (555) 0188",
                    callerName = "Mom",
                    timestamp = System.currentTimeMillis() - 86400000, // 1 day ago
                    durationSeconds = 95,
                    callType = "INCOMING",
                    isRecorded = false
                ),
                CallLogEntity(
                    phoneNumber = "+1 (555) 0192",
                    callerName = "Ehsan Wani",
                    timestamp = System.currentTimeMillis() - 172800000, // 2 days ago
                    durationSeconds = 0,
                    callType = "MISSED",
                    isRecorded = false
                ),
                CallLogEntity(
                    phoneNumber = "18005550199",
                    callerName = "Tech Support",
                    timestamp = System.currentTimeMillis() - 259200000, // 3 days ago
                    durationSeconds = 482,
                    callType = "OUTGOING",
                    isRecorded = true,
                    recordingDurationSeconds = 482,
                    transcript = "Welcome to Tech Support. For Call translations select option 2. All calls made to this line are translated in real-time. Call recording is simulated seamlessly.",
                    summary = "Support system overview. Introduced automated testing numbers for real-time translation and seamless call recording simulator.",
                    translation = "Spanish: Bienvenido a Soporte Técnico. Para traducciones de llamadas seleccione la opción 2. Todas las llamadas a esta línea se traducen en tiempo real. La grabación de llamadas se simula sin problemas."
                )
            )
            for (log in sampleLogs) {
                dialerDao.insertCallLog(log)
            }
        }
    }
}
