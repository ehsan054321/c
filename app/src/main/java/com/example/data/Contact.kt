package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean = false,
    val label: String = "Mobile", // Mobile, Home, Work, etc.
    val email: String? = null,
    val company: String? = null,
    val notes: String? = null,
    val profileColorHex: String = "#007FFF" // Random modern solid OxyOS colored avatar
) : Serializable
