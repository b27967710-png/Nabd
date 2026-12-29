package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.ui.components.NewChatByCodeDialog
import com.example.ui.components.NewGroupDialog
import com.example.ui.components.VaultPinDialog
import com.example.viewmodel.WaslViewModel

private data class WaslTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val waslTabs = listOf(
    WaslTab("الدردشات", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "tab_chats"),
    WaslTab("الحالات", Icons.Rounded.DonutLarge, Icons.Outlined.DonutLarge, "tab_updates"),
    WaslTab("المهام", Icons.Rounded.CheckBox, Icons.Outlined.CheckBox, "tab_hub"),
    WaslTab("الإعدادات", Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
)

@Composable
fun MainAppScreen(
    viewModel: WaslViewModel,
    onSignOut: () -> Unit
) {
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val profileBootstrapState by viewModel.profileBootstrapState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val hubItems by viewModel.hubItemsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()

    val currentProfile = (profileState as? UiState.Success)?.data
    val myDisplayName = currentProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: viewModel.firebaseDisplayName
    val myPhotoUrl = currentProfile?.photoUrl?.takeIf { it.isNotBlank() }
        ?: viewModel.firebasePhotoUrl

    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var showVaultUnlockDialog by remember { mutableStateOf(false) }
    var showVaultSetupDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val activeChat = remember(chatsState, activeChatId) {
        val list = (chatsState as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == activeChatId }
    }

    // If a chat is open, render full-screen ChatRoomScreen
    if (activeChat != null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { chatInnerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(chatInnerPadding)
            ) {
                ChatRoomScreen(
                    chat = activeChat,
                    currentUserId = viewModel.currentUserId,
                    currentUserPhotoUrl = myPhotoUrl,
                    darkTheme = settings.darkTheme,
                    messagesState = activeMessagesState,
                    onBack = { viewModel.closeChat() },
                    onSendText = { text, reply -> viewModel.sendText(activeChat, text, reply) },
                    onSendPoll = { q, opts -> viewModel.sendPoll(activeChat, q, opts) },
                    onSendChecklist = { t, items -> viewModel.sendChecklist(activeChat, t, items) },
                    onSendVoiceNote = { clip -> viewModel.sendVoiceNote(activeChat, clip) },
                    onSendReminder = { text, due -> viewModel.sendReminder(activeChat, text, due) },
                    onToggleReaction = { msg, emoji -> viewModel.toggleReaction(activeChat.id, msg, emoji) },
                    onVotePoll = { msg, idx -> viewModel.votePoll(activeChat.id, msg, idx) },
                    onToggleChecklistItem = { msg, itemId -> viewModel.toggleChecklistItem(activeChat.id, msg, itemId) },
                    onToggleStar = { msg -> viewModel.toggleStar(activeChat.id, msg) },
                    onPinMessage = { msg -> viewModel.pinMessage(activeChat, msg) },
                    onDeleteMessage = { msg -> viewModel.deleteMessage(activeChat.id, msg.id) },
                    onTogglePinChat = { viewModel.togglePinChat(activeChat) },
                    onToggleLockChat = { viewModel.toggleLockChat(activeChat) },
                    onSetDisappearing = { sec -> viewModel.setDisappearingTimer(activeChat, sec) },
                    onAddMemberByCode = { code -> viewModel.addMemberByCode(activeChat, code) },
                    onDeleteChat = { viewModel.deleteChat(activeChat.id) }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        waslTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        waslTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        0 -> ChatsListScreen(
                            chatsState = chatsState,
                            currentUserId = viewModel.currentUserId,
                            currentUserPhotoUrl = myPhotoUrl,
                            selectedFolder = selectedFolder,
                            searchQuery = searchQuery,
                            focusMode = settings.focusMode,
                            vaultUnlocked = vaultUnlocked,
                            hasVaultPin = settings.hasVaultPin,
                            onSelectFolder = viewModel::selectFolder,
                            onSearchChange = viewModel::updateSearchQuery,
                            onToggleFocusMode = viewModel::toggleFocusMode,
                            onOpenVaultRequest = {
                                if (settings.hasVaultPin) {
                                    showVaultUnlockDialog = true
                                } else {
                                    showVaultSetupDialog = true
                                }
                            },
                            onLockVaultAgain = viewModel::lockVaultAgain,
                            onOpenChat = { chat -> viewModel.openChat(chat.id) },
                            onOpenNewChatDialog = { showNewChatDialog = true },
                            onOpenNewGroupDialog = { showNewGroupDialog = true },
                            onRetry = { viewModel.retryAccountSetup(refreshStreams = true) }
                        )
                        1 -> UpdatesScreen(
                            currentUserId = viewModel.currentUserId,
                            currentUserName = myDisplayName,
                            currentUserPhotoUrl = myPhotoUrl,
                            statusesState = statusesState,
                            onPublishStatus = viewModel::publishStatus,
                            onMarkViewed = viewModel::markStatusViewed,
                            onDeleteStatus = viewModel::deleteStatus
                        )
                        2 -> HubTasksScreen(
                            hubItems = hubItems,
                            onOpenChatId = { chatId -> viewModel.openChat(chatId) },
                            onGoToChats = { selectedTab = 0 }
                        )
                        3 -> SettingsScreen(
                            profileState = profileState,
                            profileBootstrapState = profileBootstrapState,
                            fallbackShareCode = viewModel.fallbackShareCode,
                            firebaseDisplayName = viewModel.firebaseDisplayName,
                            firebasePhotoUrl = viewModel.firebasePhotoUrl,
                            isSavingProfile = isSavingProfile,
                            settings = settings,
                            onRetrySetup = { viewModel.retryAccountSetup(refreshStreams = true) },
                            onSelectPalette = viewModel::setPalette,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onToggleFocusMode = viewModel::toggleFocusMode,
                            onUpdateProfile = viewModel::updateProfile,
                            onSaveVaultPin = viewModel::saveVaultPin,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        NewChatByCodeDialog(
            onDismiss = { showNewChatDialog = false },
            onStartChat = { code ->
                showNewChatDialog = false
                viewModel.startChatByCode(code) {}
            }
        )
    }

    if (showNewGroupDialog) {
        NewGroupDialog(
            onDismiss = { showNewGroupDialog = false },
            onCreateGroup = { title, desc, sec, invite ->
                showNewGroupDialog = false
                viewModel.createGroup(title, desc, sec, invite)
            }
        )
    }

    if (showVaultUnlockDialog) {
        VaultPinDialog(
            title = "فتح الخزنة السرية",
            subtitle = "أدخل رمز الخزنة المكون من 4 أرقام لإظهار المحادثات المقفلة.",
            confirmLabel = "فتح",
            onDismiss = { showVaultUnlockDialog = false },
            onSubmit = { pin ->
                if (viewModel.unlockVault(pin)) {
                    showVaultUnlockDialog = false
                }
            }
        )
    }

    if (showVaultSetupDialog) {
        VaultPinDialog(
            title = "إعداد رمز الخزنة السرية",
            subtitle = "اختر رمزاً من 4 أرقام لحماية محادثاتك الخاصة وإخفائها عن القائمة الرئيسية.",
            confirmLabel = "تفعيل",
            onDismiss = { showVaultSetupDialog = false },
            onSubmit = { pin ->
                showVaultSetupDialog = false
                viewModel.saveVaultPin(pin, unlockAfterSave = true)
            }
        )
    }
}
