package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.RecordedVoiceClip
import com.example.data.UiState
import com.example.data.VoiceAudioHelper
import com.example.ui.components.CreateChecklistDialog
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.CreateReminderDialog
import com.example.ui.components.DisappearingChip
import com.example.ui.components.DisappearingTimerDialog
import com.example.ui.components.NewChatByCodeDialog
import com.example.ui.components.WaslAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.LocalWaslColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    chat: ChatThread,
    currentUserId: String,
    currentUserPhotoUrl: String? = null,
    darkTheme: Boolean,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSendText: (String, ChatMessage?) -> Unit,
    onSendPoll: (String, List<String>) -> Unit,
    onSendChecklist: (String, List<String>) -> Unit,
    onSendVoiceNote: (RecordedVoiceClip) -> Unit,
    onSendReminder: (String, String) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onToggleChecklistItem: (ChatMessage, String) -> Unit,
    onToggleStar: (ChatMessage) -> Unit,
    onPinMessage: (ChatMessage) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onTogglePinChat: () -> Unit,
    onToggleLockChat: () -> Unit,
    onSetDisappearing: (Long) -> Unit,
    onAddMemberByCode: (String) -> Unit,
    onDeleteChat: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val waslColors = LocalWaslColors.current
    val audioHelper = remember(context) { VoiceAudioHelper(context) }
    DisposableEffect(Unit) { onDispose { audioHelper.release() } }

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showChecklistDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingElapsed by remember { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingElapsed = 0L
            while (isRecording) {
                delay(1000L)
                recordingElapsed++
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecording = audioHelper.startRecording()
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val wallpaperPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_chat_wallpaper)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(waslColors.chatCanvas)
            .imePadding()
    ) {
        // Custom Indigo-styled Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                val headerTitle = chat.resolvedTitle(currentUserId)
                val headerPhoto = chat.resolvedPhotoUrl(currentUserId, currentUserPhotoUrl)
                WaslAvatar(
                    title = headerTitle,
                    chatType = chat.chatType,
                    photoUrl = headerPhoto,
                    size = 40.dp,
                    accentHex = chat.accentColorHex
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (chat.chatType) {
                                "saved" -> "مساحتك الخاصة"
                                "group" -> "${chat.memberUids.size} أعضاء"
                                else -> "متصل الآن"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = waslColors.onlineDot
                        )
                        DisappearingChip(seconds = chat.disappearingSeconds)
                    }
                }
                IconButton(
                    onClick = { showTimerDialog = true },
                    modifier = Modifier.testTag("chat_timer_button")
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "مؤقت الاختفاء",
                        tint = if (chat.disappearingSeconds > 0L) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("chat_more_menu_button")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "خيارات المحادثة")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (chat.pinned) "إلغاء تثبيت المحادثة" else "تثبيت المحادثة") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                            onClick = { showMenu = false; onTogglePinChat() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (chat.locked) "إخراج من الخزنة السرية" else "قفل في الخزنة السرية") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            onClick = { showMenu = false; onToggleLockChat() }
                        )
                        if (chat.chatType == "group" && chat.creatorId == currentUserId) {
                            DropdownMenuItem(
                                text = { Text("إضافة عضو برمز نبض") },
                                leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                                onClick = { showMenu = false; showAddMemberDialog = true }
                            )
                        }
                        if (chat.creatorId == currentUserId && chat.chatType != "saved") {
                            DropdownMenuItem(
                                text = { Text("حذف المحادثة", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = { showMenu = false; onDeleteChat() }
                            )
                        }
                    }
                }
            }
        }

        // Pinned Message Banner
        AnimatedVisibility(visible = !chat.pinnedMessageText.isNullOrBlank()) {
            Surface(
                color = waslColors.pinnedBanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = chat.pinnedMessageText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Wallpaper + Message List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!darkTheme) {
                AsyncImage(
                    model = R.drawable.img_chat_wallpaper,
                    contentDescription = null,
                    placeholder = wallpaperPainter,
                    error = wallpaperPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.65f)
                )
            }

            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            val resolvedSender = chat.memberNames[msg.senderId]?.takeIf { it.isNotBlank() } ?: msg.senderName
                            MessageBubble(
                                message = msg,
                                resolvedSenderName = resolvedSender,
                                isMine = isMine,
                                currentUserId = currentUserId,
                                isPlayingVoice = playingMessageId == msg.id,
                                onLongPress = { selectedMessage = msg },
                                onVotePoll = { idx -> onVotePoll(msg, idx) },
                                onToggleChecklist = { itemId -> onToggleChecklistItem(msg, itemId) },
                                onToggleVoice = {
                                    val path = msg.voiceLocalPath
                                    if (!path.isNullOrBlank()) {
                                        val started = audioHelper.togglePlayback(path) {
                                            playingMessageId = null
                                        }
                                        playingMessageId = if (started) msg.id else null
                                    }
                                },
                                onReactionClick = { emoji -> onToggleReaction(msg, emoji) }
                            )
                        }
                    }
                }
            }
        }

        // Reply Preview Bar
        AnimatedVisibility(visible = replyTarget != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Reply,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val replySender = replyTarget?.let { target ->
                            chat.memberNames[target.senderId]?.takeIf { it.isNotBlank() } ?: target.senderName
                        }.orEmpty()
                        Text(
                            text = "رد على $replySender",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = replyTarget?.text.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { replyTarget = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إلغاء الرد")
                    }
                }
            }
        }

        // Bottom Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "جاري تسجيل ملاحظة صوتية... ${recordingElapsed} ث",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        audioHelper.stopRecordingAndDiscard()
                        isRecording = false
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف التسجيل", tint = MaterialTheme.colorScheme.error)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                val clip = audioHelper.stopRecordingAndSave()
                                isRecording = false
                                if (clip != null) onSendVoiceNote(clip)
                            }
                            .testTag("stop_send_voice_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Stop, contentDescription = "إيقاف وإرسال", tint = Color.White)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = { showAttachSheet = true },
                        modifier = Modifier.testTag("attach_feature_button")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "إضافة استطلاع أو مهام أو تذكير",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { if (it.length <= 2000) inputText = it },
                        placeholder = { Text("اكتب رسالتك...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        color = if (inputText.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (inputText.isNotBlank()) {
                                    val msg = inputText
                                    val rep = replyTarget
                                    inputText = ""
                                    replyTarget = null
                                    onSendText(msg, rep)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        isRecording = audioHelper.startRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("send_or_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (inputText.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                                contentDescription = if (inputText.isNotBlank()) "إرسال" else "تسجيل صوتي",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Quick Actions Bottom Sheet
    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("❤️", "👍", "😂", "🔥", "😮", "🎉").forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(msg, emoji)
                                    selectedMessage = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                ActionRow(Icons.Rounded.Reply, "رد على الرسالة") {
                    replyTarget = msg
                    selectedMessage = null
                }
                ActionRow(Icons.Rounded.PushPin, "تثبيت أعلى المحادثة") {
                    onPinMessage(msg)
                    selectedMessage = null
                }
                ActionRow(Icons.Rounded.Star, if (msg.starred) "إزالة النجمة" else "تمييز بنجمة") {
                    onToggleStar(msg)
                    selectedMessage = null
                }
                if (msg.senderId == currentUserId) {
                    ActionRow(Icons.Rounded.Delete, "حذف الرسالة", isDestructive = true) {
                        onDeleteMessage(msg)
                        selectedMessage = null
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Rich Attach Features Sheet (Polls, Checklists, Reminders, Timer)
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "ميزات نبض التفاعلية",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                ActionRow(Icons.Rounded.Poll, "استطلاع رأي مباشر") {
                    showAttachSheet = false; showPollDialog = true
                }
                ActionRow(Icons.Rounded.CheckBox, "قائمة مهام مشتركة") {
                    showAttachSheet = false; showChecklistDialog = true
                }
                ActionRow(Icons.Rounded.Alarm, "تذكير بوقت محدد") {
                    showAttachSheet = false; showReminderDialog = true
                }
                ActionRow(Icons.Rounded.Timer, "مؤقت اختفاء الرسائل") {
                    showAttachSheet = false; showTimerDialog = true
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onSubmit = { q, opts -> showPollDialog = false; onSendPoll(q, opts) }
        )
    }
    if (showChecklistDialog) {
        CreateChecklistDialog(
            onDismiss = { showChecklistDialog = false },
            onSubmit = { title, items -> showChecklistDialog = false; onSendChecklist(title, items) }
        )
    }
    if (showReminderDialog) {
        CreateReminderDialog(
            onDismiss = { showReminderDialog = false },
            onSubmit = { text, due -> showReminderDialog = false; onSendReminder(text, due) }
        )
    }
    if (showTimerDialog) {
        DisappearingTimerDialog(
            currentSeconds = chat.disappearingSeconds,
            onDismiss = { showTimerDialog = false },
            onSelect = { sec -> showTimerDialog = false; onSetDisappearing(sec) }
        )
    }
    if (showAddMemberDialog) {
        NewChatByCodeDialog(
            onDismiss = { showAddMemberDialog = false },
            onStartChat = { code -> showAddMemberDialog = false; onAddMemberByCode(code) }
        )
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    resolvedSenderName: String,
    isMine: Boolean,
    currentUserId: String,
    isPlayingVoice: Boolean,
    onLongPress: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onReactionClick: (String) -> Unit
) {
    val waslColors = LocalWaslColors.current
    val bubbleColor = if (isMine) waslColors.outgoingBubble else waslColors.incomingBubble
    val contentColor = if (isMine) waslColors.outgoingText else waslColors.incomingText
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            tonalElevation = if (isMine) 0.dp else 1.dp,
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .combinedClickable(onClick = {}, onLongClick = onLongPress)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                if (!isMine) {
                    Text(
                        text = resolvedSenderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quoted Reply Preview
                if (!message.replyToText.isNullOrBlank()) {
                    Surface(
                        color = contentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = message.replyToSender.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when (message.messageType) {
                    "poll" -> PollBubbleContent(message, currentUserId, contentColor, onVotePoll)
                    "checklist" -> ChecklistBubbleContent(message, contentColor, onToggleChecklist)
                    "voice" -> VoiceBubbleContent(message, contentColor, isPlayingVoice, onToggleVoice)
                    "reminder" -> ReminderBubbleContent(message, contentColor)
                    else -> Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = contentColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (message.expiresAtEpochMs != null && message.expiresAtEpochMs > 0L) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = "رسالة مختفية",
                            tint = contentColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    if (message.starred) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = "مميزة بنجمة",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = formatTimeShort(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.74f)
                    )
                    if (isMine) {
                        Icon(
                            Icons.Rounded.DoneAll,
                            contentDescription = "تم الإرسال",
                            tint = contentColor.copy(alpha = 0.86f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Reaction Pills
        if (message.reactions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp)
            ) {
                message.reactions.forEach { (emoji, uids) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (currentUserId in uids) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onReactionClick(emoji) }
                    ) {
                        Text(
                            text = "$emoji ${uids.size}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PollBubbleContent(
    message: ChatMessage,
    currentUserId: String,
    contentColor: Color,
    onVote: (Int) -> Unit
) {
    val options = message.pollOptions.orEmpty()
    val votes = message.pollVotes.orEmpty()
    val totalVotes = votes.size.coerceAtLeast(1)
    val myChoice = votes[currentUserId]?.toInt()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Poll, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("استطلاع رأي", style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.8f))
        }
        Text(
            text = message.pollQuestion ?: message.text,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold
        )
        options.forEachIndexed { idx, label ->
            val count = votes.values.count { it.toInt() == idx }
            val ratio = if (votes.isEmpty()) 0f else count.toFloat() / totalVotes
            val selected = myChoice == idx
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = contentColor.copy(alpha = if (selected) 0.22f else 0.1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onVote(idx) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Row {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = contentColor,
                        trackColor = contentColor.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }
        Text(
            text = "إجمالي الأصوات: ${votes.size}",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.78f)
        )
    }
}

@Composable
private fun ChecklistBubbleContent(
    message: ChatMessage,
    contentColor: Color,
    onToggleItem: (String) -> Unit
) {
    val items = message.parsedChecklist()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckBox, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
        }
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleItem(item.id) }
            ) {
                Checkbox(
                    checked = item.done,
                    onCheckedChange = { onToggleItem(item.id) }
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                )
            }
        }
    }
}

@Composable
private fun VoiceBubbleContent(
    message: ChatMessage,
    contentColor: Color,
    isPlaying: Boolean,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "تشغيل الملاحظة الصوتية",
                tint = contentColor
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            listOf(10, 18, 24, 14, 28, 20, 12, 22, 16, 26, 12, 18).forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isPlaying && idx % 2 == 0) contentColor
                            else contentColor.copy(alpha = 0.55f)
                        )
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${message.voiceDurationSec ?: 0}ث",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor
        )
    }
}

@Composable
private fun ReminderBubbleContent(
    message: ChatMessage,
    contentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = message.reminderLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor
        )
    }
}
