package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneNumber: String,
    val callerName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0,
    val callType: String = "OUTGOING", // INCOMING, OUTGOING, MISSED
    val isRecorded: Boolean = false,
    val recordingDurationSeconds: Int = 0,
    val transcript: String? = null,
    val summary: String? = null,
    val translation: String? = null
) : Serializable
