package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.ui.components.WaslAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.LocalWaslColors
import com.example.ui.theme.StatusGradients
import kotlinx.coroutines.delay

@Composable
fun UpdatesScreen(
    currentUserId: String,
    currentUserName: String? = null,
    currentUserPhotoUrl: String? = null,
    statusesState: UiState<List<StatusUpdate>>,
    onPublishStatus: (String, Int, String) -> Unit,
    onMarkViewed: (StatusUpdate) -> Unit,
    onDeleteStatus: (String) -> Unit
) {
    var showComposer by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusUpdate?>(null) }
    val waslColors = LocalWaslColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الحالات",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "شارك لحظتك مع جهات اتصالك لمدة 24 ساعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showComposer = true },
                    modifier = Modifier.testTag("create_status_header_button")
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "نشر حالة جديدة",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        when (statusesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(statusesState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val statuses = statusesState.data
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Horizontal Story Rings Strip
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                AddStatusBubble(onClick = { showComposer = true })
                            }
                            items(statuses, key = { it.id }) { status ->
                                val seen = currentUserId in status.viewedByUids
                                val pair = StatusGradients[status.bgPaletteIndex.toInt().coerceIn(0, StatusGradients.lastIndex)]
                                val avatarUrl = if (status.ownerId == currentUserId) {
                                    currentUserPhotoUrl?.takeIf { it.isNotBlank() } ?: status.ownerPhotoUrl
                                } else {
                                    status.ownerPhotoUrl
                                }
                                val labelName = if (status.ownerId == currentUserId) {
                                    "حالتي"
                                } else {
                                    status.ownerName
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onMarkViewed(status)
                                            viewingStatus = status
                                        }
                                        .padding(4.dp)
                                ) {
                                    Box(modifier = Modifier.size(62.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    width = 3.dp,
                                                    brush = if (seen) Brush.linearGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.outlineVariant,
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        )
                                                    ) else Brush.linearGradient(
                                                        listOf(waslColors.storyRingStart, waslColors.storyRingEnd)
                                                    ),
                                                    shape = CircleShape
                                                )
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(pair.first, pair.second))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!avatarUrl.isNullOrBlank()) {
                                                WaslAvatar(
                                                    title = status.ownerName,
                                                    photoUrl = avatarUrl,
                                                    size = 52.dp
                                                )
                                            } else {
                                                Text(status.moodEmoji, style = MaterialTheme.typography.titleMedium)
                                            }
                                        }
                                        if (!avatarUrl.isNullOrBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(status.moodEmoji, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = labelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Feature tip card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("✨", style = MaterialTheme.typography.titleMedium)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "خصوصية ذكية للحالات",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "تظهر حالاتك تلقائياً فقط لك وللأشخاص داخل محادثاتك وتختفي بعد 24 ساعة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    // Status Feed Cards
                    if (statuses.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("🌈", style = MaterialTheme.typography.displaySmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "لا توجد حالات حالياً",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "انشر أول حالة ملونة مع تعبير مزاجي الآن",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { showComposer = true },
                                        modifier = Modifier.testTag("publish_first_status_button")
                                    ) {
                                        Text("نشر حالة جديدة")
                                    }
                                }
                            }
                        }
                    } else {
                        items(statuses, key = { "card_${it.id}" }) { status ->
                            val pair = StatusGradients[status.bgPaletteIndex.toInt().coerceIn(0, StatusGradients.lastIndex)]
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        onMarkViewed(status)
                                        viewingStatus = status
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                        .padding(18.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val cardAvatarUrl = if (status.ownerId == currentUserId) {
                                                currentUserPhotoUrl?.takeIf { it.isNotBlank() } ?: status.ownerPhotoUrl
                                            } else {
                                                status.ownerPhotoUrl
                                            }
                                            WaslAvatar(
                                                title = if (status.ownerId == currentUserId) {
                                                    currentUserName?.takeIf { it.isNotBlank() } ?: status.ownerName
                                                } else {
                                                    status.ownerName
                                                },
                                                photoUrl = cardAvatarUrl,
                                                size = 34.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${status.moodEmoji}  ${if (status.ownerId == currentUserId) "حالتك" else status.ownerName}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = formatTimeShort(status.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                            if (status.ownerId == currentUserId) {
                                                IconButton(
                                                    onClick = { onDeleteStatus(status.id) },
                                                    modifier = Modifier.testTag("delete_status_${status.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "حذف الحالة",
                                                        tint = Color.White.copy(alpha = 0.9f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = status.text,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "المشاهدات: ${status.viewedByUids.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        CreateStatusDialog(
            onDismiss = { showComposer = false },
            onPublish = { text, bg, mood ->
                showComposer = false
                onPublishStatus(text, bg, mood)
            }
        )
    }

    viewingStatus?.let { status ->
        val viewerPhoto = if (status.ownerId == currentUserId) {
            currentUserPhotoUrl?.takeIf { it.isNotBlank() } ?: status.ownerPhotoUrl
        } else {
            status.ownerPhotoUrl
        }
        val viewerName = if (status.ownerId == currentUserId) {
            currentUserName?.takeIf { it.isNotBlank() } ?: status.ownerName
        } else {
            status.ownerName
        }
        StatusStoryViewerDialog(
            status = status,
            resolvedOwnerName = viewerName,
            resolvedOwnerPhotoUrl = viewerPhoto,
            onDismiss = { viewingStatus = null }
        )
    }
}

@Composable
private fun AddStatusBubble(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("add_status_bubble")
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = "إضافة حالة",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("أضف حالة", style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun CreateStatusDialog(
    onDismiss: () -> Unit,
    onPublish: (String, Int, String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var bgIndex by remember { mutableIntStateOf(0) }
    var mood by remember { mutableStateOf("✨") }
    val moods = listOf("✨", "🚀", "☕", "🎧", "🌙", "🔥", "💙")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نشر حالة ملونة", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val pair = StatusGradients[bgIndex]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (text.isBlank()) "$mood اكتب رسالتك هنا..." else "$mood $text",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 400) text = it },
                    label = { Text("نص الحالة") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_text_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusGradients.forEachIndexed { idx, colors ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(colors.first, colors.second)))
                                .border(
                                    width = if (idx == bgIndex) 3.dp else 0.dp,
                                    color = if (idx == bgIndex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { bgIndex = idx }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(moods) { em ->
                        Surface(
                            shape = CircleShape,
                            color = if (mood == em) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { mood = em }
                        ) {
                            Text(em, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(text, bgIndex, mood) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("publish_status_confirm_button")
            ) {
                Text("نشر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun StatusStoryViewerDialog(
    status: StatusUpdate,
    resolvedOwnerName: String,
    resolvedOwnerPhotoUrl: String?,
    onDismiss: () -> Unit
) {
    var progress by remember { mutableStateOf(0f) }
    val pair = StatusGradients[status.bgPaletteIndex.toInt().coerceIn(0, StatusGradients.lastIndex)]

    LaunchedEffect(status.id) {
        val steps = 50
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(100L)
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(pair.first, pair.second)))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WaslAvatar(
                        title = resolvedOwnerName,
                        photoUrl = resolvedOwnerPhotoUrl,
                        size = 38.dp
                    )
                    Text(
                        text = resolvedOwnerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(status.moodEmoji, style = MaterialTheme.typography.displaySmall)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = status.text,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
