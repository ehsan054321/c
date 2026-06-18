package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Contact

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditContactModal(
    contact: Contact? = null, // If non-null, we are editing
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String?, company: String?, notes: String?, isFav: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(contact?.name ?: "") }
    var phone by remember { mutableStateOf(contact?.phoneNumber ?: "") }
    var email by remember { mutableStateOf(contact?.email ?: "") }
    var company by remember { mutableStateOf(contact?.company ?: "") }
    var notes by remember { mutableStateOf(contact?.notes ?: "") }
    var isFavorite by remember { mutableStateOf(contact?.isFavorite ?: false) }

    var isNameError by remember { mutableStateOf(false) }
    var isPhoneError by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (contact == null) "New Contact" else "Edit Contact",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_add_contact_dialog")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        isNameError = it.isBlank()
                    },
                    label = { Text("Name") },
                    isError = isNameError,
                    supportingText = { if (isNameError) Text("Name cannot be empty") },
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Phone Input
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        isPhoneError = it.isBlank()
                    },
                    label = { Text("Phone Number") },
                    isError = isPhoneError,
                    supportingText = { if (isPhoneError) Text("Phone number is required") },
                    modifier = Modifier.fillMaxWidth().testTag("contact_phone_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Email Input
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("contact_email_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Company Input
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Company (Optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("contact_company_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Notes Input
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth().height(100.dp).testTag("contact_notes_input"),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Favorite Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Add to Favorites", style = MaterialTheme.typography.bodyLarge)
                    IconButton(
                        onClick = { isFavorite = !isFavorite },
                        modifier = Modifier.testTag("favorite_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite status",
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Save Action Button
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            isNameError = true
                            return@Button
                        }
                        if (phone.isBlank()) {
                            isPhoneError = true
                            return@Button
                        }
                        onSave(name, phone, email.ifBlank { null }, company.ifBlank { null }, notes.ifBlank { null }, isFavorite)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_contact_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = "Save")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Contact")
                }
            }
        }
    }
}

// Inline helper for state restoration
@Composable
fun <T> mutableStateFlowOf(value: T) = remember { mutableStateOf(value) }
