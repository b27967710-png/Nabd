package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ChatFolder(val labelAr: String) {
    ALL("الكل"),
    UNREAD("غير مقروءة"),
    GROUPS("المجموعات"),
    PINNED("المثبتة"),
    VAULT("الخزنة السرية")
}

enum class DisappearingOption(val seconds: Long, val labelAr: String, val shortLabel: String) {
    OFF(0L, "إيقاف الاختفاء", "عادي"),
    ONE_MINUTE(60L, "بعد دقيقة واحدة", "1 د"),
    ONE_HOUR(3600L, "بعد ساعة واحدة", "1 س"),
    ONE_DAY(86400L, "بعد 24 ساعة", "24 س");

    companion object {
        fun fromSeconds(sec: Long): DisappearingOption =
            entries.firstOrNull { it.seconds == sec } ?: OFF
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val about: String = "متاح الآن على نبض",
    val waslCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserCodeIndex(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    val waslCode: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val chatType: String = "direct",
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberPhotos: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val disappearingSeconds: Long = 0L,
    val pinned: Boolean = false,
    val locked: Boolean = false,
    val unreadCount: Long = 0L,
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val accentColorHex: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTitle(currentUserId: String): String {
        if (chatType == "direct") {
            val otherUid = memberUids.firstOrNull { it != currentUserId }
            val otherName = otherUid?.let { memberNames[it] }?.takeIf { it.isNotBlank() }
            if (otherName != null) return otherName
        }
        return title
    }

    fun resolvedPhotoUrl(currentUserId: String, myPhotoUrl: String?): String? {
        return when (chatType) {
            "saved" -> myPhotoUrl?.takeIf { it.isNotBlank() }
            "direct" -> {
                val otherUid = memberUids.firstOrNull { it != currentUserId }
                otherUid?.let { memberPhotos[it] }?.takeIf { it.isNotBlank() }
            }
            else -> null
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ChecklistItem(
    val id: String = "",
    val label: String = "",
    val done: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "label" to label,
        "done" to done
    )

    companion object {
        fun fromAny(raw: Any?): ChecklistItem? {
            val map = raw as? Map<*, *> ?: return null
            val id = map["id"] as? String ?: return null
            val label = map["label"] as? String ?: return null
            val done = map["done"] as? Boolean ?: false
            return ChecklistItem(id = id, label = label, done = done)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollVotes: Map<String, Long>? = null,
    val checklistItems: List<Map<String, Any>>? = null,
    val voiceDurationSec: Long? = null,
    val voiceLocalPath: String? = null,
    val reminderLabel: String? = null,
    val expiresAtEpochMs: Long? = null,
    val starred: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedChecklist(): List<ChecklistItem> =
        checklistItems.orEmpty().mapNotNull { ChecklistItem.fromAny(it) }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val exp = expiresAtEpochMs ?: return false
        return exp > 0L && nowMs >= exp
    }
}

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerPhotoUrl: String? = null,
    val text: String = "",
    val bgPaletteIndex: Long = 0L,
    val moodEmoji: String = "✨",
    val viewerUids: List<String> = emptyList(),
    val viewedByUids: List<String> = emptyList(),
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class HubItemEntry(
    val chatId: String,
    val chatTitle: String,
    val message: ChatMessage
)
