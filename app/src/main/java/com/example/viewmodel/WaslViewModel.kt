package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarUploadHelper
import com.example.data.ChatFolder
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.HubItemEntry
import com.example.data.PreferencesManager
import com.example.data.RecordedVoiceClip
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserCodeIndex
import com.example.data.UserProfile
import com.example.data.WaslRepository
import com.example.data.WaslSettings
import com.example.data.formatFirestoreError
import com.example.ui.theme.WaslPalette
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WaslViewModel(
    private val repository: WaslRepository,
    private val preferencesManager: PreferencesManager,
    private val avatarUploadHelper: AvatarUploadHelper,
    val currentUserId: String,
    private val currentFirebaseUser: FirebaseUser?
) : ViewModel() {

    private val _selectedFolder = MutableStateFlow(ChatFolder.ALL)
    val selectedFolder: StateFlow<ChatFolder> = _selectedFolder.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val _profileBootstrapState = MutableStateFlow<UiState<Unit>>(UiState.Loading)
    val profileBootstrapState: StateFlow<UiState<Unit>> = _profileBootstrapState.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    val fallbackShareCode: String = repository.buildShareCode(currentUserId)

    val firebaseDisplayName: String? =
        currentFirebaseUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentFirebaseUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }

    val firebasePhotoUrl: String? =
        currentFirebaseUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }

    val settings: StateFlow<WaslSettings> = preferencesManager.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = WaslSettings()
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> = _retryTrigger
        .flatMapLatest {
            repository.observeUserProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { emit(unwrapStreamError(it, "تعذر تحميل الملف الشخصي")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatsState: StateFlow<UiState<List<ChatThread>>> = _retryTrigger
        .flatMapLatest {
            repository.observeChats(currentUserId)
                .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
                .catch { emit(unwrapStreamError(it, "تعذر تحميل المحادثات")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val statusesState: StateFlow<UiState<List<StatusUpdate>>> = _retryTrigger
        .flatMapLatest {
            repository.observeStatuses(currentUserId)
                .map<List<StatusUpdate>, UiState<List<StatusUpdate>>> { UiState.Success(it) }
                .catch { emit(unwrapStreamError(it, "تعذر تحميل الحالات")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(chatId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { emit(unwrapStreamError(it, "تعذر تحميل الرسائل")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Aggregate interactive polls, checklists, and reminders across all user chats
    val hubItemsState: StateFlow<List<HubItemEntry>> = chatsState
        .flatMapLatest { state ->
            val chats = (state as? UiState.Success)?.data.orEmpty()
            if (chats.isEmpty()) {
                flowOf(emptyList())
            } else {
                val flows = chats.take(15).map { chat ->
                    repository.observeMessages(chat.id, currentUserId)
                        .map { messages ->
                            messages.filter {
                                it.messageType == "poll" || it.messageType == "checklist" || it.messageType == "reminder"
                            }.map { HubItemEntry(chat.id, chat.resolvedTitle(currentUserId), it) }
                        }
                        .catch { err ->
                            val fsErr = generateSequence(err) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsErr == null && err is CancellationException) throw err
                            emit(emptyList())
                        }
                }
                combine(flows) { arrays ->
                    arrays.flatMap { it }
                        .sortedByDescending { it.message.createdAt?.toDate()?.time ?: 0L }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        retryAccountSetup(refreshStreams = false)
    }

    fun retryAccountSetup(refreshStreams: Boolean = true) {
        if (refreshStreams) {
            _retryTrigger.value += 1
        }
        val user = currentFirebaseUser
        if (user == null) {
            val msg = "جلسة تسجيل الدخول غير متاحة — يرجى تسجيل الخروج وإعادة الدخول"
            _profileBootstrapState.value = UiState.Error(msg)
            _toastEvents.tryEmit(msg)
            return
        }
        _profileBootstrapState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.ensureUserProfileAndSavedChat(user)
            result.onSuccess {
                _profileBootstrapState.value = UiState.Success(Unit)
            }.onFailure { err ->
                val formatted = formatFirestoreError(err, "حدث خطأ أثناء تهيئة الحساب")
                _profileBootstrapState.value = UiState.Error(formatted)
                _toastEvents.tryEmit(formatted)
            }
        }
    }

    private fun unwrapStreamError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error: ${error.message}", error)
        return UiState.Error(formatFirestoreError(error, fallback))
    }

    private fun myDisplayName(): String {
        val profileName = (userProfileState.value as? UiState.Success)?.data?.displayName
        return profileName?.takeIf { it.isNotBlank() }
            ?: firebaseDisplayName
            ?: "مستخدم نبض"
    }

    fun currentPhotoUrl(): String? =
        (userProfileState.value as? UiState.Success)?.data?.photoUrl?.takeIf { it.isNotBlank() }
            ?: firebasePhotoUrl

    private fun myPhotoUrl(): String? = currentPhotoUrl()

    // --- UI Navigation & Filters ---

    fun selectFolder(folder: ChatFolder) {
        _selectedFolder.value = folder
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openChat(chatId: String) {
        _activeChatId.value = chatId
    }

    fun closeChat() {
        _activeChatId.value = null
    }

    fun unlockVault(pin: String): Boolean {
        val ok = preferencesManager.verifyPin(pin, settings.value.vaultPinHash)
        if (ok) {
            _vaultUnlocked.value = true
            _selectedFolder.value = ChatFolder.VAULT
        } else {
            _toastEvents.tryEmit("رمز PIN غير صحيح")
        }
        return ok
    }

    fun lockVaultAgain() {
        _vaultUnlocked.value = false
        if (_selectedFolder.value == ChatFolder.VAULT) {
            _selectedFolder.value = ChatFolder.ALL
        }
    }

    // --- Preferences ---

    fun setPalette(palette: WaslPalette) {
        viewModelScope.launch { preferencesManager.setPalette(palette) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDarkTheme(enabled) }
    }

    fun toggleFocusMode() {
        val next = !settings.value.focusMode
        viewModelScope.launch {
            preferencesManager.setFocusMode(next)
            _toastEvents.tryEmit(if (next) "تم تفعيل وضع التركيز الهادئ 🌙" else "تم إيقاف وضع التركيز")
        }
    }

    fun saveVaultPin(pin: String, unlockAfterSave: Boolean = false) {
        viewModelScope.launch {
            preferencesManager.setVaultPin(pin)
            if (unlockAfterSave && pin.isNotBlank()) {
                _vaultUnlocked.value = true
                _selectedFolder.value = ChatFolder.VAULT
            }
            _toastEvents.tryEmit(if (pin.isBlank()) "تم إزالة رمز الخزنة" else "تم حفظ رمز الخزنة السرية 🔐")
        }
    }

    // --- Profile & Contacts ---

    fun updateProfile(
        displayName: String,
        about: String,
        selectedPhotoUri: Uri? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (_isSavingProfile.value) return
        val cleanName = displayName.trim()
        if (cleanName.isBlank()) {
            val msg = "يرجى إدخال الاسم الظاهر"
            onComplete(false, msg)
            return
        }
        val code = (userProfileState.value as? UiState.Success)?.data?.waslCode
            ?.takeIf { it.isNotBlank() }
            ?: fallbackShareCode
        viewModelScope.launch {
            _isSavingProfile.value = true
            try {
                var uploadedPhotoUrl: String? = null
                if (selectedPhotoUri != null) {
                    val uploadResult = avatarUploadHelper.uploadAvatar(currentUserId, selectedPhotoUri)
                    uploadResult.onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر رفع الصورة الشخصية إلى Firebase Storage"
                        _toastEvents.tryEmit(msg)
                        onComplete(false, msg)
                        return@launch
                    }
                    uploadedPhotoUrl = uploadResult.getOrNull()
                }
                repository.updateUserProfile(cleanName, about, code, newPhotoUrl = uploadedPhotoUrl)
                    .onSuccess {
                        _profileBootstrapState.value = UiState.Success(Unit)
                        val successMsg = if (uploadedPhotoUrl != null) {
                            "تم تحديث الاسم والصورة الشخصية بنجاح"
                        } else {
                            "تم تحديث ملفك الشخصي بنجاح"
                        }
                        _toastEvents.tryEmit(successMsg)
                        onComplete(true, null)
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر حفظ الملف الشخصي"
                        _toastEvents.tryEmit(msg)
                        onComplete(false, msg)
                    }
            } finally {
                _isSavingProfile.value = false
            }
        }
    }

    fun startChatByCode(code: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val lookup = repository.findUserByCode(code)
            lookup.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "تعذر البحث عن الرمز")
                return@launch
            }
            val found = lookup.getOrNull()
            if (found == null) {
                _toastEvents.tryEmit("لم يتم العثور على مستخدم بهذا الرمز")
                return@launch
            }
            repository.createOrOpenDirectChat(myDisplayName(), myPhotoUrl(), found)
                .onSuccess { chatId ->
                    _activeChatId.value = chatId
                    onOpened(chatId)
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر بدء المحادثة") }
        }
    }

    fun createGroup(title: String, description: String, disappearingSec: Long, inviteCode: String) {
        viewModelScope.launch {
            val extra = mutableListOf<UserCodeIndex>()
            if (inviteCode.isNotBlank()) {
                val found = repository.findUserByCode(inviteCode).getOrNull()
                if (found != null && found.userId != currentUserId) {
                    extra.add(found)
                }
            }
            repository.createGroupChat(title, description, myDisplayName(), myPhotoUrl(), extra, disappearingSec)
                .onSuccess { chatId ->
                    _activeChatId.value = chatId
                    _toastEvents.tryEmit("تم إنشاء المجموعة بنجاح")
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر إنشاء المجموعة") }
        }
    }

    fun addMemberByCode(chat: ChatThread, code: String) {
        viewModelScope.launch {
            val found = repository.findUserByCode(code).getOrNull()
            if (found == null) {
                _toastEvents.tryEmit("لم يتم العثور على المستخدم")
                return@launch
            }
            repository.addMemberToGroup(chat, found)
                .onSuccess { _toastEvents.tryEmit("تمت إضافة ${found.displayName}") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر إضافة العضو") }
        }
    }

    // --- Chat Settings ---

    fun togglePinChat(chat: ChatThread) {
        viewModelScope.launch {
            repository.updateChatSetting(chat.id, mapOf("pinned" to !chat.pinned))
                .onSuccess { _toastEvents.tryEmit(if (!chat.pinned) "تم تثبيت المحادثة" else "تم إلغاء التثبيت") }
        }
    }

    fun toggleLockChat(chat: ChatThread) {
        if (!chat.locked && !settings.value.hasVaultPin) {
            _toastEvents.tryEmit("عيّن رمز الخزنة السرية من الإعدادات أولاً")
            return
        }
        viewModelScope.launch {
            repository.updateChatSetting(chat.id, mapOf("locked" to !chat.locked))
                .onSuccess {
                    _toastEvents.tryEmit(if (!chat.locked) "نُقلت إلى الخزنة السرية 🔐" else "أُخرجت من الخزنة")
                }
        }
    }

    fun setDisappearingTimer(chat: ChatThread, seconds: Long) {
        viewModelScope.launch {
            repository.updateChatSetting(chat.id, mapOf("disappearingSeconds" to seconds))
                .onSuccess {
                    val label = if (seconds == 0L) "تم إيقاف اختفاء الرسائل" else "تم تفعيل مؤقت الاختفاء ⏳"
                    _toastEvents.tryEmit(label)
                }
        }
    }

    fun pinMessage(chat: ChatThread, message: ChatMessage) {
        viewModelScope.launch {
            repository.updateChatSetting(
                chat.id,
                mapOf(
                    "pinnedMessageId" to message.id.take(128),
                    "pinnedMessageText" to message.text.take(240)
                )
            ).onSuccess { _toastEvents.tryEmit("تم تثبيت الرسالة أعلى المحادثة") }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(chatId)
                .onSuccess {
                    if (_activeChatId.value == chatId) _activeChatId.value = null
                    _toastEvents.tryEmit("تم حذف المحادثة")
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر الحذف") }
        }
    }

    // --- Message Actions ---

    fun sendText(chat: ChatThread, text: String, replyTo: ChatMessage?) {
        viewModelScope.launch {
            repository.sendTextMessage(chat, myDisplayName(), text, replyTo)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل الإرسال") }
        }
    }

    fun sendPoll(chat: ChatThread, question: String, options: List<String>) {
        viewModelScope.launch {
            repository.sendPollMessage(chat, myDisplayName(), question, options)
                .onSuccess { _toastEvents.tryEmit("تم إرسال الاستطلاع 📊") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل إرسال الاستطلاع") }
        }
    }

    fun sendChecklist(chat: ChatThread, title: String, items: List<String>) {
        viewModelScope.launch {
            repository.sendChecklistMessage(chat, myDisplayName(), title, items)
                .onSuccess { _toastEvents.tryEmit("تم إرسال قائمة المهام ✅") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل الإرسال") }
        }
    }

    fun sendVoiceNote(chat: ChatThread, clip: RecordedVoiceClip) {
        viewModelScope.launch {
            repository.sendVoiceMessage(chat, myDisplayName(), clip)
                .onSuccess { _toastEvents.tryEmit("تم إرسال الملاحظة الصوتية 🎙️") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل الإرسال") }
        }
    }

    fun sendReminder(chat: ChatThread, text: String, dueLabel: String) {
        viewModelScope.launch {
            repository.sendReminderMessage(chat, myDisplayName(), text, dueLabel)
                .onSuccess { _toastEvents.tryEmit("تم حفظ التذكير ⏰") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل الإرسال") }
        }
    }

    fun toggleReaction(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch { repository.toggleReaction(chatId, message, emoji) }
    }

    fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch { repository.votePoll(chatId, message, optionIndex) }
    }

    fun toggleChecklistItem(chatId: String, message: ChatMessage, itemId: String) {
        viewModelScope.launch { repository.toggleChecklistItem(chatId, message, itemId) }
    }

    fun toggleStar(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.toggleStarMessage(chatId, message)
                .onSuccess { _toastEvents.tryEmit(if (!message.starred) "تمت إضافة نجمة للرسالة ⭐" else "تمت إزالة النجمة") }
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(chatId, messageId)
                .onSuccess { _toastEvents.tryEmit("تم حذف الرسالة") }
        }
    }

    // --- Statuses ---

    fun publishStatus(text: String, bgIndex: Int, moodEmoji: String) {
        val viewerUids = (chatsState.value as? UiState.Success)?.data
            ?.flatMap { it.memberUids }
            ?.distinct()
            ?: listOf(currentUserId)
        viewModelScope.launch {
            repository.createStatus(myDisplayName(), myPhotoUrl(), text, bgIndex, moodEmoji, viewerUids)
                .onSuccess { _toastEvents.tryEmit("تم نشر حالتك بنجاح ✨") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر نشر الحالة") }
        }
    }

    fun markStatusViewed(status: StatusUpdate) {
        viewModelScope.launch { repository.markStatusViewed(status) }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess { _toastEvents.tryEmit("تم حذف الحالة") }
        }
    }

    private companion object {
        const val TAG = "WaslVM"
    }
}
