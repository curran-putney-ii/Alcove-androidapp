package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminStats
import com.example.data.AlcoveUserDoc
import com.example.data.DirectoryEntryDoc
import com.example.data.FirestoreAlcoveRepository
import com.example.data.InboxFilter
import com.example.data.InviteCodeDoc
import com.example.data.MailFolder
import com.example.data.MailMessageDoc
import com.example.data.MailboxCounts
import com.example.data.MessageEntity
import com.example.data.SecurityUtils
import com.example.data.SessionPreferences
import com.example.data.ThemeMode
import com.example.data.toUserEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AlcoveViewModel(
  private val repository: FirestoreAlcoveRepository,
  private val sessionPreferences: SessionPreferences,
  private val currentUserId: String,
  private val currentUserAuthEmail: String,
) : ViewModel() {
  private val _activeTab = MutableStateFlow(AlcoveTab.MAIL)
  private val _activeFolder = MutableStateFlow(MailFolder.INBOX)
  private val _inboxFilter = MutableStateFlow(InboxFilter.ALL)
  private val _searchQuery = MutableStateFlow("")
  private val _isSearchActive = MutableStateFlow(false)
  private val _selectedThreadId = MutableStateFlow<String?>(null)
  private val _selectedMessageId = MutableStateFlow<Long?>(null)
  private val _composeState = MutableStateFlow<ComposeDraftState?>(null)
  private val _onboardingState = MutableStateFlow(OnboardingUiState())
  private val _syncError = MutableStateFlow<String?>(null)

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private var latestUserDoc: AlcoveUserDoc? = null
  private var latestMessageDocsByUiId: Map<Long, MailMessageDoc> = emptyMap()
  private var latestAllUsersByEmail: Map<String, AlcoveUserDoc> = emptyMap()

  private sealed interface ProfileLoadState {
    data object Loading : ProfileLoadState
    data class Loaded(val user: AlcoveUserDoc?) : ProfileLoadState
  }

  private val profileFlow: StateFlow<ProfileLoadState> =
    repository
      .observeUserProfile(currentUserId)
      .map<AlcoveUserDoc?, ProfileLoadState> { ProfileLoadState.Loaded(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Profile sync error", root)
        _syncError.value = root.message ?: "Unable to reach Alcove cloud."
        emit(ProfileLoadState.Loaded(null))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProfileLoadState.Loading)

  private val mailboxDocsFlow: StateFlow<List<MailMessageDoc>> =
    profileFlow
      .flatMapLatest { state ->
        val profile = (state as? ProfileLoadState.Loaded)?.user
        if (profile == null || !profile.active) {
          flowOf(emptyList())
        } else {
          repository.observeMailboxMessages(currentUserId).catch { error ->
            unwrapAndSurface(error, "Unable to sync mailbox.")
            emit(emptyList())
          }
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  private val directoryDocsFlow: StateFlow<List<DirectoryEntryDoc>> =
    profileFlow
      .flatMapLatest { state ->
        val profile = (state as? ProfileLoadState.Loaded)?.user
        if (profile == null || !profile.active) {
          flowOf(emptyList())
        } else {
          repository.observeDirectory().catch { error ->
            unwrapAndSurface(error, "Unable to load member directory.")
            emit(emptyList())
          }
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  private val adminUsersFlow: StateFlow<List<AlcoveUserDoc>> =
    profileFlow
      .flatMapLatest { state ->
        val profile = (state as? ProfileLoadState.Loaded)?.user
        if (profile?.isAdmin == true && profile.active) {
          repository.observeAllUsers(currentUserId).catch { error ->
            unwrapAndSurface(error, "Unable to load members.")
            emit(emptyList())
          }
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  private val adminInvitesFlow: StateFlow<List<InviteCodeDoc>> =
    profileFlow
      .flatMapLatest { state ->
        val profile = (state as? ProfileLoadState.Loaded)?.user
        if (profile?.isAdmin == true && profile.active) {
          repository.observeAllInvites(currentUserId).catch { error ->
            unwrapAndSurface(error, "Unable to load invites.")
            emit(emptyList())
          }
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  private val themeModeFlow: StateFlow<ThemeMode> =
    sessionPreferences.themeMode.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      ThemeMode.SYSTEM,
    )

  val uiState: StateFlow<AlcoveUiState> =
    combine(
      combine(profileFlow, themeModeFlow, _activeTab, _activeFolder, _inboxFilter) {
        profileState,
        theme,
        tab,
        folder,
        filter ->
        Five(profileState, theme, tab, folder, filter)
      },
      combine(_searchQuery, _isSearchActive, _selectedThreadId, _selectedMessageId, _composeState) {
        query,
        searchActive,
        threadId,
        msgId,
        compose ->
        Five(query, searchActive, threadId, msgId, compose)
      },
      combine(mailboxDocsFlow, directoryDocsFlow, adminUsersFlow, adminInvitesFlow) {
        mailDocs,
        dirDocs,
        users,
        invites ->
        Quad(mailDocs, dirDocs, users, invites)
      },
      combine(_onboardingState, _syncError) { onboarding, syncErr -> onboarding to syncErr },
    ) { a, b, c, d ->
      val profileState = a.first
      val isLoading = profileState is ProfileLoadState.Loading
      val userDoc = (profileState as? ProfileLoadState.Loaded)?.user
      latestUserDoc = userDoc

      val allMailDocs = c.first
      val docByUiId = HashMap<Long, MailMessageDoc>(allMailDocs.size)
      val allEntities =
        allMailDocs.map { doc ->
          val uiId = docIdToUiId(doc.docId)
          docByUiId[uiId] = doc
          doc.toMessageEntity(uiId)
        }
      latestMessageDocsByUiId = docByUiId

      latestAllUsersByEmail = c.third.associateBy { it.email.lowercase() }

      val counts =
        MailboxCounts(
          inboxUnread = allMailDocs.count { it.folderEnum == MailFolder.INBOX && !it.read },
          inboxTotal = allMailDocs.count { it.folderEnum == MailFolder.INBOX },
          starredTotal = allMailDocs.count { it.starred && it.folderEnum != MailFolder.TRASH },
          sentTotal = allMailDocs.count { it.folderEnum == MailFolder.SENT },
          draftsTotal = allMailDocs.count { it.folderEnum == MailFolder.DRAFTS },
          archiveTotal = allMailDocs.count { it.folderEnum == MailFolder.ARCHIVE },
          trashTotal = allMailDocs.count { it.folderEnum == MailFolder.TRASH },
        )

      val query = b.first.trim().lowercase()
      val folder = a.fourth
      val filter = a.fifth
      val visibleMessages =
        if (query.isNotEmpty()) {
          allEntities.filter { msg ->
            msg.folderEnum != MailFolder.TRASH &&
              (msg.subject.lowercase().contains(query) ||
                msg.senderName.lowercase().contains(query) ||
                msg.senderEmail.lowercase().contains(query) ||
                msg.recipientEmails.lowercase().contains(query) ||
                msg.body.lowercase().contains(query))
          }
        } else {
          val folderList =
            if (folder == MailFolder.STARRED) {
              allEntities.filter { it.isStarred && it.folderEnum != MailFolder.TRASH }
            } else {
              allEntities.filter { it.folderEnum == folder }
            }
          if (folder == MailFolder.INBOX) {
            when (filter) {
              InboxFilter.ALL -> folderList
              InboxFilter.UNREAD -> folderList.filter { !it.isRead }
              InboxFilter.STARRED -> folderList.filter { it.isStarred }
            }
          } else {
            folderList
          }
        }

      val selectedThreadId = b.third
      val threadEntities =
        if (selectedThreadId.isNullOrBlank()) {
          emptyList()
        } else {
          allEntities
            .filter { it.threadId == selectedThreadId }
            .sortedBy { it.timestamp }
        }

      val invites = c.fourth.map { it.toInviteEntity() }
      val stats =
        AdminStats(
          activeInvites = c.fourth.count { it.isRedeemable() },
          redeemedUses = c.fourth.sumOf { it.usedCount.toInt() },
          totalMembers = c.third.size,
          totalMessages = allMailDocs.size,
        )

      AlcoveUiState(
        isLoadingProfile = isLoading,
        currentUser = userDoc?.toUserEntity(),
        currentUserAuthEmail = currentUserAuthEmail,
        isBootstrapAdmin = repository.isBootstrapAdmin(),
        isSuspended = userDoc != null && !userDoc.active,
        syncError = d.second,
        themeMode = a.second,
        activeTab = a.third,
        activeFolder = folder,
        inboxFilter = filter,
        searchQuery = b.first,
        isSearchActive = b.second,
        messages = visibleMessages,
        mailboxCounts = counts,
        selectedThreadId = selectedThreadId,
        selectedMessageId = b.fourth,
        threadMessages = threadEntities,
        composeState = b.fifth,
        activeMembers = c.second.filter { it.active }.map { it.toUserEntity() },
        allUsers = c.third.map { it.toUserEntity() },
        invites = invites,
        adminStats = stats,
        onboardingState = d.first,
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AlcoveUiState())

  // --- Onboarding ---

  fun clearOnboardingError() {
    _onboardingState.update { it.copy(errorMessage = null) }
  }

  fun validateInviteCode(rawCode: String) {
    if (rawCode.trim().length < 6) {
      _onboardingState.update { it.copy(invitePreview = null) }
      return
    }
    viewModelScope.launch {
      repository.previewInviteCode(rawCode).fold(
        onSuccess = { doc ->
          val noteSuffix = if (doc.note.isNotBlank()) " · ${doc.note}" else ""
          _onboardingState.update {
            it.copy(
              invitePreview =
                InviteValidationPreview(
                  isValid = true,
                  message = "Valid invite$noteSuffix",
                  suggestedHandle = doc.suggestedHandle,
                ),
              errorMessage = null,
            )
          }
        },
        onFailure = { err ->
          _onboardingState.update {
            it.copy(
              invitePreview =
                InviteValidationPreview(
                  isValid = false,
                  message = err.message ?: "Invalid invite code.",
                )
            )
          }
        },
      )
    }
  }

  fun claimBootstrapAdmin(displayName: String, handle: String) {
    viewModelScope.launch {
      _onboardingState.update { it.copy(isBusy = true, errorMessage = null) }
      repository.claimBootstrapAdmin(displayName, handle).fold(
        onSuccess = {
          _onboardingState.value = OnboardingUiState()
          emitMessage("Admin mailbox ready")
        },
        onFailure = { err ->
          _onboardingState.update {
            it.copy(isBusy = false, errorMessage = err.message ?: "Could not create admin account.")
          }
        },
      )
    }
  }

  fun redeemInvite(inviteCode: String, displayName: String, handle: String) {
    viewModelScope.launch {
      _onboardingState.update { it.copy(isBusy = true, errorMessage = null) }
      repository.redeemInviteAndRegister(inviteCode, displayName, handle).fold(
        onSuccess = {
          _onboardingState.value = OnboardingUiState()
          emitMessage("Welcome to Alcove!")
        },
        onFailure = { err ->
          _onboardingState.update {
            it.copy(isBusy = false, errorMessage = err.message ?: "Could not redeem invite code.")
          }
        },
      )
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { sessionPreferences.setThemeMode(mode) }
  }

  // --- Navigation & Filters ---

  fun selectTab(tab: AlcoveTab) {
    if (tab == AlcoveTab.ADMIN && latestUserDoc?.isAdmin != true) return
    _activeTab.value = tab
    if (tab == AlcoveTab.STARRED) {
      _activeFolder.value = MailFolder.STARRED
    } else if (tab == AlcoveTab.MAIL && _activeFolder.value == MailFolder.STARRED) {
      _activeFolder.value = MailFolder.INBOX
    }
    if (tab != AlcoveTab.MAIL && tab != AlcoveTab.STARRED) {
      _selectedThreadId.value = null
      _selectedMessageId.value = null
    }
  }

  fun openFolder(folder: MailFolder) {
    _activeFolder.value = folder
    _inboxFilter.value = InboxFilter.ALL
    _searchQuery.value = ""
    _isSearchActive.value = false
    _selectedThreadId.value = null
    _selectedMessageId.value = null
    _activeTab.value =
      if (folder == MailFolder.STARRED && latestUserDoc?.isAdmin != true) AlcoveTab.STARRED
      else AlcoveTab.MAIL
  }

  fun setInboxFilter(filter: InboxFilter) {
    _inboxFilter.value = filter
  }

  fun setSearchActive(active: Boolean) {
    _isSearchActive.value = active
    if (!active) _searchQuery.value = ""
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  // --- Message Operations ---

  fun openMessage(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    if (doc.folderEnum == MailFolder.DRAFTS) {
      openDraft(doc)
      return
    }
    _selectedThreadId.value = doc.threadId
    _selectedMessageId.value = message.id
    val unreadIds =
      latestMessageDocsByUiId.values
        .filter { it.threadId == doc.threadId && !it.read }
        .map { it.docId }
    if (unreadIds.isNotEmpty()) {
      viewModelScope.launch { repository.updateThreadMessages(unreadIds, read = true) }
    }
  }

  fun closeMessageDetail() {
    _selectedThreadId.value = null
    _selectedMessageId.value = null
  }

  fun toggleStar(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    viewModelScope.launch {
      repository.updateMessageFlags(doc.docId, starred = !doc.starred).onFailure {
        emitMessage("Failed to update star")
      }
    }
  }

  fun toggleRead(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    viewModelScope.launch {
      repository.updateMessageFlags(doc.docId, read = !doc.read).onFailure {
        emitMessage("Failed to update message")
      }
    }
  }

  fun archiveMessage(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    viewModelScope.launch {
      repository.updateMessageFlags(doc.docId, folder = MailFolder.ARCHIVE.name).fold(
        onSuccess = {
          if (_selectedMessageId.value == message.id) closeMessageDetail()
          emitMessage("Archived")
        },
        onFailure = { emitMessage("Failed to archive") },
      )
    }
  }

  fun archiveThread(threadId: String) {
    val ids = latestMessageDocsByUiId.values.filter { it.threadId == threadId }.map { it.docId }
    if (ids.isEmpty()) return
    viewModelScope.launch {
      repository.updateThreadMessages(ids, folder = MailFolder.ARCHIVE.name).fold(
        onSuccess = {
          closeMessageDetail()
          emitMessage("Thread archived")
        },
        onFailure = { emitMessage("Failed to archive thread") },
      )
    }
  }

  fun moveToTrash(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    viewModelScope.launch {
      val result =
        if (doc.folderEnum == MailFolder.TRASH) repository.deleteMessages(listOf(doc.docId))
        else repository.updateMessageFlags(doc.docId, folder = MailFolder.TRASH.name)
      result.fold(
        onSuccess = {
          if (_selectedMessageId.value == message.id) closeMessageDetail()
          emitMessage(
            if (doc.folderEnum == MailFolder.TRASH) "Deleted permanently" else "Moved to Trash"
          )
        },
        onFailure = { emitMessage("Failed to update message") },
      )
    }
  }

  fun moveThreadToTrash(threadId: String, alreadyInTrash: Boolean) {
    val ids = latestMessageDocsByUiId.values.filter { it.threadId == threadId }.map { it.docId }
    if (ids.isEmpty()) return
    viewModelScope.launch {
      val result =
        if (alreadyInTrash) repository.deleteMessages(ids)
        else repository.updateThreadMessages(ids, folder = MailFolder.TRASH.name)
      result.fold(
        onSuccess = {
          closeMessageDetail()
          emitMessage(if (alreadyInTrash) "Deleted permanently" else "Moved to Trash")
        },
        onFailure = { emitMessage("Failed to delete thread") },
      )
    }
  }

  fun restoreToInbox(message: MessageEntity) {
    val doc = latestMessageDocsByUiId[message.id] ?: return
    viewModelScope.launch {
      repository.updateMessageFlags(doc.docId, folder = MailFolder.INBOX.name).fold(
        onSuccess = {
          if (_selectedMessageId.value == message.id) closeMessageDetail()
          emitMessage("Moved to Inbox")
        },
        onFailure = { emitMessage("Failed to restore") },
      )
    }
  }

  fun restoreThreadToInbox(threadId: String) {
    val ids = latestMessageDocsByUiId.values.filter { it.threadId == threadId }.map { it.docId }
    if (ids.isEmpty()) return
    viewModelScope.launch {
      repository.updateThreadMessages(ids, folder = MailFolder.INBOX.name).fold(
        onSuccess = {
          closeMessageDetail()
          emitMessage("Moved to Inbox")
        },
        onFailure = { emitMessage("Failed to restore thread") },
      )
    }
  }

  fun emptyTrash() {
    val ids =
      latestMessageDocsByUiId.values
        .filter { it.folderEnum == MailFolder.TRASH }
        .map { it.docId }
    if (ids.isEmpty()) return
    viewModelScope.launch {
      repository.deleteMessages(ids).fold(
        onSuccess = {
          closeMessageDetail()
          emitMessage("Trash emptied")
        },
        onFailure = { emitMessage("Failed to empty trash") },
      )
    }
  }

  // --- Compose & Reply ---

  fun startCompose(prefillTo: String = "", prefillSubject: String = "") {
    _composeState.value =
      ComposeDraftState(to = prefillTo, subject = prefillSubject, titleLabel = "New Message")
  }

  private fun openDraft(draft: MailMessageDoc) {
    _composeState.value =
      ComposeDraftState(
        draftDocId = draft.docId,
        threadId = draft.threadId,
        to = draft.recipientEmails,
        cc = draft.ccEmails,
        showCc = draft.ccEmails.isNotBlank(),
        subject = draft.subject,
        body = draft.body,
        attachmentName = draft.attachmentName,
        titleLabel = "Edit Draft",
      )
  }

  fun startReply(message: MessageEntity, replyAll: Boolean) {
    val user = latestUserDoc ?: return
    val replySubject =
      if (message.subject.startsWith("Re:", ignoreCase = true)) message.subject
      else "Re: ${message.subject}"
    val replyTarget =
      if (message.senderEmail.equals(user.email, ignoreCase = true)) {
        message.recipientList.firstOrNull().orEmpty()
      } else {
        message.senderEmail
      }
    val ccList =
      if (replyAll) {
        (message.recipientList + message.ccList)
          .filter { !it.equals(user.email, true) && !it.equals(replyTarget, true) }
          .distinct()
          .joinToString(", ")
      } else ""
    val quotedHeader = "\n\n—\nOn message from ${message.senderName} <${message.senderEmail}>:\n"
    _composeState.value =
      ComposeDraftState(
        threadId = message.threadId,
        to = replyTarget,
        cc = ccList,
        showCc = ccList.isNotBlank(),
        subject = replySubject,
        body = quotedHeader,
        titleLabel = if (replyAll) "Reply All" else "Reply",
      )
  }

  fun startForward(message: MessageEntity) {
    val fwdSubject =
      if (message.subject.startsWith("Fwd:", ignoreCase = true)) message.subject
      else "Fwd: ${message.subject}"
    val forwardedBody =
      "\n\n——— Forwarded message ———\nFrom: ${message.senderName} <${message.senderEmail}>\nSubject: ${message.subject}\n\n${message.body}"
    _composeState.value =
      ComposeDraftState(
        to = "",
        subject = fwdSubject,
        body = forwardedBody,
        attachmentName = message.attachmentName,
        titleLabel = "Forward",
      )
  }

  fun updateCompose(transform: (ComposeDraftState) -> ComposeDraftState) {
    _composeState.update { current -> current?.let(transform)?.copy(errorMessage = null) }
  }

  fun discardCompose() {
    _composeState.value = null
  }

  fun saveCurrentDraftAndClose() {
    val sender = latestUserDoc ?: return
    val draft = _composeState.value ?: return
    if (draft.to.isBlank() && draft.subject.isBlank() && draft.body.isBlank() && draft.attachmentName == null) {
      _composeState.value = null
      return
    }
    viewModelScope.launch {
      repository
        .saveDraft(
          sender = sender,
          existingDraftDocId = draft.draftDocId,
          rawTo = draft.to,
          rawCc = draft.cc,
          subject = draft.subject,
          body = draft.body,
          threadId = draft.threadId,
          attachmentName = draft.attachmentName,
        )
        .fold(
          onSuccess = {
            _composeState.value = null
            emitMessage("Draft saved")
          },
          onFailure = { err ->
            _composeState.update { it?.copy(errorMessage = err.message ?: "Failed to save draft.") }
          },
        )
    }
  }

  fun sendCurrentCompose() {
    val sender = latestUserDoc ?: return
    val draft = _composeState.value ?: return
    viewModelScope.launch {
      _composeState.update { it?.copy(isSending = true, errorMessage = null) }
      repository
        .sendMessage(
          sender = sender,
          rawTo = draft.to,
          rawCc = draft.cc,
          subject = draft.subject,
          body = draft.body,
          threadId = draft.threadId,
          draftDocIdToDelete = draft.draftDocId,
          attachmentName = draft.attachmentName,
        )
        .fold(
          onSuccess = {
            _composeState.value = null
            emitMessage("Message sent")
          },
          onFailure = { err ->
            _composeState.update {
              it?.copy(isSending = false, errorMessage = err.message ?: "Failed to send message.")
            }
          },
        )
    }
  }

  // --- Profile ---

  fun updateDisplayName(newName: String, onComplete: (String?) -> Unit) {
    val user = latestUserDoc ?: return
    viewModelScope.launch {
      repository.updateDisplayName(user, newName).fold(
        onSuccess = {
          emitMessage("Display name updated")
          onComplete(null)
        },
        onFailure = { err -> onComplete(err.message ?: "Could not update display name.") },
      )
    }
  }

  // --- Admin Controls ---

  fun createInvite(
    code: String,
    note: String,
    suggestedHandle: String,
    maxUses: Int,
    expiresInDays: Int?,
    onResult: (Boolean, String?) -> Unit,
  ) {
    val actor = latestUserDoc ?: return
    viewModelScope.launch {
      repository.createInvite(actor, code, note, suggestedHandle, maxUses, expiresInDays).fold(
        onSuccess = { createdCode ->
          emitMessage("Invite $createdCode created")
          onResult(true, null)
        },
        onFailure = { err -> onResult(false, err.message ?: "Could not create invite.") },
      )
    }
  }

  fun revokeInvite(code: String) {
    viewModelScope.launch {
      repository.revokeInvite(code).fold(
        onSuccess = { emitMessage("Invite $code revoked") },
        onFailure = { err -> emitMessage(err.message ?: "Failed to revoke invite.") },
      )
    }
  }

  fun deleteInvite(code: String) {
    viewModelScope.launch {
      repository.deleteInvite(code).fold(
        onSuccess = { emitMessage("Invite removed") },
        onFailure = { err -> emitMessage(err.message ?: "Failed to remove invite.") },
      )
    }
  }

  fun setMemberActive(targetEmail: String, active: Boolean) {
    val target = latestAllUsersByEmail[targetEmail.lowercase()] ?: return
    viewModelScope.launch {
      repository.setMemberActive(target, active).fold(
        onSuccess = { emitMessage(if (active) "Account restored" else "Account suspended") },
        onFailure = { err -> emitMessage(err.message ?: "Failed to update member.") },
      )
    }
  }

  fun generateFreshInviteCode(): String = SecurityUtils.generateInviteCode()

  private fun emitMessage(message: String) {
    _snackbarEvents.tryEmit(message)
  }

  private fun unwrapAndSurface(error: Throwable, fallback: String) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val root = firestoreError ?: error
    Log.w(TAG, fallback, root)
    _syncError.value = root.message ?: fallback
  }

  private fun docIdToUiId(docId: String): Long =
    (docId.hashCode().toLong() and 0x7FFFFFFFL)

  private fun MailMessageDoc.toMessageEntity(uiId: Long): MessageEntity =
    MessageEntity(
      id = uiId,
      threadId = threadId,
      ownerEmail = ownerEmail,
      senderEmail = senderEmail,
      senderName = senderName,
      recipientEmails = recipientEmails,
      ccEmails = ccEmails,
      subject = subject,
      body = body,
      snippet = snippet,
      folder = folderEnum.name,
      isRead = read,
      isStarred = starred,
      attachmentUri = null,
      attachmentName = attachmentName,
      timestamp = timestampMillis,
    )

  private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
  )

  private data class Five<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
  )

  private companion object {
    const val TAG = "AlcoveVM"
    const val STOP_TIMEOUT_MS = 5000L
  }
}
