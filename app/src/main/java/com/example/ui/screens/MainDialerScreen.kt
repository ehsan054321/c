package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CallLogEntity
import com.example.data.Contact
import com.example.data.Voicemail
import com.example.ui.DialerViewModel
import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainDialerScreen(
    viewModel: DialerViewModel,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val dialInput by viewModel.dialInput.collectAsState()
    val allContacts by viewModel.allContacts.collectAsState()
    val favoriteContacts by viewModel.favoriteContacts.collectAsState()
    val allCallLogs by viewModel.allCallLogs.collectAsState()
    val allGroups by viewModel.allGroups.collectAsState()
    val allCrossRefs by viewModel.allCrossRefs.collectAsState()
    val t9FilteredContacts by viewModel.t9FilteredContacts.collectAsState()

    // Dialog sheets states
    var showAddContactSheet by remember { mutableStateOf(false) }
    var showEditContactSheet by remember { mutableStateOf(false) }
    var showShieldSheet by remember { mutableStateOf(false) }
    
    val selectedContactDetails by viewModel.selectedContact.collectAsState()
    val selectedCallLogDetails by viewModel.selectedCallLog.collectAsState()
    val allVoicemails by viewModel.allVoicemails.collectAsState()
    val blockedCallNotification by viewModel.blockedCallNotification.collectAsState()

    // Normal contacts filtering search query (non-T9 search on contacts tab)
    var normalContactQuery by remember { mutableStateOf("") }
    val filteredContactsList = remember(allContacts, normalContactQuery) {
        if (normalContactQuery.isBlank()) {
            allContacts
        } else {
            allContacts.filter {
                it.name.contains(normalContactQuery, ignoreCase = true) ||
                        it.phoneNumber.contains(normalContactQuery)
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "OxyDialer",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        // Shield settings button
                        IconButton(
                            onClick = { showShieldSheet = true },
                            modifier = Modifier.testTag("shield_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "OxyShield Settings",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Theme Toggle
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Dark/Light Mode",
                                tint = if (isDarkMode) Color(0xFFFFCC00) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Call History Clear Option in Recents
                        if (selectedTab == "Recents") {
                            IconButton(
                                onClick = { viewModel.clearAllHistory() },
                                modifier = Modifier.testTag("clear_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = "Clear Call History",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                // Subtitle/Banner showing current active features
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI active",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Built-in Silent Recorder & Gemini Summaries Active",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Elegant fluid custom bottom pill tab row
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = selectedTab == "Favorites",
                    onClick = { viewModel.selectTab("Favorites") },
                    icon = { Icon(imageVector = if (selectedTab == "Favorites") Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorites") },
                    label = { Text("Favorites") },
                    modifier = Modifier.testTag("favorites_tab_item")
                )
                NavigationBarItem(
                    selected = selectedTab == "Recents",
                    onClick = { viewModel.selectTab("Recents") },
                    icon = { Icon(imageVector = Icons.Default.History, contentDescription = "Recents") },
                    label = { Text("Recents") },
                    modifier = Modifier.testTag("recents_tab_item")
                )
                NavigationBarItem(
                    selected = selectedTab == "Contacts",
                    onClick = { viewModel.selectTab("Contacts") },
                    icon = { Icon(imageVector = if (selectedTab == "Contacts") Icons.Default.People else Icons.Default.PeopleOutline, contentDescription = "Contacts") },
                    label = { Text("Contacts") },
                    modifier = Modifier.testTag("contacts_tab_item")
                )
                NavigationBarItem(
                    selected = selectedTab == "Keypad",
                    onClick = { viewModel.selectTab("Keypad") },
                    icon = { Icon(imageVector = Icons.Default.Dialpad, contentDescription = "Keypad") },
                    label = { Text("Keypad") },
                    modifier = Modifier.testTag("keypad_tab_item")
                )
            }
        },
        floatingActionButton = {
            // Fab to ADD contacts is visible on contacts tab
            if (selectedTab == "Contacts") {
                FloatingActionButton(
                    onClick = { showAddContactSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_contact_fab")
                ) {
                    Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add Contact")
                }
            }
        }
    ) { paddingValues ->
        // Animated content transition for smooth tab fade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.98f)).togetherWith(fadeOut())
                },
                label = "TabTransitions"
            ) { tab ->
                when (tab) {
                    "Favorites" -> FavoritesTab(
                        favorites = favoriteContacts,
                        onSelectContact = { viewModel.selectContact(it) },
                        onCall = { viewModel.initiateCall(it) }
                    )
                    "Recents" -> RecentsTab(
                        callLogs = allCallLogs,
                        voicemails = allVoicemails,
                        onSelectLog = { viewModel.selectCallLog(it) },
                        onCall = { viewModel.initiateCall(it) },
                        onDeleteVoicemail = { viewModel.deleteVoicemail(it) },
                        onMarkVoicemailRead = { viewModel.markVoicemailAsRead(it) }
                    )
                    "Contacts" -> ContactsTab(
                        contacts = filteredContactsList,
                        searchQuery = normalContactQuery,
                        onQueryChange = { normalContactQuery = it },
                        onSelectContact = { viewModel.selectContact(it) },
                        groups = allGroups,
                        crossRefs = allCrossRefs,
                        onCreateGroup = { name, desc, color ->
                            viewModel.createGroup(name, desc, color)
                        },
                        onDeleteGroup = { group ->
                            viewModel.deleteGroup(group)
                        },
                        onCallGroup = { group, contacts ->
                            viewModel.callGroup(group, contacts)
                        },
                        onSendMessageToGroup = { group, list, txt, onProg, onComp ->
                            viewModel.sendMessageToGroup(group, list, txt, onProg, onComp)
                        }
                    )
                    "Keypad" -> KeypadTab(
                        dialInput = dialInput,
                        filteredContacts = t9FilteredContacts,
                        onAppendDigit = { viewModel.appendDialDigit(it) },
                        onDeleteDigit = { viewModel.deleteDialDigit() },
                        onClearInput = { viewModel.clearDialInput() },
                        onPlaceCall = { viewModel.initiateCall(it) },
                        onSelectContact = { viewModel.selectContact(it) }
                    )
                }
            }
        }
    }

    // Modal dialog overlays
    if (showAddContactSheet) {
        AddEditContactModal(
            onDismiss = { showAddContactSheet = false },
            onSave = { name, phone, email, company, notes, isFav ->
                viewModel.createContact(name, phone, email, company, notes, isFav)
                showAddContactSheet = false
            }
        )
    }

    if (showEditContactSheet && selectedContactDetails != null) {
        AddEditContactModal(
            contact = selectedContactDetails,
            onDismiss = { showEditContactSheet = false },
            onSave = { name, phone, email, company, notes, isFav ->
                val updated = selectedContactDetails!!.copy(
                    name = name,
                    phoneNumber = phone,
                    email = email,
                    company = company,
                    notes = notes,
                    isFavorite = isFav
                )
                viewModel.updateContact(updated)
                showEditContactSheet = false
            }
        )
    }

    if (selectedContactDetails != null && !showEditContactSheet) {
        ContactDetailsModal(
            contact = selectedContactDetails!!,
            callLogs = allCallLogs,
            groups = allGroups,
            crossRefs = allCrossRefs,
            onDismiss = { viewModel.selectContact(null) },
            onEdit = { showEditContactSheet = true },
            onToggleFavorite = { viewModel.toggleContactFavorite(selectedContactDetails!!) },
            onDelete = {
                viewModel.deleteContact(selectedContactDetails!!)
                viewModel.selectContact(null)
            },
            onPlaceCall = {
                viewModel.selectContact(null)
                viewModel.initiateCall(it)
            },
            onUpdateGroups = { groupIds ->
                viewModel.updateContactGroups(selectedContactDetails!!.id, groupIds)
            }
        )
    }

    if (selectedCallLogDetails != null) {
        CallLogDetailsModal(
            log = selectedCallLogDetails!!,
            onDismiss = { viewModel.selectCallLog(null) },
            onDeleteLog = {
                viewModel.deleteCallLog(selectedCallLogDetails!!)
                viewModel.selectCallLog(null)
            },
            onPlaceCall = {
                viewModel.selectCallLog(null)
                viewModel.initiateCall(it)
            }
        )
    }

    if (showShieldSheet) {
        OxyShieldModal(
            viewModel = viewModel,
            onDismiss = { showShieldSheet = false }
        )
    }

    // Display transient call blocked notification
    blockedCallNotification?.let { msg ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Blocked",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = msg,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

// =================== FAVORITES TAB ===================
@Composable
fun FavoritesTab(
    favorites: List<Contact>,
    onSelectContact: (Contact) -> Unit,
    onCall: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Speed Dial",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (favorites.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = "No Favorites",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No speed dial contacts saved",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Toggle favorites in any contact details card",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(favorites) { contact ->
                    val color = remember(contact.profileColorHex) {
                        try {
                            Color(android.graphics.Color.parseColor(contact.profileColorHex))
                        } catch (e: Exception) {
                            Color(0xFF007FFF)
                        }
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectContact(contact) }
                            .testTag("fav_item_${contact.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Avatar initials
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = contact.name.take(2).uppercase(),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = contact.name,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = contact.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Call button inside Favorite card
                            IconButton(
                                onClick = { onCall(contact.phoneNumber) },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.size(36.dp).testTag("fav_call_btn_${contact.id}")
                            ) {
                                Icon(imageVector = Icons.Default.Call, contentDescription = "Quick dial", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// =================== RECENTS TAB ===================
@Composable
fun VoicemailItemCard(
    voicemail: Voicemail,
    onDelete: () -> Unit,
    onMarkRead: () -> Unit,
    onDial: (String) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playPercent by remember { mutableStateOf(0.0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (playPercent < 1.0f) {
                delay(100)
                playPercent += 0.05f
            }
            isPlaying = false
            playPercent = 0f
            onMarkRead() // Auto mark as read after simulated listening
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("voicemail_card_${voicemail.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (voicemail.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = if (!voicemail.isRead) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (voicemail.isRead) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (!voicemail.isRead) Icons.Default.Voicemail else Icons.Default.RecordVoiceOver,
                        contentDescription = "Voicemail",
                        tint = if (!voicemail.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = voicemail.callerName ?: voicemail.phoneNumber,
                            fontWeight = if (!voicemail.isRead) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val timeString = remember(voicemail.timestamp) {
                            SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(voicemail.timestamp))
                        }
                        Text(
                            text = timeString,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Visual Voicemail • ${voicemail.durationSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "OxyScribe AI Dual-Sim Transcription",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = voicemail.transcription,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                fontWeight = if (!voicemail.isRead) FontWeight.Medium else FontWeight.Normal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.size(36.dp).testTag("play_voicemail_btn_${voicemail.id}")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        LinearProgressIndicator(
                            progress = playPercent,
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isPlaying) "${(voicemail.durationSeconds * playPercent).toInt()}s" else "0:${voicemail.durationSeconds}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!voicemail.isRead) {
                            TextButton(onClick = onMarkRead, modifier = Modifier.testTag("mark_read_voicemail_btn_${voicemail.id}")) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Read", fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        TextButton(
                            onClick = { onDial(voicemail.phoneNumber) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("callback_voicemail_btn_${voicemail.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = "", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Callback", fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_voicemail_btn_${voicemail.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentsTab(
    callLogs: List<CallLogEntity>,
    voicemails: List<Voicemail>,
    onSelectLog: (CallLogEntity) -> Unit,
    onCall: (String) -> Unit,
    onDeleteVoicemail: (Voicemail) -> Unit,
    onMarkVoicemailRead: (Voicemail) -> Unit
) {
    var filterMode by remember { mutableStateOf("ALL") } // ALL, BLOCKED, VOICEMAIL

    val filteredLogs = remember(callLogs, filterMode) {
        when (filterMode) {
            "ALL" -> callLogs.filter { it.callType != "BLOCKED" }
            "BLOCKED" -> callLogs.filter { it.callType == "BLOCKED" }
            else -> emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Selection Filters
        ScrollableTabRow(
            selectedTabIndex = when (filterMode) {
                "ALL" -> 0
                "BLOCKED" -> 1
                else -> 2
            },
            containerColor = Color.Transparent,
            edgePadding = 16.dp,
            divider = {}
        ) {
            Tab(
                selected = filterMode == "ALL",
                onClick = { filterMode = "ALL" },
                modifier = Modifier.testTag("filter_all_calls_tab")
            ) {
                Text(text = "All Calls", modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold)
            }
            Tab(
                selected = filterMode == "BLOCKED",
                onClick = { filterMode = "BLOCKED" },
                modifier = Modifier.testTag("filter_blocked_calls_tab")
            ) {
                Text(text = "Blocked", modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold)
            }
            Tab(
                selected = filterMode == "VOICEMAIL",
                onClick = { filterMode = "VOICEMAIL" },
                modifier = Modifier.testTag("filter_voicemails_tab")
            ) {
                BadgedBox(
                    badge = {
                        val unreadCount = voicemails.count { !it.isRead }
                        if (unreadCount > 0) {
                            Badge { Text("$unreadCount") }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(text = "Voicemail", modifier = Modifier.padding(vertical = 14.dp), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Content Display
        if (filterMode == "VOICEMAIL") {
            if (voicemails.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Voicemail,
                            contentDescription = "No voicemails",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Inbox clear! No visual voicemails.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(voicemails) { vm ->
                        VoicemailItemCard(
                            voicemail = vm,
                            onDelete = { onDeleteVoicemail(vm) },
                            onMarkRead = { onMarkVoicemailRead(vm) },
                            onDial = onCall
                        )
                    }
                }
            }
        } else {
            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(
                            imageVector = if (filterMode == "BLOCKED") Icons.Default.Block else Icons.Default.CallMissedOutgoing,
                            contentDescription = "Clean Log",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (filterMode == "BLOCKED") "Excellent. No blocked calls to review." else "A clean slate! No recent calls.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLogs) { log ->
                        val dateString = remember(log.timestamp) {
                            SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(log.timestamp))
                        }

                        val typeColor = when (log.callType) {
                            "BLOCKED" -> MaterialTheme.colorScheme.error
                            "INCOMING" -> MaterialTheme.colorScheme.primary
                            "OUTGOING" -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.tertiary
                        }

                        val logIcon = when (log.callType) {
                            "BLOCKED" -> Icons.Default.Block
                            "INCOMING" -> Icons.Default.CallReceived
                            "OUTGOING" -> Icons.Default.CallMade
                            else -> Icons.Default.CallMissed
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLog(log) }
                                .testTag("call_log_item_${log.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(typeColor.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = logIcon,
                                        contentDescription = log.callType,
                                        tint = typeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = log.callerName ?: log.phoneNumber,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = if (log.callType == "MISSED") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (log.isRecorded) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "REC",
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$dateString • ${log.durationSeconds}s",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (log.isRecorded) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI Summarized",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                IconButton(
                                    onClick = { onCall(log.phoneNumber) },
                                    modifier = Modifier.testTag("dial_recents_btn_${log.id}")
                                ) {
                                    Icon(imageVector = Icons.Default.Call, contentDescription = "Redial", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =================== CONTACTS TAB ===================
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ContactsTab(
    contacts: List<Contact>,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onSelectContact: (Contact) -> Unit,
    groups: List<com.example.data.ContactGroup>,
    crossRefs: List<com.example.data.ContactGroupCrossRef>,
    onCreateGroup: (name: String, description: String?, colorHex: String) -> Unit,
    onDeleteGroup: (com.example.data.ContactGroup) -> Unit,
    onCallGroup: (com.example.data.ContactGroup, List<Contact>) -> Unit,
    onSendMessageToGroup: (com.example.data.ContactGroup, List<Contact>, String, (String) -> Unit, (Int) -> Unit) -> Unit
) {
    var selectedGroup: com.example.data.ContactGroup? by remember { mutableStateOf(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showSendMessageDialog: com.example.data.ContactGroup? by remember { mutableStateOf(null) }

    // Broadcast SMS dialog progress states
    var messageText by remember { mutableStateOf("") }
    var broadcastInProgress by remember { mutableStateOf(false) }
    var broadcastProgressText by remember { mutableStateOf("") }

    val filteredContactsByGroup = remember(contacts, crossRefs, selectedGroup) {
        if (selectedGroup == null) {
            contacts
        } else {
            val memberIds = crossRefs.filter { it.groupId == selectedGroup!!.id }.map { it.contactId }
            contacts.filter { it.id in memberIds }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // High-contrast Contacts Header Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Filter contacts list...") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search icon") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contact_list_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontally scrolling groups filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // "All" filter chip
                FilterChip(
                    selected = selectedGroup == null,
                    onClick = { selectedGroup = null },
                    label = { Text("All Contacts") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                // Render each group
                groups.forEach { group ->
                    val gColor = remember(group.colorHex) {
                        try { Color(android.graphics.Color.parseColor(group.colorHex)) } catch(e: Exception) { Color(0xFFFF5F1F) }
                    }
                    val isGroupSelected = selectedGroup?.id == group.id
                    FilterChip(
                        selected = isGroupSelected,
                        onClick = { selectedGroup = group },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(gColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(group.name)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = gColor.copy(alpha = 0.15f),
                            selectedLabelColor = gColor
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Create Group icon button
            IconButton(
                onClick = { showCreateGroupDialog = true },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .testTag("create_group_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Group",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Active Group Board
        if (selectedGroup != null) {
            val gColor = remember(selectedGroup!!.colorHex) {
                try { Color(android.graphics.Color.parseColor(selectedGroup!!.colorHex)) } catch(e: Exception) { Color(0xFFFF5F1F) }
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = gColor.copy(alpha = 0.05f)
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, gColor.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedGroup!!.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = gColor
                            )
                            if (!selectedGroup!!.description.isNullOrBlank()) {
                                Text(
                                    text = selectedGroup!!.description!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${filteredContactsByGroup.size} contacts matched",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        // Delete Group Button
                        IconButton(
                            onClick = {
                                onDeleteGroup(selectedGroup!!)
                                selectedGroup = null
                            },
                            modifier = Modifier.testTag("delete_selected_group")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Group",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Call Group
                        Button(
                            onClick = { onCallGroup(selectedGroup!!, filteredContactsByGroup) },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("call_group_action"),
                            colors = ButtonDefaults.buttonColors(containerColor = gColor),
                            enabled = filteredContactsByGroup.isNotEmpty()
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call Group", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        // Message Group
                        OutlinedButton(
                            onClick = { 
                                messageText = ""
                                showSendMessageDialog = selectedGroup 
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("message_group_action"),
                            border = BorderStroke(1.dp, gColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = gColor),
                            enabled = filteredContactsByGroup.isNotEmpty()
                        ) {
                            Icon(imageVector = Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Msg Group", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredContactsByGroup.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(text = "No matching contacts found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Alphabetical sections
                val grouped = filteredContactsByGroup.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
                grouped.forEach { (char, groupContacts) ->
                    item {
                        Text(
                            text = char.toString(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                    items(groupContacts) { contact ->
                        val color = remember(contact.profileColorHex) {
                            try {
                                Color(android.graphics.Color.parseColor(contact.profileColorHex))
                            } catch (e: Exception) {
                                Color(0xFF007FFF)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectContact(contact) }
                                .testTag("contact_list_item_${contact.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Contact avatar
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = contact.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1.0f)) {
                                    Text(text = contact.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (contact.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Favorite",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- CREATE GROUP MODAL DIALOG ---
    if (showCreateGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        val colorsPreset = listOf("#8A2BE2", "#0C7DFA", "#FF5F1F", "#00A36C", "#D4AF37")
        var selectedColor by remember { mutableStateOf(colorsPreset.first()) }

        BasicAlertDialog(
            onDismissRequest = { showCreateGroupDialog = false }
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Create Contact Group", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Group Name") },
                        placeholder = { Text("e.g. Work, Family, VIP") },
                        modifier = Modifier.fillMaxWidth().testTag("group_name_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("Description (Optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("group_desc_input"),
                        singleLine = false,
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Pick Accent Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        colorsPreset.forEach { colorHex ->
                            val colorVal = remember(colorHex) { Color(android.graphics.Color.parseColor(colorHex)) }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colorVal)
                                    .border(
                                        width = if (selectedColor == colorHex) 3.dp else 0.dp,
                                        color = if (selectedColor == colorHex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = colorHex }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCreateGroupDialog = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                if (groupName.isNotBlank()) {
                                    onCreateGroup(groupName.trim(), groupDesc.trim().ifEmpty { null }, selectedColor)
                                    showCreateGroupDialog = false
                                }
                            },
                            enabled = groupName.isNotBlank()
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }

    // --- BROADCAST GROUP MESSAGE DIALOG ---
    if (showSendMessageDialog != null) {
        val targetGroup = showSendMessageDialog!!
        val gColor = remember(targetGroup.colorHex) {
            try { Color(android.graphics.Color.parseColor(targetGroup.colorHex)) } catch(e: Exception) { Color(0xFFFF5F1F) }
        }

        BasicAlertDialog(
            onDismissRequest = { 
                if (!broadcastInProgress) {
                    showSendMessageDialog = null 
                }
            }
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Broadcast to ${targetGroup.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = gColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "This will simulate sending an individual SMS message to all ${filteredContactsByGroup.size} members in this group.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (broadcastInProgress) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = gColor)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = broadcastProgressText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            label = { Text("SMS Template Text") },
                            placeholder = { Text("e.g. Hi team, meeting starts now!") },
                            modifier = Modifier.fillMaxWidth().testTag("sms_broadcast_input_tf"),
                            minLines = 3,
                            maxLines = 5
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showSendMessageDialog = null },
                            enabled = !broadcastInProgress
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    broadcastInProgress = true
                                    onSendMessageToGroup(
                                        targetGroup,
                                        filteredContactsByGroup,
                                        messageText,
                                        { progress ->
                                            broadcastProgressText = progress
                                        },
                                        { count ->
                                            broadcastInProgress = false
                                            showSendMessageDialog = null
                                        }
                                    )
                                }
                            },
                            enabled = messageText.isNotBlank() && !broadcastInProgress,
                            colors = ButtonDefaults.buttonColors(containerColor = gColor)
                        ) {
                            Text("Broadcast")
                        }
                    }
                }
            }
        }
    }
}

// =================== KEYPAD TAB ===================
@Composable
fun KeypadTab(
    dialInput: String,
    filteredContacts: List<Contact>,
    onAppendDigit: (Char) -> Unit,
    onDeleteDigit: () -> Unit,
    onClearInput: () -> Unit,
    onPlaceCall: (String) -> Unit,
    onSelectContact: (Contact) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // 1. T9 Live Matches (above keypad)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (filteredContacts.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "Smart T9 Matches",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
                        )
                    }
                    items(filteredContacts) { contact ->
                        val color = remember(contact.profileColorHex) {
                            try {
                                Color(android.graphics.Color.parseColor(contact.profileColorHex))
                            } catch (e: Exception) {
                                Color(0xFF007FFF)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                .clickable { onSelectContact(contact) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = contact.name.take(1).uppercase(),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = contact.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(text = contact.phoneNumber, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onPlaceCall(contact.phoneNumber) }) {
                                Icon(imageVector = Icons.Default.Call, contentDescription = "Dial", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            } else if (dialInput.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No T9 Matches for '$dialInput'",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DialerSip,
                            contentDescription = "Ready to dial",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Start dialing to find contacts",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Numeric Input Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = dialInput,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                ),
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dialpad_display_text")
            )

            if (dialInput.isNotEmpty()) {
                IconButton(
                    onClick = onDeleteDigit,
                    modifier = Modifier.testTag("backspace_dialpad_btn")
                ) {
                    Icon(imageVector = Icons.Default.Backspace, contentDescription = "Backspace", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Anchored bottom 12-button Dialpad Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            val keyRows = listOf(
                listOf(Triple('1', " ", "1"), Triple('2', "A B C", "2"), Triple('3', "D E F", "3")),
                listOf(Triple('4', "G H I", "4"), Triple('5', "J K L", "5"), Triple('6', "M N O", "6")),
                listOf(Triple('7', "P Q R S", "7"), Triple('8', "T U V", "8"), Triple('9', "W X Y Z", "9")),
                listOf(Triple('*', "", "*"), Triple('0', "+", "0"), Triple('#', "", "#"))
            )

            keyRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowKeys.forEach { triple ->
                        DialpadButton(
                            digit = triple.first,
                            letters = triple.second,
                            tag = triple.third,
                            onAppend = onAppendDigit
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Large tactile call trigger button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left spacer / placeholder to center the green key
                Spacer(modifier = Modifier.width(72.dp))

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onPlaceCall(dialInput.ifBlank { "18005550199" }) } // Default simulation line if blank
                        .testTag("place_call_trigger"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Place Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Delete click placeholder or Clear all option on dialpad
                if (dialInput.isNotEmpty()) {
                    IconButton(
                        onClick = onClearInput,
                        modifier = Modifier
                            .padding(start = 20.dp)
                            .testTag("clear_dial_input_btn")
                    ) {
                        Text(
                            text = "Clear",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(72.dp))
                }
            }
        }
    }
}

@Composable
fun DialpadButton(
    digit: Char,
    letters: String,
    tag: String,
    onAppend: (Char) -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable { onAppend(digit) }
            .testTag("dialpad_btn_$tag"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
