package com.example.ui

import com.example.data.AdminStats
import com.example.data.InboxFilter
import com.example.data.InviteCodeEntity
import com.example.data.MailFolder
import com.example.data.MailboxCounts
import com.example.data.MessageEntity
import com.example.data.ThemeMode
import com.example.data.UserEntity

enum class AlcoveTab(val label: String) {
  MAIL("Inbox"),
  STARRED("Starred"),
  FOLDERS("Mailboxes"),
  ADMIN("Admin"),
  SETTINGS("Settings"),
}

data class ComposeDraftState(
  val draftDocId: String? = null,
  val threadId: String? = null,
  val to: String = "",
  val cc: String = "",
  val showCc: Boolean = false,
  val subject: String = "",
  val body: String = "",
  val attachmentUri: String? = null,
  val attachmentName: String? = null,
  val titleLabel: String = "New Message",
  val isSending: Boolean = false,
  val errorMessage: String? = null,
)

data class InviteValidationPreview(
  val isValid: Boolean,
  val message: String,
  val suggestedHandle: String = "",
)

data class OnboardingUiState(
  val isBusy: Boolean = false,
  val errorMessage: String? = null,
  val invitePreview: InviteValidationPreview? = null,
)

data class AlcoveUiState(
  val isLoadingProfile: Boolean = true,
  val currentUser: UserEntity? = null,
  val currentUserAuthEmail: String = "",
  val isBootstrapAdmin: Boolean = false,
  val isSuspended: Boolean = false,
  val syncError: String? = null,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val activeTab: AlcoveTab = AlcoveTab.MAIL,
  val activeFolder: MailFolder = MailFolder.INBOX,
  val inboxFilter: InboxFilter = InboxFilter.ALL,
  val searchQuery: String = "",
  val isSearchActive: Boolean = false,
  val messages: List<MessageEntity> = emptyList(),
  val mailboxCounts: MailboxCounts = MailboxCounts(),
  val selectedThreadId: String? = null,
  val selectedMessageId: Long? = null,
  val threadMessages: List<MessageEntity> = emptyList(),
  val composeState: ComposeDraftState? = null,
  val activeMembers: List<UserEntity> = emptyList(),
  val allUsers: List<UserEntity> = emptyList(),
  val invites: List<InviteCodeEntity> = emptyList(),
  val adminStats: AdminStats = AdminStats(),
  val onboardingState: OnboardingUiState = OnboardingUiState(),
)
