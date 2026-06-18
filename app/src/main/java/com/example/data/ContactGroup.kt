package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "contact_groups")
data class ContactGroup(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String? = null,
    val colorHex: String = "#FF5F1F" // Hex code for customization
) : Serializable

@Entity(
    tableName = "contact_group_cross_ref",
    primaryKeys = ["contactId", "groupId"]
)
data class ContactGroupCrossRef(
    val contactId: Int,
    val groupId: Int
) : Serializable
