package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DialerDao {
    // --- Contact Queries ---
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: Int): Contact?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>)

    @Update
    suspend fun updateContact(contact: Contact)

    @Delete
    suspend fun deleteContact(contact: Contact)

    // --- Call Log Queries ---
    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    fun getAllCallLogs(): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(callLog: CallLogEntity): Long

    @Update
    suspend fun updateCallLog(callLog: CallLogEntity)

    @Delete
    suspend fun deleteCallLog(callLog: CallLogEntity)

    @Query("DELETE FROM call_logs")
    suspend fun clearCallHistory()

    // --- Contact Group Queries ---
    @Query("SELECT * FROM contact_groups ORDER BY name ASC")
    fun getAllGroups(): Flow<List<ContactGroup>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: ContactGroup): Long

    @Update
    suspend fun updateGroup(group: ContactGroup)

    @Delete
    suspend fun deleteGroup(group: ContactGroup)

    @Query("DELETE FROM contact_group_cross_ref WHERE groupId = :groupId")
    suspend fun deleteCrossRefsByGroupId(groupId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: ContactGroupCrossRef)

    @Query("DELETE FROM contact_group_cross_ref WHERE contactId = :contactId AND groupId = :groupId")
    suspend fun deleteCrossRef(contactId: Int, groupId: Int)

    @Query("DELETE FROM contact_group_cross_ref WHERE contactId = :contactId")
    suspend fun deleteCrossRefsByContactId(contactId: Int)

    @Query("SELECT * FROM contact_group_cross_ref")
    fun getAllCrossRefs(): Flow<List<ContactGroupCrossRef>>

    // --- Blocked Number Queries ---
    @Query("SELECT * FROM blocked_numbers ORDER BY addedAt DESC")
    fun getAllBlockedNumbers(): Flow<List<BlockedNumber>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedNumber(blockedNumber: BlockedNumber)

    @Delete
    suspend fun deleteBlockedNumber(blockedNumber: BlockedNumber)

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_numbers WHERE phoneNumber = :phone)")
    suspend fun isNumberBlocked(phone: String): Boolean

    // --- Voicemail Queries ---
    @Query("SELECT * FROM voicemails ORDER BY timestamp DESC")
    fun getAllVoicemails(): Flow<List<Voicemail>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoicemail(voicemail: Voicemail): Long

    @Update
    suspend fun updateVoicemail(voicemail: Voicemail)

    @Delete
    suspend fun deleteVoicemail(voicemail: Voicemail)
}
