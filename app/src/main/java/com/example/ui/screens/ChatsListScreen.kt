package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatFolder
import com.example.data.ChatThread
import com.example.data.UiState
import com.example.ui.components.DisappearingChip
import com.example.ui.components.EmptyChatsState
import com.example.ui.components.WaslAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.LocalWaslColors

@Composable
fun ChatsListScreen(
    chatsState: UiState<List<ChatThread>>,
    currentUserId: String,
    currentUserPhotoUrl: String? = null,
    selectedFolder: ChatFolder,
    searchQuery: String,
    focusMode: Boolean,
    vaultUnlocked: Boolean,
    hasVaultPin: Boolean,
    onSelectFolder: (ChatFolder) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleFocusMode: () -> Unit,
    onOpenVaultRequest: () -> Unit,
    onLockVaultAgain: () -> Unit,
    onOpenChat: (ChatThread) -> Unit,
    onOpenNewChatDialog: () -> Unit,
    onOpenNewGroupDialog: () -> Unit,
    onRetry: () -> Unit = {}
) {
    var showSearch by remember { mutableStateOf(false) }
    val waslColors = LocalWaslColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Gradient Top Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نبض",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (focusMode) "وضع التركيز مفعّل • إشعارات هادئة" else "محادثاتك الفورية والذكية",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (focusMode) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = onToggleFocusMode,
                            modifier = Modifier.testTag("toggle_focus_mode_button")
                        ) {
                            Icon(
                                imageVector = if (focusMode) Icons.Rounded.Bedtime else Icons.Outlined.DarkMode,
                                contentDescription = "وضع التركيز الهادئ",
                                tint = if (focusMode) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) onSearchChange("")
                            },
                            modifier = Modifier.testTag("toggle_search_button")
                        ) {
                            Icon(
                                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "بحث في المحادثات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenNewGroupDialog,
                            modifier = Modifier.testTag("new_group_header_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = "مجموعة جديدة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("ابحث بالاسم أو نص الرسالة...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("search_chats_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smart Folders Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ChatFolder.entries) { folder ->
                            val isSelected = selectedFolder == folder
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (folder == ChatFolder.VAULT && !vaultUnlocked) {
                                        onOpenVaultRequest()
                                    } else {
                                        onSelectFolder(folder)
                                    }
                                },
                                label = { Text(folder.labelAr, style = MaterialTheme.typography.labelMedium) },
                                leadingIcon = if (folder == ChatFolder.VAULT) {
                                    {
                                        Icon(
                                            imageVector = if (vaultUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("folder_chip_${folder.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Quiet Focus Banner
            AnimatedVisibility(visible = focusMode) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "وضع التركيز الهادئ نشط — تم إخفاء شارات التنبيه المزعجة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Vault Unlocked Banner
            AnimatedVisibility(visible = selectedFolder == ChatFolder.VAULT && vaultUnlocked) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "الخزنة السرية مفتوحة الآن",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "قفل",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLockVaultAgain() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("lock_vault_now_button")
                        )
                    }
                }
            }

            // Chat List Content
            when (chatsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = chatsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.testTag("retry_chats_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة المحاولة")
                        }
                    }
                }
                is UiState.Success -> {
                    val query = searchQuery.trim().lowercase()
                    val filtered = remember(chatsState.data, selectedFolder, query, vaultUnlocked, currentUserId) {
                        chatsState.data.filter { chat ->
                            val matchesFolder = when (selectedFolder) {
                                ChatFolder.ALL -> !chat.locked
                                ChatFolder.UNREAD -> !chat.locked && chat.unreadCount > 0
                                ChatFolder.GROUPS -> !chat.locked && chat.chatType == "group"
                                ChatFolder.PINNED -> !chat.locked && chat.pinned
                                ChatFolder.VAULT -> chat.locked && vaultUnlocked
                            }
                            val displayTitle = chat.resolvedTitle(currentUserId)
                            val matchesQuery = query.isBlank() ||
                                displayTitle.lowercase().contains(query) ||
                                chat.title.lowercase().contains(query) ||
                                chat.lastMessageText.lowercase().contains(query)
                            matchesFolder && matchesQuery
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyChatsState(
                            title = when (selectedFolder) {
                                ChatFolder.VAULT -> "الخزنة السرية فارغة"
                                ChatFolder.GROUPS -> "لا توجد مجموعات بعد"
                                ChatFolder.UNREAD -> "لا توجد رسائل غير مقروءة"
                                ChatFolder.PINNED -> "لا توجد محادثات مثبتة"
                                else -> "ابدأ أول محادثة على نبض"
                            },
                            subtitle = if (selectedFolder == ChatFolder.VAULT && !hasVaultPin) {
                                "عيّن رمز PIN من الإعدادات لحماية محادثاتك الخاصة."
                            } else {
                                "أضف صديقاً عبر رمز نبض الخاص به أو أنشئ مجموعة جديدة."
                            },
                            primaryLabel = if (selectedFolder == ChatFolder.GROUPS) "إنشاء مجموعة" else "محادثة جديدة",
                            onPrimaryClick = if (selectedFolder == ChatFolder.GROUPS) onOpenNewGroupDialog else onOpenNewChatDialog,
                            secondaryLabel = if (selectedFolder != ChatFolder.GROUPS) "إنشاء مجموعة" else null,
                            onSecondaryClick = if (selectedFolder != ChatFolder.GROUPS) onOpenNewGroupDialog else null
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { chat ->
                                ChatListCard(
                                    chat = chat,
                                    currentUserId = currentUserId,
                                    currentUserPhotoUrl = currentUserPhotoUrl,
                                    focusMode = focusMode,
                                    unreadBadgeColor = waslColors.unreadBadge,
                                    onClick = { onOpenChat(chat) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gradient Coral-Indigo FAB
        FloatingActionButton(
            onClick = onOpenNewChatDialog,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "محادثة جديدة",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ChatListCard(
    chat: ChatThread,
    currentUserId: String,
    currentUserPhotoUrl: String?,
    focusMode: Boolean,
    unreadBadgeColor: Color,
    onClick: () -> Unit
) {
    val displayTitle = chat.resolvedTitle(currentUserId)
    val displayPhotoUrl = chat.resolvedPhotoUrl(currentUserId, currentUserPhotoUrl)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (chat.pinned) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("chat_item_${chat.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaslAvatar(
                title = displayTitle,
                chatType = chat.chatType,
                photoUrl = displayPhotoUrl,
                size = 54.dp,
                showOnlineDot = chat.chatType == "saved" || chat.chatType == "direct",
                accentHex = chat.accentColorHex
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (chat.locked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "مقفلة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(15.dp)
                        )
                    }
                    if (chat.pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "مثبتة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(15.dp)
                        )
                    }
                    Text(
                        text = formatTimeShort(chat.lastMessageAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!focusMode && chat.unreadCount > 0) unreadBadgeColor
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.lastMessageText.ifBlank { "لا توجد رسائل بعد" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    DisappearingChip(seconds = chat.disappearingSeconds)
                    if (!focusMode && chat.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(unreadBadgeColor, MaterialTheme.colorScheme.primary)
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
