package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CallLogEntity
import com.example.data.Contact
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailsModal(
    contact: Contact,
    callLogs: List<CallLogEntity>,
    groups: List<com.example.data.ContactGroup>,
    crossRefs: List<com.example.data.ContactGroupCrossRef>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onPlaceCall: (number: String) -> Unit,
    onUpdateGroups: (List<Int>) -> Unit
) {
    // Filter call logs for this contact
    val filteredLogs = remember(callLogs, contact) {
        val cleanContactPhone = contact.phoneNumber.replace(Regex("[^0-9]"), "")
        callLogs.filter { log ->
            log.callerName == contact.name ||
                    log.phoneNumber.replace(Regex("[^0-9]"), "") == cleanContactPhone ||
                    log.phoneNumber == contact.phoneNumber
        }
    }

    var showManageGroupsDialog by remember { mutableStateOf(false) }

    val parsedColor = remember(contact.profileColorHex) {
        try {
            Color(android.graphics.Color.parseColor(contact.profileColorHex))
        } catch (e: Exception) {
            Color(0xFF007FFF)
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("contact_details_dialog")
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top control row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_contact_button")) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Contact", tint = MaterialTheme.colorScheme.error)
                    }
                    Row {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("toggle_favorite_details")) {
                            Icon(
                                imageVector = if (contact.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Toggle Favorite",
                                tint = if (contact.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_contact_dialog_button")) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Contact")
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_contact_details")) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Large HD Initials avatar
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(parsedColor)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = contact.name.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name & Company
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                if (!contact.company.isNullOrBlank()) {
                    Text(
                        text = contact.company,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Quick Floating Call Button
                Button(
                    onClick = { onPlaceCall(contact.phoneNumber) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("place_call_from_details"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Call, contentDescription = "Call")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Call ${contact.name}", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Card info details
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DetailItemRow(icon = Icons.Outlined.Phone, label = "Phone", value = contact.phoneNumber)
                        if (!contact.email.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            DetailItemRow(icon = Icons.Outlined.Email, label = "Email", value = contact.email)
                        }
                        if (!contact.notes.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            DetailItemRow(icon = Icons.Outlined.Notes, label = "Notes", value = contact.notes)
                        }
                    }
                }

                // Groups Section
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contact Groups",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { showManageGroupsDialog = true },
                        modifier = Modifier.testTag("edit_contact_groups_button")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Manage")
                    }
                }

                val contactGroupIds = remember(crossRefs, contact) {
                    crossRefs.filter { it.contactId == contact.id }.map { it.groupId }
                }
                val myGroups = remember(groups, contactGroupIds) {
                    groups.filter { it.id in contactGroupIds }
                }

                if (myGroups.isEmpty()) {
                    Text(
                        text = "No groups assigned to this contact",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        myGroups.forEach { group ->
                            val gColor = remember(group.colorHex) {
                                try { Color(android.graphics.Color.parseColor(group.colorHex)) } catch(e: Exception) { Color(0xFFFF5F1F) }
                            }
                            SuggestionChip(
                                onClick = {},
                                label = { Text(group.name) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    labelColor = gColor,
                                    containerColor = gColor.copy(alpha = 0.08f)
                                )
                            )
                        }
                    }
                }

                if (showManageGroupsDialog) {
                    var selectedIds by remember { mutableStateOf(contactGroupIds.toSet()) }
                    BasicAlertDialog(
                        onDismissRequest = { showManageGroupsDialog = false }
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            tonalElevation = 6.dp,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text("Select Groups", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(16.dp))

                                if (groups.isEmpty()) {
                                    Text("No groups created yet. Please create groups first in the Contacts tab.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    groups.forEach { group ->
                                        val isChecked = group.id in selectedIds
                                        val gColor = remember(group.colorHex) {
                                            try { Color(android.graphics.Color.parseColor(group.colorHex)) } catch(e: Exception) { Color(0xFFFF5F1F) }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedIds = if (isChecked) selectedIds - group.id else selectedIds + group.id
                                                }
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedIds = if (checked == true) selectedIds + group.id else selectedIds - group.id
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(gColor)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(group.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                                                if (!group.description.isNullOrBlank()) {
                                                    Text(group.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { showManageGroupsDialog = false }) {
                                        Text("Cancel")
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Button(
                                        onClick = {
                                            onUpdateGroups(selectedIds.toList())
                                            showManageGroupsDialog = false
                                        }
                                    ) {
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Embedded Call logs timelines
                Text(text = "Call History log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))

                if (filteredLogs.isEmpty()) {
                    Text(
                        text = "No recent calling logs for this contact",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    filteredLogs.forEach { log ->
                        val dateString = remember(log.timestamp) {
                            SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(log.timestamp))
                        }
                        val logIcon = when (log.callType) {
                            "INCOMING" -> Icons.Default.CallReceived
                            "OUTGOING" -> Icons.Default.CallMade
                            else -> Icons.Default.CallMissed
                        }
                        val logColor = when (log.callType) {
                            "INCOMING" -> MaterialTheme.colorScheme.primary
                            "OUTGOING" -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.tertiary
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(logColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = logIcon, contentDescription = log.callType, tint = logColor, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(text = log.callType.lowercase().replaceFirstChar { it.titlecase() }, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    if (log.isRecorded) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Recorded", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(text = dateString, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (log.durationSeconds > 0) {
                                    Text(text = "Duration: ${log.durationSeconds}s", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    }
                }
            }
        }
    }
}

@Composable
fun DetailItemRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
}
