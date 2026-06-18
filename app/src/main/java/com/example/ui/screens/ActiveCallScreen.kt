package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DialerViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ActiveCallScreen(
    viewModel: DialerViewModel
) {
    val number by viewModel.activeCallNumber.collectAsState()
    val name by viewModel.activeCallName.collectAsState()
    val callDuration by viewModel.callDuration.collectAsState()
    val isRecording by viewModel.isCallRecording.collectAsState()
    val isMuted by viewModel.isCallMuted.collectAsState()
    val isSpeaker by viewModel.isCallSpeaker.collectAsState()
    val isTranslateEnabled by viewModel.isAITranslationEnabled.collectAsState()
    val targetLanguage by viewModel.translationLanguage.collectAsState()
    val liveTranscript by viewModel.liveTranscript.collectAsState()
    val liveSubtitles by viewModel.liveSubtitles.collectAsState()
    val isConferenceCall by viewModel.isConferenceCall.collectAsState()
    val conferenceParticipants by viewModel.conferenceParticipants.collectAsState()

    // Format stopwatch
    val formattedTime = remember(callDuration) {
        val mins = callDuration / 60
        val secs = callDuration % 60
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }

    var showLanguageDropdown by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    // Scroll to bottom of transcripts as they appear
    LaunchedEffect(liveTranscript.size) {
        if (liveTranscript.isNotEmpty()) {
            coroutineScope.launch {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
        }
    }

    // Modern Deep Obsidian flowing background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F1015),
                        Color(0xFF050508)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(30.dp))

            // Pulse wave indicator for active calls
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (isRecording) Color(0xFFEB0028).copy(alpha = 0.12f)
                        else Color(0xFF007FFF).copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.FiberManualRecord else Icons.Default.Call,
                    contentDescription = null,
                    tint = if (isRecording) Color(0xFFEB0028) else Color(0xFF007FFF),
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Callee Name & Number (or Conference participants list)
            if (isConferenceCall) {
                Text(
                    text = "Group Conference",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                // Group participants chips cards
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    conferenceParticipants.forEach { (participantName, status) ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (status == "Connected") Color(0xFF007FFF).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (status == "Connected") Color(0xFF007FFF).copy(alpha = 0.3f) else Color.White.copy(alpha = 0.1f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (status == "Connected") Color(0xFF00FF66)
                                            else Color(0xFFFFCC00)
                                        )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = participantName,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "($status)",
                                    color = if (status == "Connected") Color(0xFF00FF66) else Color.White.copy(alpha = 0.5f),
                                    fontSize = 12.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = name ?: "External Line",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.6f),
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ticking Stopwatch with blink indicator if recording
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    val pulseAlpha by rememberInfiniteTransition().animateFloat(
                        initialValue = 0.2f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        )
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEB0028).copy(alpha = pulseAlpha))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "REC",
                        color = Color(0xFFEB0028),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Light
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Subtitle Display Area for Real-time Call Translation
            AnimatedVisibility(
                visible = isTranslateEnabled && liveSubtitles != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF00E5FF).copy(alpha = 0.08f))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Translation logo",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Live $targetLanguage Translation Subtitle",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = liveSubtitles ?: "",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Real-time scrolling transcript viewer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                if (liveTranscript.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Awaiting call connection...",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        liveTranscript.forEach { turn ->
                            val isMe = turn.first == "You"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 240.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 12.dp,
                                                topEnd = 12.dp,
                                                bottomStart = if (isMe) 12.dp else 2.dp,
                                                bottomEnd = if (isMe) 2.dp else 12.dp
                                            )
                                        )
                                        .background(
                                            if (isMe) Color(0xFF007FFF).copy(alpha = 0.15f)
                                            else Color.White.copy(alpha = 0.07f)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = turn.first,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = if (isMe) Color(0xFF007FFF) else Color(0xFF00E5FF)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = turn.second, fontSize = 13.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Calling Actions Grid - Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CallActionChip(
                    icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = if (isMuted) "Unmute" else "Mute",
                    active = isMuted,
                    onClick = { viewModel.toggleCallMuted() }
                )

                CallActionChip(
                    icon = Icons.Default.GridOn,
                    label = "Keypad",
                    active = false,
                    onClick = { viewModel.triggerSoftHaptic() }
                )

                CallActionChip(
                    icon = if (isSpeaker) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                    label = "Speaker",
                    active = isSpeaker,
                    onClick = { viewModel.toggleCallSpeaker() }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Calling Actions Grid - Row 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Built-in Call Recording
                CallActionChip(
                    icon = Icons.Default.FiberManualRecord,
                    label = if (isRecording) "Recording..." else "Record Call",
                    active = isRecording,
                    activeColor = Color(0xFFEB0028),
                    onClick = { viewModel.toggleCallRecording() }
                )

                // Real-time Translate
                Box {
                    CallActionChip(
                        icon = Icons.Default.Translate,
                        label = if (isTranslateEnabled) "AI Trans ($targetLanguage)" else "AI Translate",
                        active = isTranslateEnabled,
                        activeColor = Color(0xFF00E5FF),
                        onClick = { viewModel.toggleTranslate() },
                        onLongClick = { showLanguageDropdown = true }
                    )

                    DropdownMenu(
                        expanded = showLanguageDropdown,
                        onDismissRequest = { showLanguageDropdown = false },
                        modifier = Modifier.background(Color(0xFF1C1D24))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Spanish", color = Color.White) },
                            onClick = {
                                viewModel.setTranslationLanguage("Spanish")
                                showLanguageDropdown = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("German", color = Color.White) },
                            onClick = {
                                viewModel.setTranslationLanguage("German")
                                showLanguageDropdown = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("French", color = Color.White) },
                            onClick = {
                                viewModel.setTranslationLanguage("French")
                                showLanguageDropdown = false
                            }
                        )
                    }
                }

                // AI Summarization dynamic helper tag
                CallActionChip(
                    icon = Icons.Default.AutoAwesome,
                    label = "AI Summarizer",
                    active = isRecording, // Active automatically if recording to summarize on end
                    activeColor = Color(0xFF9E00FF),
                    onClick = {
                        viewModel.triggerSoftHaptic()
                        if (!isRecording) {
                            // Turn on recording automatically to generate summary
                            viewModel.toggleCallRecording()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Hang Up button
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEB0028))
                    .clickable { viewModel.hangUpCall() }
                    .testTag("hang_up_call_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "Hang Up call",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = Color(0xFF007FFF),
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(90.dp)
    ) {
        val resolvedBg = if (active) activeColor else Color.White.copy(alpha = 0.08f)
        val resolvedIconTint = if (active) Color.White else Color.White.copy(alpha = 0.8f)

        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(resolvedBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = resolvedIconTint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (active) activeColor else Color.White.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
