package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

class WaslRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً")

    fun buildShareCode(uid: String): String = generateWaslCode(uid)

    private fun generateWaslCode(uid: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02X".format(it) }.take(6)
        return "WSL-$hex"
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)

    private fun compactMap(raw: Map<String, Any?>): Map<String, Any> =
        raw.filterValues { it != null }.mapValues { it.value!! }

    // --- Observers (First-party snapshots() + ServerTimestampBehavior.ESTIMATE) ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.GET, path, userId) }
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> {
        val path = "chats"
        return db.collection("chats")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<ChatThread> { it.pinned }
                            .thenByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
                    )
            }
            .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
    }

    fun observeMessages(chatId: String, userId: String): Flow<List<ChatMessage>> {
        val path = "chats/$chatId/messages"
        return db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.isExpired() }
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
    }

    fun observeStatuses(userId: String): Flow<List<StatusUpdate>> {
        val path = "statuses"
        val now = System.currentTimeMillis()
        return db.collection("statuses")
            .whereArrayContains("viewerUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > now }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Initial Bootstrap ---

    suspend fun ensureUserProfileAndSavedChat(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val displayName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "مستخدم نبض").take(80)
        val email = (user.email ?: "").take(160)
        val googlePhotoUrl = user.photoUrl?.toString()?.take(1000)?.takeIf { it.isNotBlank() }
        val waslCode = generateWaslCode(uid)

        var firstError: Exception? = null
        var profileAbout = "متاح الآن على نبض ✨"
        var profileDisplayName = displayName
        var profilePhotoUrl: String? = googlePhotoUrl

        // Step 1: Ensure private profile document users/{uid}
        try {
            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val profilePayload = compactMap(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "email" to email,
                        "photoUrl" to googlePhotoUrl,
                        "about" to profileAbout,
                        "waslCode" to waslCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                userRef.set(profilePayload).await()
            } else {
                profileAbout = (existingUser.getString("about")?.takeIf { it.isNotBlank() } ?: profileAbout).take(160)
                profileDisplayName = (existingUser.getString("displayName")?.takeIf { it.isNotBlank() } ?: displayName).take(80)
                profilePhotoUrl = existingUser.getString("photoUrl")?.take(1000)?.takeIf { it.isNotBlank() } ?: googlePhotoUrl
                val existingCode = existingUser.getString("waslCode").orEmpty()
                if (existingCode.isBlank()) {
                    userRef.update(
                        mapOf(
                            "waslCode" to waslCode,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            if (firstError == null) firstError = IllegalStateException(
                formatFirestoreError(e, "تعذر تهيئة الملف الشخصي"),
                e
            )
        }

        // Step 2: Ensure public code lookup document user_codes/{waslCode}
        try {
            val codeRef = db.collection("user_codes").document(waslCode)
            val existingCodeDoc = codeRef.get().await()
            if (!existingCodeDoc.exists()) {
                val codePayload = compactMap(
                    mapOf(
                        "userId" to uid,
                        "displayName" to profileDisplayName,
                        "about" to profileAbout,
                        "photoUrl" to profilePhotoUrl,
                        "waslCode" to waslCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                codeRef.set(codePayload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "user_codes/$waslCode")
            if (firstError == null) firstError = IllegalStateException(
                formatFirestoreError(e, "تعذر تسجيل معرّف WSL في السحابة"),
                e
            )
        }

        // Step 3: Ensure personal saved notes chat
        try {
            val savedChatId = sanitizeId("saved_$uid")
            val savedChatRef = db.collection("chats").document(savedChatId)
            val existingSaved = savedChatRef.get().await()
            if (!existingSaved.exists()) {
                val savedPhotos = profilePhotoUrl?.let { mapOf(uid to it) }
                val savedPayload = compactMap(
                    mapOf(
                        "title" to "ملاحظاتي المحفوظة",
                        "description" to "مساحتك الخاصة للرسائل، المهام، الاستطلاعات، والتذكيرات.",
                        "chatType" to "saved",
                        "creatorId" to uid,
                        "memberUids" to listOf(uid),
                        "memberNames" to mapOf(uid to profileDisplayName),
                        "memberPhotos" to savedPhotos,
                        "lastMessageText" to "مرحباً بك في نبض! جرّب إرسال استطلاع أو قائمة مهام.",
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "disappearingSeconds" to 0L,
                        "pinned" to true,
                        "locked" to false,
                        "unreadCount" to 0L,
                        "accentColorHex" to "#4338CA",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                savedChatRef.set(savedPayload).await()

                val welcomeMsgRef = savedChatRef.collection("messages").document("welcome_note")
                welcomeMsgRef.set(
                    compactMap(
                        mapOf(
                            "chatId" to savedChatId,
                            "senderId" to uid,
                            "senderName" to profileDisplayName,
                            "memberUids" to listOf(uid),
                            "text" to "أهلاً بك في مساحتك الخاصة على نبض! من زر الإرفاق بالأسفل يمكنك إنشاء استطلاع رأي، قائمة مهام تفاعلية، تذكير، أو تسجيل ملاحظة صوتية.",
                            "messageType" to "text",
                            "reactions" to mapOf("✨" to listOf(uid)),
                            "starred" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/saved_$uid")
            if (firstError == null) firstError = IllegalStateException(
                formatFirestoreError(e, "تعذر إنشاء محادثة الملاحظات المحفوظة"),
                e
            )
        }

        return firstError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    // --- Profile & Directory ---

    suspend fun updateUserProfile(
        displayName: String,
        about: String,
        waslCode: String,
        newPhotoUrl: String? = null
    ): Result<String?> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val uid = user.uid
        val cleanName = displayName.trim().take(80)
        val cleanAbout = about.trim().take(160)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("الاسم مطلوب"))
        val resolvedCode = waslCode.trim().uppercase().ifBlank { generateWaslCode(uid) }
        val cleanNewPhoto = newPhotoUrl?.trim()?.take(1000)?.takeIf { it.isNotBlank() }
        val googlePhotoFallback = user.photoUrl?.toString()?.take(1000)?.takeIf { it.isNotBlank() }
        val email = (user.email ?: "").take(160)
        return try {
            requireUserId()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val existingPhoto = userSnap.getString("photoUrl")?.take(1000)?.takeIf { it.isNotBlank() }
            val resolvedPhotoUrl = cleanNewPhoto ?: existingPhoto ?: googlePhotoFallback

            if (userSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "waslCode" to resolvedCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNewPhoto != null) {
                    updates["photoUrl"] = cleanNewPhoto
                }
                userRef.update(updates).await()
            } else {
                userRef.set(
                    compactMap(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "email" to email,
                            "photoUrl" to resolvedPhotoUrl,
                            "about" to cleanAbout,
                            "waslCode" to resolvedCode,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }

            val codeRef = db.collection("user_codes").document(resolvedCode)
            val codeSnap = codeRef.get().await()
            if (codeSnap.exists()) {
                val codeUpdates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedPhotoUrl != null) {
                    codeUpdates["photoUrl"] = resolvedPhotoUrl
                }
                codeRef.update(codeUpdates).await()
            } else {
                codeRef.set(
                    compactMap(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "about" to cleanAbout,
                            "photoUrl" to resolvedPhotoUrl,
                            "waslCode" to resolvedCode,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }

            // Best-effort sync of updated displayName & photoUrl into existing chats and statuses
            propagateProfileToChats(uid, cleanName, resolvedPhotoUrl)
            propagateProfileToStatuses(uid, cleanName, resolvedPhotoUrl)

            Result.success(resolvedPhotoUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(IllegalStateException(formatFirestoreError(e, "تعذر تحديث الملف الشخصي"), e))
        }
    }

    private suspend fun propagateProfileToChats(
        uid: String,
        displayName: String,
        photoUrl: String?
    ) {
        try {
            val chatDocs = db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (doc in chatDocs.documents) {
                try {
                    val rawNames = doc.get("memberNames") as? Map<*, *>
                    val updatedNames = mutableMapOf<String, String>()
                    rawNames?.forEach { (k, v) ->
                        if (k is String && v is String) updatedNames[k] = v
                    }
                    val nameChanged = updatedNames[uid] != displayName
                    if (nameChanged) {
                        updatedNames[uid] = displayName
                    }

                    val rawPhotos = doc.get("memberPhotos") as? Map<*, *>
                    val updatedPhotos = mutableMapOf<String, String>()
                    rawPhotos?.forEach { (k, v) ->
                        if (k is String && v is String) updatedPhotos[k] = v
                    }
                    val photoChanged = photoUrl != null && updatedPhotos[uid] != photoUrl
                    if (photoChanged && photoUrl != null) {
                        updatedPhotos[uid] = photoUrl
                    }

                    if (nameChanged || photoChanged) {
                        val payload = mutableMapOf<String, Any>(
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (nameChanged) payload["memberNames"] = updatedNames
                        if (photoChanged) payload["memberPhotos"] = updatedPhotos
                        doc.reference.update(payload).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("WaslRepository", "Skipped chat profile sync for ${doc.id}: ${e.message}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("WaslRepository", "Failed querying chats for profile sync: ${e.message}")
        }
    }

    private suspend fun propagateProfileToStatuses(
        uid: String,
        displayName: String,
        photoUrl: String?
    ) {
        try {
            val statusDocs = db.collection("statuses")
                .whereArrayContains("viewerUids", uid)
                .get()
                .await()
            for (doc in statusDocs.documents) {
                if (doc.getString("ownerId") != uid) continue
                try {
                    val nameChanged = doc.getString("ownerName") != displayName
                    val photoChanged = photoUrl != null && doc.getString("ownerPhotoUrl") != photoUrl
                    if (nameChanged || photoChanged) {
                        val payload = mutableMapOf<String, Any>(
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (nameChanged) payload["ownerName"] = displayName
                        if (photoChanged && photoUrl != null) payload["ownerPhotoUrl"] = photoUrl
                        doc.reference.update(payload).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("WaslRepository", "Skipped status profile sync for ${doc.id}: ${e.message}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("WaslRepository", "Failed querying statuses for profile sync: ${e.message}")
        }
    }

    suspend fun findUserByCode(rawCode: String): Result<UserCodeIndex?> {
        val normalized = rawCode.trim().uppercase()
        if (!normalized.matches(Regex("^[A-Z0-9\\-]{6,20}$"))) {
            return Result.failure(IllegalArgumentException("الرمز غير صالح، مثلاً: WSL-AB12CD"))
        }
        return try {
            requireUserId()
            val snap = db.collection("user_codes").document(normalized).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(UserCodeIndex::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "user_codes/$normalized")
            Result.failure(e)
        }
    }

    // --- Chats ---

    suspend fun createOrOpenDirectChat(
        myName: String,
        myPhotoUrl: String?,
        target: UserCodeIndex
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        if (target.userId == uid) {
            return Result.success(sanitizeId("saved_$uid"))
        }
        val sortedPair = listOf(uid, target.userId).sorted()
        val chatId = sanitizeId("dm_${sortedPair[0].take(18)}_${sortedPair[1].take(18)}")
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val memberPhotos = buildMap<String, String> {
                    myPhotoUrl?.take(1000)?.takeIf { it.isNotBlank() }?.let { put(uid, it) }
                    target.photoUrl?.take(1000)?.takeIf { it.isNotBlank() }?.let { put(target.userId, it) }
                }.takeIf { it.isNotEmpty() }
                val payload = compactMap(
                    mapOf(
                        "title" to target.displayName.take(80).ifBlank { "محادثة" },
                        "description" to target.about.take(240).ifBlank { null },
                        "chatType" to "direct",
                        "creatorId" to uid,
                        "memberUids" to sortedPair,
                        "memberNames" to mapOf(uid to myName.take(80), target.userId to target.displayName.take(80)),
                        "memberPhotos" to memberPhotos,
                        "lastMessageText" to "بدأت محادثة جديدة على نبض",
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "disappearingSeconds" to 0L,
                        "pinned" to false,
                        "locked" to false,
                        "unreadCount" to 0L,
                        "accentColorHex" to "#7C3AED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                ref.set(payload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        title: String,
        description: String,
        myName: String,
        myPhotoUrl: String? = null,
        extraMembers: List<UserCodeIndex> = emptyList(),
        disappearingSeconds: Long = 0L
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("أدخل اسم المجموعة"))
        val chatId = sanitizeId("grp_${UUID.randomUUID().toString().replace("-", "").take(16)}")
        val memberUids = (listOf(uid) + extraMembers.map { it.userId }).distinct().take(50)
        val memberNames = buildMap {
            put(uid, myName.take(80))
            extraMembers.forEach { put(it.userId, it.displayName.take(80)) }
        }
        val memberPhotos = buildMap<String, String> {
            myPhotoUrl?.take(1000)?.takeIf { it.isNotBlank() }?.let { put(uid, it) }
            extraMembers.forEach { member ->
                member.photoUrl?.take(1000)?.takeIf { it.isNotBlank() }?.let { put(member.userId, it) }
            }
        }.takeIf { it.isNotEmpty() }
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId)
            val payload = compactMap(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(240).takeIf { it.isNotBlank() },
                    "chatType" to "group",
                    "creatorId" to uid,
                    "memberUids" to memberUids,
                    "memberNames" to memberNames,
                    "memberPhotos" to memberPhotos,
                    "lastMessageText" to "تم إنشاء المجموعة ✨",
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "disappearingSeconds" to disappearingSeconds,
                    "pinned" to false,
                    "locked" to false,
                    "unreadCount" to 0L,
                    "accentColorHex" to "#0D9488",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun addMemberToGroup(chat: ChatThread, target: UserCodeIndex): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        if (chat.creatorId != uid) return Result.failure(IllegalStateException("فقط منشئ المجموعة يمكنه الإضافة"))
        if (target.userId in chat.memberUids) return Result.success(Unit)
        if (chat.memberUids.size >= 50) return Result.failure(IllegalStateException("وصلت المجموعة للحد الأقصى"))
        return try {
            requireUserId()
            val newMembers = (chat.memberUids + target.userId).distinct()
            val newNames = chat.memberNames.toMutableMap().apply { put(target.userId, target.displayName.take(80)) }
            val updates = mutableMapOf<String, Any>(
                "memberUids" to newMembers,
                "memberNames" to newNames,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            target.photoUrl?.take(1000)?.takeIf { it.isNotBlank() }?.let { photo ->
                val newPhotos = chat.memberPhotos.toMutableMap().apply { put(target.userId, photo) }
                updates["memberPhotos"] = newPhotos
            }
            db.collection("chats").document(chat.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun updateChatSetting(
        chatId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val allowed = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            requireUserId()
            db.collection("chats").document(chatId).update(allowed).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun deleteChat(chatId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId")
            Result.failure(e)
        }
    }

    // --- Messages ---

    private fun computeExpiry(chat: ChatThread): Long? {
        if (chat.disappearingSeconds <= 0L) return null
        return System.currentTimeMillis() + (chat.disappearingSeconds * 1000L)
    }

    private suspend fun sendMessageInternal(
        chat: ChatThread,
        senderName: String,
        messageType: String,
        text: String,
        previewText: String,
        replyTo: ChatMessage? = null,
        extras: Map<String, Any?> = emptyMap()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val cleanText = text.trim().take(2000)
        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val payload = compactMap(
            buildMap {
                put("chatId", chat.id)
                put("senderId", uid)
                put("senderName", senderName.take(80).ifBlank { "مستخدم" })
                put("memberUids", chat.memberUids)
                put("text", cleanText)
                put("messageType", messageType)
                put("replyToId", replyTo?.id?.takeIf { it.isNotBlank() }?.take(128))
                put("replyToText", replyTo?.text?.take(240)?.takeIf { it.isNotBlank() })
                put("replyToSender", replyTo?.senderName?.take(80)?.takeIf { it.isNotBlank() })
                put("reactions", emptyMap<String, List<String>>())
                put("starred", false)
                put("expiresAtEpochMs", computeExpiry(chat))
                putAll(extras)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
        )
        return try {
            requireUserId()
            msgRef.set(payload).await()
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "lastMessageText" to previewText.take(500),
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendTextMessage(
        chat: ChatThread,
        senderName: String,
        text: String,
        replyTo: ChatMessage? = null
    ): Result<Unit> {
        if (text.isBlank()) return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        return sendMessageInternal(
            chat = chat,
            senderName = senderName,
            messageType = "text",
            text = text,
            previewText = text.trim(),
            replyTo = replyTo
        )
    }

    suspend fun sendPollMessage(
        chat: ChatThread,
        senderName: String,
        question: String,
        options: List<String>
    ): Result<Unit> {
        val q = question.trim().take(200)
        val cleanOpts = options.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(10)
        if (q.isBlank() || cleanOpts.size < 2) {
            return Result.failure(IllegalArgumentException("أضف سؤالاً وخيارين على الأقل"))
        }
        return sendMessageInternal(
            chat = chat,
            senderName = senderName,
            messageType = "poll",
            text = q,
            previewText = "📊 استطلاع: $q",
            extras = mapOf(
                "pollQuestion" to q,
                "pollOptions" to cleanOpts,
                "pollVotes" to emptyMap<String, Long>()
            )
        )
    }

    suspend fun sendChecklistMessage(
        chat: ChatThread,
        senderName: String,
        title: String,
        items: List<String>
    ): Result<Unit> {
        val cleanTitle = title.trim().take(160).ifBlank { "قائمة مهام" }
        val cleanItems = items.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(20)
            .mapIndexed { idx, label ->
                mapOf<String, Any>("id" to "item_$idx", "label" to label, "done" to false)
            }
        if (cleanItems.isEmpty()) {
            return Result.failure(IllegalArgumentException("أضف مهمة واحدة على الأقل"))
        }
        return sendMessageInternal(
            chat = chat,
            senderName = senderName,
            messageType = "checklist",
            text = cleanTitle,
            previewText = "✅ مهام: $cleanTitle (${cleanItems.size})",
            extras = mapOf("checklistItems" to cleanItems)
        )
    }

    suspend fun sendVoiceMessage(
        chat: ChatThread,
        senderName: String,
        clip: RecordedVoiceClip
    ): Result<Unit> {
        return sendMessageInternal(
            chat = chat,
            senderName = senderName,
            messageType = "voice",
            text = "ملاحظة صوتية (${clip.durationSec} ث)",
            previewText = "🎙️ ملاحظة صوتية • ${clip.durationSec} ث",
            extras = mapOf(
                "voiceDurationSec" to clip.durationSec.coerceIn(0L, 3600L),
                "voiceLocalPath" to clip.path.take(400)
            )
        )
    }

    suspend fun sendReminderMessage(
        chat: ChatThread,
        senderName: String,
        text: String,
        reminderLabel: String
    ): Result<Unit> {
        val cleanText = text.trim().take(300)
        val cleanLabel = reminderLabel.trim().take(120)
        if (cleanText.isBlank() || cleanLabel.isBlank()) {
            return Result.failure(IllegalArgumentException("أدخل نص التذكير وموعده"))
        }
        return sendMessageInternal(
            chat = chat,
            senderName = senderName,
            messageType = "reminder",
            text = cleanText,
            previewText = "⏰ تذكير: $cleanText",
            extras = mapOf("reminderLabel" to cleanLabel)
        )
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val updated = message.reactions.mapValues { it.value.toMutableList() }.toMutableMap()
        val list = updated.getOrPut(emoji) { mutableListOf() }
        if (uid in list) list.remove(uid) else list.add(uid)
        if (list.isEmpty()) updated.remove(emoji)
        if (updated.size > 12) return Result.failure(IllegalStateException("وصلت للحد الأقصى للتفاعلات"))
        return updateMessageFields(chatId, message.id, mapOf("reactions" to updated))
    }

    suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val votes = (message.pollVotes ?: emptyMap()).toMutableMap()
        votes[uid] = optionIndex.toLong()
        return updateMessageFields(chatId, message.id, mapOf("pollVotes" to votes))
    }

    suspend fun toggleChecklistItem(chatId: String, message: ChatMessage, itemId: String): Result<Unit> {
        val updated = message.parsedChecklist().map { item ->
            if (item.id == itemId) item.copy(done = !item.done) else item
        }.map { it.toMap() }
        return updateMessageFields(chatId, message.id, mapOf("checklistItems" to updated))
    }

    suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> =
        updateMessageFields(chatId, message.id, mapOf("starred" to !message.starred))

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    private suspend fun updateMessageFields(
        chatId: String,
        messageId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        val payload = fields.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    // --- Statuses ---

    suspend fun createStatus(
        ownerName: String,
        ownerPhotoUrl: String?,
        text: String,
        bgPaletteIndex: Int,
        moodEmoji: String,
        viewerUids: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val cleanText = text.trim().take(400)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("اكتب نص الحالة أولاً"))
        val allViewers = (listOf(uid) + viewerUids).distinct().take(100)
        val ref = db.collection("statuses").document()
        val payload = compactMap(
            mapOf(
                "ownerId" to uid,
                "ownerName" to ownerName.take(80).ifBlank { "مستخدم نبض" },
                "ownerPhotoUrl" to ownerPhotoUrl?.take(1000)?.takeIf { it.isNotBlank() },
                "text" to cleanText,
                "bgPaletteIndex" to bgPaletteIndex.coerceIn(0, 5).toLong(),
                "moodEmoji" to moodEmoji.take(16).ifBlank { "✨" },
                "viewerUids" to allViewers,
                "viewedByUids" to listOf(uid),
                "expiresAtEpochMs" to (System.currentTimeMillis() + 86_400_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        return try {
            requireUserId()
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markStatusViewed(status: StatusUpdate): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        if (uid in status.viewedByUids) return Result.success(Unit)
        val updated = (status.viewedByUids + uid).distinct().take(100)
        return try {
            requireUserId()
            db.collection("statuses").document(status.id).update(
                mapOf(
                    "viewedByUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "statuses/${status.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "statuses/$statusId")
            Result.failure(e)
        }
    }
}
