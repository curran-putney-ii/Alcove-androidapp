package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AlcoveUserDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val handle: String = "",
  val displayName: String = "",
  val authEmail: String = "",
  val role: String = UserRole.MEMBER.name,
  val active: Boolean = true,
  val avatarColorIndex: Long = 0L,
  val invitedByCode: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val roleEnum: UserRole
    get() = enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.MEMBER

  val isAdmin: Boolean
    get() = roleEnum == UserRole.ADMIN

  val createdAtMillis: Long
    get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class DirectoryEntryDoc(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val handle: String = "",
  val email: String = "",
  val displayName: String = "",
  val avatarColorIndex: Long = 0L,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InviteCodeDoc(
  @DocumentId val code: String = "",
  val note: String = "",
  val suggestedHandle: String = "",
  val maxUses: Long = 1L,
  val usedCount: Long = 0L,
  val revoked: Boolean = false,
  val expiresAt: Timestamp? = null,
  val createdByUid: String = "",
  val createdByEmail: String = "",
  val lastUsedByEmail: String? = null,
  val lastUsedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun status(nowMillis: Long = System.currentTimeMillis()): InviteStatus {
    val expMillis = expiresAt?.toDate()?.time
    return when {
      revoked -> InviteStatus.REVOKED
      expMillis != null && expMillis <= nowMillis -> InviteStatus.EXPIRED
      maxUses != AlcoveConstants.UNLIMITED_USES.toLong() && usedCount >= maxUses -> InviteStatus.USED
      else -> InviteStatus.ACTIVE
    }
  }

  fun isRedeemable(nowMillis: Long = System.currentTimeMillis()): Boolean =
    status(nowMillis) == InviteStatus.ACTIVE

  fun toInviteEntity(): InviteCodeEntity =
    InviteCodeEntity(
      code = code,
      note = note,
      suggestedHandle = suggestedHandle,
      maxUses = maxUses.toInt(),
      usedCount = usedCount.toInt(),
      expiresAt = expiresAt?.toDate()?.time,
      isRevoked = revoked,
      createdByEmail = createdByEmail,
      createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
      lastUsedByEmail = lastUsedByEmail,
      lastUsedAt = lastUsedAt?.toDate()?.time,
    )
}

@Keep
@IgnoreExtraProperties
data class MailMessageDoc(
  @DocumentId val docId: String = "",
  val threadId: String = "",
  val ownerUid: String = "",
  val ownerEmail: String = "",
  val senderUid: String = "",
  val senderEmail: String = "",
  val senderName: String = "",
  val recipientEmails: String = "",
  val ccEmails: String = "",
  val subject: String = "",
  val body: String = "",
  val snippet: String = "",
  val folder: String = MailFolder.INBOX.name,
  val read: Boolean = false,
  val starred: Boolean = false,
  val attachmentName: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val folderEnum: MailFolder
    get() = enumValues<MailFolder>().firstOrNull { it.name == folder } ?: MailFolder.INBOX

  val recipientList: List<String>
    get() = recipientEmails.split(",").map { it.trim() }.filter { it.isNotEmpty() }

  val ccList: List<String>
    get() = ccEmails.split(",").map { it.trim() }.filter { it.isNotEmpty() }

  val timestampMillis: Long
    get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

fun AlcoveUserDoc.toUserEntity(): UserEntity =
  UserEntity(
    id = userId.hashCode().toLong(),
    email = email,
    displayName = displayName,
    passwordHash = "",
    passwordSalt = "",
    role = roleEnum.name,
    isActive = active,
    avatarColorIndex = avatarColorIndex.toInt(),
    createdAt = createdAtMillis,
    invitedByCode = invitedByCode,
  )

fun DirectoryEntryDoc.toUserEntity(): UserEntity =
  UserEntity(
    id = ownerUid.hashCode().toLong(),
    email = email,
    displayName = displayName,
    passwordHash = "",
    passwordSalt = "",
    role = UserRole.MEMBER.name,
    isActive = active,
    avatarColorIndex = avatarColorIndex.toInt(),
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    invitedByCode = null,
  )
