package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AlcoveConstants {
  const val DOMAIN = "alcovemail.com"
  const val DOMAIN_SUFFIX = "@alcovemail.com"
  const val DEFAULT_ADMIN_EMAIL = "admin@alcovemail.com"
  const val CONCIERGE_EMAIL = "concierge@alcovemail.com"
  const val SECURITY_EMAIL = "security@alcovemail.com"
  const val UNLIMITED_USES = -1
}

enum class UserRole {
  ADMIN,
  MEMBER,
}

enum class MailFolder(val displayName: String) {
  INBOX("Inbox"),
  STARRED("Starred"),
  SENT("Sent"),
  DRAFTS("Drafts"),
  ARCHIVE("Archive"),
  TRASH("Trash"),
}

enum class InboxFilter(val label: String) {
  ALL("All"),
  UNREAD("Unread"),
  STARRED("Starred"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class InviteStatus(val label: String) {
  ACTIVE("Active"),
  USED("Used"),
  EXPIRED("Expired"),
  REVOKED("Revoked"),
}

@Entity(
  tableName = "users",
  indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val email: String,
  val displayName: String,
  val passwordHash: String,
  val passwordSalt: String,
  val role: String = UserRole.MEMBER.name,
  val isActive: Boolean = true,
  val avatarColorIndex: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val invitedByCode: String? = null,
) {
  val roleEnum: UserRole
    get() = if (role == UserRole.ADMIN.name) UserRole.ADMIN else UserRole.MEMBER

  val isAdmin: Boolean
    get() = roleEnum == UserRole.ADMIN

  val handle: String
    get() = email.substringBefore("@")
}

@Entity(tableName = "invite_codes")
data class InviteCodeEntity(
  @PrimaryKey val code: String,
  val note: String = "",
  val suggestedHandle: String = "",
  val maxUses: Int = 1,
  val usedCount: Int = 0,
  val expiresAt: Long? = null,
  val isRevoked: Boolean = false,
  val createdByEmail: String,
  val createdAt: Long = System.currentTimeMillis(),
  val lastUsedByEmail: String? = null,
  val lastUsedAt: Long? = null,
) {
  fun status(now: Long = System.currentTimeMillis()): InviteStatus {
    return when {
      isRevoked -> InviteStatus.REVOKED
      expiresAt != null && expiresAt <= now -> InviteStatus.EXPIRED
      maxUses != AlcoveConstants.UNLIMITED_USES && usedCount >= maxUses -> InviteStatus.USED
      else -> InviteStatus.ACTIVE
    }
  }

  fun isRedeemable(now: Long = System.currentTimeMillis()): Boolean =
    status(now) == InviteStatus.ACTIVE
}

@Entity(
  tableName = "messages",
  indices = [
    Index(value = ["ownerEmail", "folder"]),
    Index(value = ["threadId"]),
  ],
)
data class MessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val threadId: String,
  val ownerEmail: String,
  val senderEmail: String,
  val senderName: String,
  val recipientEmails: String,
  val ccEmails: String = "",
  val subject: String,
  val body: String,
  val snippet: String,
  val folder: String = MailFolder.INBOX.name,
  val isRead: Boolean = false,
  val isStarred: Boolean = false,
  val attachmentUri: String? = null,
  val attachmentName: String? = null,
  val timestamp: Long = System.currentTimeMillis(),
) {
  val folderEnum: MailFolder
    get() = MailFolder.entries.firstOrNull { it.name == folder } ?: MailFolder.INBOX

  val recipientList: List<String>
    get() = recipientEmails.split(",").map { it.trim() }.filter { it.isNotEmpty() }

  val ccList: List<String>
    get() = ccEmails.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

data class MailboxCounts(
  val inboxUnread: Int = 0,
  val inboxTotal: Int = 0,
  val starredTotal: Int = 0,
  val sentTotal: Int = 0,
  val draftsTotal: Int = 0,
  val archiveTotal: Int = 0,
  val trashTotal: Int = 0,
)

data class AdminStats(
  val activeInvites: Int = 0,
  val redeemedUses: Int = 0,
  val totalMembers: Int = 0,
  val totalMessages: Int = 0,
)

sealed interface AuthResult {
  data class Success(val user: UserEntity) : AuthResult
  data class Error(val message: String) : AuthResult
}

sealed interface ActionResult<out T> {
  data class Success<T>(val data: T) : ActionResult<T>
  data class Error(val message: String) : ActionResult<Nothing>
}
