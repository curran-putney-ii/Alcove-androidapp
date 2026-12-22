package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class FirestoreAlcoveRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun requireAuthEmail(): String {
    return auth.currentUser?.email
      ?: throw IllegalStateException("Verified Google email is required.")
  }

  fun isBootstrapAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
  }

  // --- Realtime Streams ---

  fun observeUserProfile(userId: String): Flow<AlcoveUserDoc?> = flow {
    val path = "users/$userId"
    emitAll(
      db.collection("users")
        .document(userId)
        .snapshots()
        .map { snap ->
          snap.toObject(AlcoveUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  fun observeMailboxMessages(userId: String): Flow<List<MailMessageDoc>> = flow {
    val path = "mailboxes/$userId/messages"
    emitAll(
      db.collection("mailboxes")
        .document(userId)
        .collection("messages")
        .snapshots()
        .map { snap ->
          snap.toObjects(MailMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeDirectory(): Flow<List<DirectoryEntryDoc>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val path = "directory"
    emitAll(
      db.collection("directory")
        .snapshots()
        .map { snap ->
          snap.toObjects(DirectoryEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.displayName.lowercase() }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeAllUsers(adminUid: String): Flow<List<AlcoveUserDoc>> = flow {
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { snap ->
          snap.toObjects(AlcoveUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<AlcoveUserDoc> { if (it.isAdmin) 0 else 1 }
                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  fun observeAllInvites(adminUid: String): Flow<List<InviteCodeDoc>> = flow {
    val path = "invites"
    emitAll(
      db.collection("invites")
        .snapshots()
        .map { snap ->
          snap.toObjects(InviteCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  // --- Invite Validation & Onboarding ---

  suspend fun previewInviteCode(rawCode: String): Result<InviteCodeDoc> {
    val code = SecurityUtils.normalizeInviteCode(rawCode)
    val path = "invites/$code"
    return try {
      requireUserId()
      if (code.length < 4) return Result.failure(IllegalArgumentException("Enter your invite code."))
      val snap = db.collection("invites").document(code).get().await()
      if (!snap.exists()) {
        return Result.failure(IllegalArgumentException("Invite code not found."))
      }
      val doc =
        snap.toObject(InviteCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return Result.failure(IllegalArgumentException("Invite code could not be read."))
      when (doc.status()) {
        InviteStatus.REVOKED -> Result.failure(IllegalStateException("This invite code has been revoked."))
        InviteStatus.EXPIRED -> Result.failure(IllegalStateException("This invite code has expired."))
        InviteStatus.USED -> Result.failure(IllegalStateException("This invite code has already been used."))
        InviteStatus.ACTIVE -> Result.success(doc)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun claimBootstrapAdmin(
    rawDisplayName: String,
    rawHandle: String,
  ): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val authEmail = requireAuthEmail()
      if (!isBootstrapAdmin()) {
        return Result.failure(SecurityException("Only the workspace owner can claim the admin account."))
      }
      val handle = SecurityUtils.normalizeHandleInput(rawHandle).ifEmpty { "admin" }
      val displayName = rawDisplayName.trim().ifEmpty { "Alcove Admin" }
      if (!SecurityUtils.isValidAlcoveHandle(handle)) {
        return Result.failure(IllegalArgumentException("Use 2–32 letters, numbers, dots, hyphens, or underscores."))
      }
      val email = "$handle${AlcoveConstants.DOMAIN_SUFFIX}"

      val dirRef = db.collection("directory").document(handle)
      val existingDir = dirRef.get().await()
      if (existingDir.exists()) {
        return Result.failure(IllegalArgumentException("$email is already claimed."))
      }

      val userRef = db.collection("users").document(uid)
      path = userRef.path
      val welcomeRef = db.collection("mailboxes").document(uid).collection("messages").document()
      val batch = db.batch()

      val colorIdx = SecurityUtils.pickAvatarColorIndex(email).toLong()
      batch.set(
        userRef,
        mapOf(
          "userId" to uid,
          "email" to email,
          "handle" to handle,
          "displayName" to displayName,
          "authEmail" to authEmail,
          "role" to UserRole.ADMIN.name,
          "active" to true,
          "avatarColorIndex" to colorIdx,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.set(
        dirRef,
        mapOf(
          "ownerUid" to uid,
          "handle" to handle,
          "email" to email,
          "displayName" to displayName,
          "avatarColorIndex" to colorIdx,
          "active" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val welcomeBody =
        """
        Welcome to Alcove Cloud.

        Your admin mailbox ($email) is now connected to the shared Firebase Firestore database.

        Any invite codes you generate in the Admin tab and any @alcovemail.com messages you send or receive will sync across both Android and Web clients connected to this same project.

        — Alcove Concierge
        """.trimIndent()

      batch.set(
        welcomeRef,
        mapOf(
          "threadId" to "welcome-admin",
          "ownerUid" to uid,
          "ownerEmail" to email,
          "senderUid" to uid,
          "senderEmail" to AlcoveConstants.CONCIERGE_EMAIL,
          "senderName" to "Alcove Concierge",
          "recipientEmails" to email,
          "ccEmails" to "",
          "subject" to "Welcome to Alcove Cloud",
          "body" to welcomeBody,
          "snippet" to SecurityUtils.computeSnippet(welcomeBody),
          "folder" to MailFolder.INBOX.name,
          "read" to false,
          "starred" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun redeemInviteAndRegister(
    rawInviteCode: String,
    rawDisplayName: String,
    rawHandle: String,
  ): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val authEmail = requireAuthEmail()
      val code = SecurityUtils.normalizeInviteCode(rawInviteCode)
      val displayName = rawDisplayName.trim()
      val handle = SecurityUtils.normalizeHandleInput(rawHandle)

      if (code.length < 4) {
        return Result.failure(IllegalArgumentException("Enter a valid invite code."))
      }
      if (displayName.length < 2 || displayName.length > 60) {
        return Result.failure(IllegalArgumentException("Display name must be 2–60 characters."))
      }
      if (!SecurityUtils.isValidAlcoveHandle(handle)) {
        return Result.failure(
          IllegalArgumentException("Use 2–32 letters, numbers, dots, hyphens, or underscores.")
        )
      }

      val inviteRef = db.collection("invites").document(code)
      val inviteSnap = inviteRef.get().await()
      if (!inviteSnap.exists()) {
        return Result.failure(IllegalArgumentException("Invite code not found."))
      }
      val invite =
        inviteSnap.toObject(InviteCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return Result.failure(IllegalArgumentException("Invalid invite code."))
      when (invite.status()) {
        InviteStatus.REVOKED -> return Result.failure(IllegalStateException("This invite code has been revoked."))
        InviteStatus.EXPIRED -> return Result.failure(IllegalStateException("This invite code has expired."))
        InviteStatus.USED -> return Result.failure(IllegalStateException("This invite code has already been used."))
        InviteStatus.ACTIVE -> Unit
      }

      val dirRef = db.collection("directory").document(handle)
      if (dirRef.get().await().exists()) {
        return Result.failure(IllegalArgumentException("$handle@alcovemail.com is already taken."))
      }

      val email = "$handle${AlcoveConstants.DOMAIN_SUFFIX}"
      val colorIdx = SecurityUtils.pickAvatarColorIndex(email).toLong()
      val userRef = db.collection("users").document(uid)
      val welcomeRef = db.collection("mailboxes").document(uid).collection("messages").document()
      path = userRef.path

      val batch = db.batch()
      batch.set(
        userRef,
        mapOf(
          "userId" to uid,
          "email" to email,
          "handle" to handle,
          "displayName" to displayName,
          "authEmail" to authEmail,
          "role" to UserRole.MEMBER.name,
          "active" to true,
          "avatarColorIndex" to colorIdx,
          "invitedByCode" to code,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.set(
        dirRef,
        mapOf(
          "ownerUid" to uid,
          "handle" to handle,
          "email" to email,
          "displayName" to displayName,
          "avatarColorIndex" to colorIdx,
          "active" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.update(
        inviteRef,
        mapOf(
          "usedCount" to (invite.usedCount + 1L),
          "lastUsedByEmail" to email,
          "lastUsedAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val welcomeBody =
        """
        Hi $displayName,

        Welcome to Alcove. Your shared @alcovemail.com address ($email) is now active on both Android and Web.

        You joined with invite code $code.

        — Alcove Concierge
        """.trimIndent()

      batch.set(
        welcomeRef,
        mapOf(
          "threadId" to "welcome-$uid",
          "ownerUid" to uid,
          "ownerEmail" to email,
          "senderUid" to uid,
          "senderEmail" to AlcoveConstants.CONCIERGE_EMAIL,
          "senderName" to "Alcove Concierge",
          "recipientEmails" to email,
          "ccEmails" to "",
          "subject" to "Welcome to Alcove, $displayName",
          "body" to welcomeBody,
          "snippet" to SecurityUtils.computeSnippet(welcomeBody),
          "folder" to MailFolder.INBOX.name,
          "read" to false,
          "starred" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Messaging ---

  suspend fun sendMessage(
    sender: AlcoveUserDoc,
    rawTo: String,
    rawCc: String,
    subject: String,
    body: String,
    threadId: String?,
    draftDocIdToDelete: String?,
    attachmentName: String?,
  ): Result<String> {
    var path = "mailboxes/${sender.userId}/messages"
    return try {
      val uid = requireUserId()
      check(uid == sender.userId) { "Signed-in account changed." }

      val toList = parseRecipientList(rawTo)
      val ccList = parseRecipientList(rawCc)
      if (toList.isEmpty()) {
        return Result.failure(IllegalArgumentException("Add at least one @alcovemail.com recipient."))
      }
      val allAddresses = (toList + ccList).distinct()
      val invalid = allAddresses.filterNot { SecurityUtils.isValidAlcoveEmail(it) }
      if (invalid.isNotEmpty()) {
        return Result.failure(
          IllegalArgumentException("Invalid address: ${invalid.first()}. Use @alcovemail.com.")
        )
      }

      // Look up each recipient handle in the shared /directory collection
      val resolvedTargets = mutableListOf<Pair<String, String>>() // uid to email
      val missing = mutableListOf<String>()
      for (addr in allAddresses) {
        val handle =
          if (addr == AlcoveConstants.CONCIERGE_EMAIL || addr == AlcoveConstants.SECURITY_EMAIL) {
            "admin"
          } else {
            addr.substringBefore("@")
          }
        val dirSnap = db.collection("directory").document(handle).get().await()
        if (!dirSnap.exists()) {
          missing.add(addr)
        } else {
          val entry = dirSnap.toObject(DirectoryEntryDoc::class.java)
          if (entry != null && entry.ownerUid.isNotBlank()) {
            resolvedTargets.add(entry.ownerUid to entry.email)
          } else {
            missing.add(addr)
          }
        }
      }
      if (missing.isNotEmpty()) {
        return Result.failure(
          IllegalArgumentException("No Alcove member found for ${missing.joinToString(", ")}.")
        )
      }

      val cleanSubject = subject.trim().ifEmpty { "(No Subject)" }.take(240)
      val cleanBody = body.trim().take(50_000)
      val finalThreadId = threadId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
      val snippet = SecurityUtils.computeSnippet(cleanBody.ifEmpty { cleanSubject }).take(200)
      val toJoined = toList.joinToString(", ").take(500)
      val ccJoined = ccList.joinToString(", ").take(500)

      val batch = db.batch()

      // Sender SENT copy
      val sentRef = db.collection("mailboxes").document(uid).collection("messages").document()
      path = sentRef.path
      @Suppress("UNCHECKED_CAST")
      val sentPayload =
        mapOf(
          "threadId" to finalThreadId,
          "ownerUid" to uid,
          "ownerEmail" to sender.email,
          "senderUid" to uid,
          "senderEmail" to sender.email,
          "senderName" to sender.displayName.take(80),
          "recipientEmails" to toJoined,
          "ccEmails" to ccJoined,
          "subject" to cleanSubject,
          "body" to cleanBody,
          "snippet" to snippet,
          "folder" to MailFolder.SENT.name,
          "read" to true,
          "starred" to false,
          "attachmentName" to attachmentName?.take(160),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
      batch.set(sentRef, sentPayload)

      // Deliver INBOX copy to each recipient's isolated mailbox
      val uniqueTargets = resolvedTargets.distinctBy { it.first }
      for ((targetUid, targetEmail) in uniqueTargets) {
        if (targetUid == uid && uniqueTargets.size > 1) continue
        val inboxRef = db.collection("mailboxes").document(targetUid).collection("messages").document()
        @Suppress("UNCHECKED_CAST")
        val inboxPayload =
          mapOf(
            "threadId" to finalThreadId,
            "ownerUid" to targetUid,
            "ownerEmail" to targetEmail,
            "senderUid" to uid,
            "senderEmail" to sender.email,
            "senderName" to sender.displayName.take(80),
            "recipientEmails" to toJoined,
            "ccEmails" to ccJoined,
            "subject" to cleanSubject,
            "body" to cleanBody,
            "snippet" to snippet,
            "folder" to MailFolder.INBOX.name,
            "read" to false,
            "starred" to false,
            "attachmentName" to attachmentName?.take(160),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        batch.set(inboxRef, inboxPayload)
      }

      if (!draftDocIdToDelete.isNullOrBlank()) {
        batch.delete(db.collection("mailboxes").document(uid).collection("messages").document(draftDocIdToDelete))
      }

      batch.commit().await()
      Result.success(finalThreadId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveDraft(
    sender: AlcoveUserDoc,
    existingDraftDocId: String?,
    rawTo: String,
    rawCc: String,
    subject: String,
    body: String,
    threadId: String?,
    attachmentName: String?,
  ): Result<String> {
    var path = "mailboxes/${sender.userId}/messages"
    return try {
      val uid = requireUserId()
      val cleanSubject = subject.trim().take(240)
      val cleanBody = body.trim().take(50_000)
      val toJoined = parseRecipientList(rawTo).joinToString(", ").take(500)
      val ccJoined = parseRecipientList(rawCc).joinToString(", ").take(500)
      val snippet = SecurityUtils.computeSnippet(cleanBody.ifEmpty { cleanSubject.ifEmpty { "Draft" } }).take(200)
      val col = db.collection("mailboxes").document(uid).collection("messages")
      val docRef =
        if (!existingDraftDocId.isNullOrBlank()) col.document(existingDraftDocId)
        else col.document()
      path = docRef.path

      if (!existingDraftDocId.isNullOrBlank()) {
        @Suppress("UNCHECKED_CAST")
        val updateMap =
          mapOf(
            "recipientEmails" to toJoined,
            "ccEmails" to ccJoined,
            "subject" to cleanSubject,
            "body" to cleanBody,
            "snippet" to snippet,
            "folder" to MailFolder.DRAFTS.name,
            "attachmentName" to attachmentName?.take(160),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(updateMap).await()
      } else {
        @Suppress("UNCHECKED_CAST")
        val createMap =
          mapOf(
            "threadId" to (threadId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()),
            "ownerUid" to uid,
            "ownerEmail" to sender.email,
            "senderUid" to uid,
            "senderEmail" to sender.email,
            "senderName" to sender.displayName.take(80),
            "recipientEmails" to toJoined,
            "ccEmails" to ccJoined,
            "subject" to cleanSubject,
            "body" to cleanBody,
            "snippet" to snippet,
            "folder" to MailFolder.DRAFTS.name,
            "read" to true,
            "starred" to false,
            "attachmentName" to attachmentName?.take(160),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(createMap).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMessageFlags(
    docId: String,
    folder: String? = null,
    read: Boolean? = null,
    starred: Boolean? = null,
  ): Result<Unit> {
    var path = "mailboxes/${auth.currentUser?.uid ?: "unauthenticated"}/messages/$docId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("mailboxes").document(uid).collection("messages").document(docId)
      path = docRef.path
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (folder != null) updates["folder"] = folder
      if (read != null) updates["read"] = read
      if (starred != null) updates["starred"] = starred
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateThreadMessages(
    docIds: List<String>,
    folder: String? = null,
    read: Boolean? = null,
  ): Result<Unit> {
    val path = "mailboxes/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      val col = db.collection("mailboxes").document(uid).collection("messages")
      for (id in docIds) {
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (folder != null) updates["folder"] = folder
        if (read != null) updates["read"] = read
        batch.update(col.document(id), updates)
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMessages(docIds: List<String>): Result<Unit> {
    val path = "mailboxes/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      val col = db.collection("mailboxes").document(uid).collection("messages")
      for (id in docIds) {
        batch.delete(col.document(id))
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Profile ---

  suspend fun updateDisplayName(user: AlcoveUserDoc, rawName: String): Result<Unit> {
    var path = "users/${user.userId}"
    return try {
      val uid = requireUserId()
      check(uid == user.userId)
      val name = rawName.trim()
      if (name.length < 2 || name.length > 60) {
        return Result.failure(IllegalArgumentException("Display name must be 2–60 characters."))
      }
      val batch = db.batch()
      val userRef = db.collection("users").document(uid)
      val dirRef = db.collection("directory").document(user.handle)
      path = userRef.path
      batch.update(userRef, mapOf("displayName" to name, "updatedAt" to FieldValue.serverTimestamp()))
      batch.update(dirRef, mapOf("displayName" to name, "updatedAt" to FieldValue.serverTimestamp()))
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Admin Invite & Directory Controls ---

  suspend fun createInvite(
    actor: AlcoveUserDoc,
    rawCode: String,
    note: String,
    suggestedHandle: String,
    maxUses: Int,
    expiresInDays: Int?,
  ): Result<String> {
    var path = "invites"
    return try {
      val uid = requireUserId()
      if (!actor.isAdmin && !isBootstrapAdmin()) {
        return Result.failure(SecurityException("Administrator privileges required."))
      }
      val code = SecurityUtils.normalizeInviteCode(rawCode).ifEmpty { SecurityUtils.generateInviteCode() }
      if (code.length < 6 || code.length > 24) {
        return Result.failure(IllegalArgumentException("Invite code must be 6–24 characters."))
      }
      val docRef = db.collection("invites").document(code)
      path = docRef.path
      if (docRef.get().await().exists()) {
        return Result.failure(IllegalArgumentException("Invite code $code already exists."))
      }
      val expiresTs = expiresInDays?.let { Timestamp(Date(System.currentTimeMillis() + it * 86_400_000L)) }
      @Suppress("UNCHECKED_CAST")
      val payload =
        mapOf(
          "note" to note.trim().take(80),
          "suggestedHandle" to SecurityUtils.normalizeHandleInput(suggestedHandle).take(32),
          "maxUses" to (if (maxUses <= 0) AlcoveConstants.UNLIMITED_USES.toLong() else maxUses.toLong()),
          "usedCount" to 0L,
          "revoked" to false,
          "expiresAt" to expiresTs,
          "createdByUid" to uid,
          "createdByEmail" to actor.email,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun revokeInvite(code: String): Result<Unit> {
    val path = "invites/$code"
    return try {
      requireUserId()
      db.collection("invites").document(code)
        .update(mapOf("revoked" to true, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteInvite(code: String): Result<Unit> {
    val path = "invites/$code"
    return try {
      requireUserId()
      db.collection("invites").document(code).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun setMemberActive(target: AlcoveUserDoc, active: Boolean): Result<Unit> {
    val path = "users/${target.userId}"
    return try {
      val uid = requireUserId()
      if (target.userId == uid || target.isAdmin) {
        return Result.failure(IllegalArgumentException("Administrator accounts cannot be suspended."))
      }
      val batch = db.batch()
      batch.update(
        db.collection("users").document(target.userId),
        mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()),
      )
      batch.update(
        db.collection("directory").document(target.handle),
        mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private fun parseRecipientList(raw: String): List<String> =
    raw.split(",", ";", "\n")
      .map { SecurityUtils.normalizeEmailInput(it) }
      .filter { it.isNotEmpty() }
      .distinct()

  private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    if (auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(firestoreError ?: error, op, path)
    }
  }

  companion object {
    const val BOOTSTRAP_ADMIN_EMAIL = "curranputney223@gmail.com"
  }
}
