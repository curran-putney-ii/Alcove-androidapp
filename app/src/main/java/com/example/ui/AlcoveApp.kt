package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MailFolder
import com.example.ui.components.AlcoveMonogramMark
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineBanner
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ComposeScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.MessageDetailScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AlcoveThemeTokens
import kotlinx.coroutines.launch

@Composable
fun AlcoveApp(
  state: AlcoveUiState,
  viewModel: AlcoveViewModel,
  onSignOut: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  if (state.isLoadingProfile) {
    Box(
      modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 2.5.dp,
      )
    }
    return
  }

  val currentUser = state.currentUser
  if (currentUser == null) {
    OnboardingScreen(
      authEmail = state.currentUserAuthEmail,
      isBootstrapAdmin = state.isBootstrapAdmin,
      onboardingState = state.onboardingState,
      onClearError = viewModel::clearOnboardingError,
      onValidateInvite = viewModel::validateInviteCode,
      onClaimAdmin = viewModel::claimBootstrapAdmin,
      onRedeemInvite = viewModel::redeemInvite,
      onSignOut = onSignOut,
    )
    return
  }

  if (state.isSuspended) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        AlcoveMonogramMark(size = 56.dp, darkBadge = !AlcoveThemeTokens.colors.isDark)
        Text(text = "Account Suspended", style = MaterialTheme.typography.headlineMedium)
        Text(
          text = "Your @alcovemail.com mailbox has been suspended by an administrator.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Button(onClick = onSignOut) { Text("Sign Out") }
      }
    }
    return
  }

  val composeState = state.composeState
  if (composeState != null) {
    ComposeScreen(
      currentUser = currentUser,
      composeState = composeState,
      activeMembers = state.activeMembers,
      onUpdate = viewModel::updateCompose,
      onSend = viewModel::sendCurrentCompose,
      onSaveDraftAndClose = viewModel::saveCurrentDraftAndClose,
      onDiscard = viewModel::discardCompose,
    )
    return
  }

  val tabs =
    remember(currentUser.isAdmin) {
      if (currentUser.isAdmin) {
        listOf(AlcoveTab.MAIL, AlcoveTab.FOLDERS, AlcoveTab.ADMIN, AlcoveTab.SETTINGS)
      } else {
        listOf(AlcoveTab.MAIL, AlcoveTab.STARRED, AlcoveTab.FOLDERS, AlcoveTab.SETTINGS)
      }
    }

  val colors = AlcoveThemeTokens.colors

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    val isExpanded = maxWidth >= 840.dp
    val showDetailFullScreen = !isExpanded && state.selectedThreadId != null

    if (!showDetailFullScreen && state.activeTab != AlcoveTab.MAIL) {
      BackHandler { viewModel.selectTab(AlcoveTab.MAIL) }
    }

    if (showDetailFullScreen) {
      Scaffold(
        snackbarHost = {
          SnackbarHost(snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              shape = RoundedCornerShape(14.dp),
              containerColor = MaterialTheme.colorScheme.onBackground,
              contentColor = MaterialTheme.colorScheme.background,
            )
          }
        },
        containerColor = MaterialTheme.colorScheme.background,
      ) { innerPadding ->
        MessageDetailScreen(
          threadMessages = state.threadMessages,
          showBackButton = true,
          onBack = viewModel::closeMessageDetail,
          onReply = viewModel::startReply,
          onForward = viewModel::startForward,
          onToggleStar = viewModel::toggleStar,
          onArchiveThread = viewModel::archiveThread,
          onTrashThread = viewModel::moveThreadToTrash,
          onRestoreThread = viewModel::restoreThreadToInbox,
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
      }
    } else if (isExpanded) {
      Scaffold(
        snackbarHost = {
          SnackbarHost(snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              shape = RoundedCornerShape(14.dp),
              containerColor = MaterialTheme.colorScheme.onBackground,
              contentColor = MaterialTheme.colorScheme.background,
            )
          }
        },
        floatingActionButton = {
          if (state.activeTab == AlcoveTab.MAIL || state.activeTab == AlcoveTab.STARRED) {
            ExtendedFloatingActionButton(
              onClick = { viewModel.startCompose() },
              icon = {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = stringResource(R.string.cd_compose),
                )
              },
              text = { Text(stringResource(R.string.action_compose)) },
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.testTag("fab_compose"),
            )
          }
        },
        containerColor = MaterialTheme.colorScheme.background,
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            header = {
              Spacer(modifier = Modifier.height(8.dp))
              AlcoveMonogramMark(size = 40.dp, darkBadge = !colors.isDark)
              Spacer(modifier = Modifier.height(12.dp))
            },
          ) {
            tabs.forEach { tab ->
              val selected = state.activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  TabBadgeIcon(
                    tab = tab,
                    selected = selected,
                    unreadCount = state.mailboxCounts.inboxUnread,
                  )
                },
                label = { Text(tabLabel(tab, state.activeFolder)) },
                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
              )
            }
          }

          Box(modifier = Modifier.width(0.75.dp).fillMaxHeight().background(colors.hairline))

          Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            state.syncError?.let { err ->
              InlineBanner(
                message = err,
                isError = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
              )
            }

            when (state.activeTab) {
              AlcoveTab.MAIL, AlcoveTab.STARRED -> {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  InboxScreen(
                    folder = state.activeFolder,
                    messages = state.messages,
                    counts = state.mailboxCounts,
                    inboxFilter = state.inboxFilter,
                    searchQuery = state.searchQuery,
                    isSearchActive = state.isSearchActive,
                    selectedMessageId = state.selectedMessageId,
                    onSearchToggle = viewModel::setSearchActive,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterSelect = viewModel::setInboxFilter,
                    onOpenMessage = viewModel::openMessage,
                    onToggleStar = viewModel::toggleStar,
                    onToggleRead = viewModel::toggleRead,
                    onArchive = viewModel::archiveMessage,
                    onTrash = viewModel::moveToTrash,
                    onRestore = viewModel::restoreToInbox,
                    onEmptyTrash = viewModel::emptyTrash,
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                  )
                  Box(modifier = Modifier.width(0.75.dp).fillMaxHeight().background(colors.hairline))
                  MessageDetailScreen(
                    threadMessages = state.threadMessages,
                    showBackButton = false,
                    onBack = viewModel::closeMessageDetail,
                    onReply = viewModel::startReply,
                    onForward = viewModel::startForward,
                    onToggleStar = viewModel::toggleStar,
                    onArchiveThread = viewModel::archiveThread,
                    onTrashThread = viewModel::moveThreadToTrash,
                    onRestoreThread = viewModel::restoreThreadToInbox,
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                  )
                }
              }
              AlcoveTab.FOLDERS -> {
                FoldersScreen(
                  currentUser = currentUser,
                  activeFolder = state.activeFolder,
                  counts = state.mailboxCounts,
                  onSelectFolder = viewModel::openFolder,
                  modifier = Modifier.weight(1f),
                )
              }
              AlcoveTab.ADMIN -> {
                AdminScreen(
                  currentUser = currentUser,
                  stats = state.adminStats,
                  invites = state.invites,
                  users = state.allUsers,
                  onGenerateCode = viewModel::generateFreshInviteCode,
                  onCreateInvite = { code, note, handle, maxUses, days, onResult ->
                    viewModel.createInvite(code, note, handle, maxUses, days) { ok, err ->
                      if (ok) {
                        val found = state.invites.firstOrNull { it.code == code }
                        onResult(
                          found
                            ?: com.example.data.InviteCodeEntity(
                              code = code,
                              note = note,
                              suggestedHandle = handle,
                              maxUses = maxUses,
                              createdByEmail = currentUser.email,
                            ),
                          null,
                        )
                      } else {
                        onResult(null, err)
                      }
                    }
                  },
                  onRevokeInvite = viewModel::revokeInvite,
                  onDeleteInvite = viewModel::deleteInvite,
                  onSetMemberActive = viewModel::setMemberActive,
                  onMessageMember = { email -> viewModel.startCompose(prefillTo = email) },
                  onShowToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                  modifier = Modifier.weight(1f),
                )
              }
              AlcoveTab.SETTINGS -> {
                SettingsScreen(
                  currentUser = currentUser,
                  connectedAuthEmail = state.currentUserAuthEmail,
                  themeMode = state.themeMode,
                  onThemeModeChange = viewModel::setThemeMode,
                  onUpdateDisplayName = viewModel::updateDisplayName,
                  onSignOut = onSignOut,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    } else {
      Scaffold(
        snackbarHost = {
          SnackbarHost(snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              shape = RoundedCornerShape(14.dp),
              containerColor = MaterialTheme.colorScheme.onBackground,
              contentColor = MaterialTheme.colorScheme.background,
            )
          }
        },
        floatingActionButton = {
          if (state.activeTab == AlcoveTab.MAIL || state.activeTab == AlcoveTab.STARRED) {
            ExtendedFloatingActionButton(
              onClick = { viewModel.startCompose() },
              icon = {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = stringResource(R.string.cd_compose),
                )
              },
              text = { Text("Compose") },
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.testTag("fab_compose"),
            )
          }
        },
        bottomBar = {
          Box(modifier = Modifier.fillMaxWidth()) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              tonalElevation = 0.dp,
            ) {
              tabs.forEach { tab ->
                val selected = state.activeTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { viewModel.selectTab(tab) },
                  icon = {
                    TabBadgeIcon(
                      tab = tab,
                      selected = selected,
                      unreadCount = state.mailboxCounts.inboxUnread,
                    )
                  },
                  label = {
                    Text(
                      text = tabLabel(tab, state.activeFolder),
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                    )
                  },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    ),
                  modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                )
              }
            }
            HairlineDivider(modifier = Modifier.align(Alignment.TopCenter))
          }
        },
        containerColor = MaterialTheme.colorScheme.background,
      ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          state.syncError?.let { err ->
            InlineBanner(
              message = err,
              isError = true,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
          }
          AnimatedContent(
            targetState = state.activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "main_tab_switch",
          ) { tab ->
            when (tab) {
              AlcoveTab.MAIL, AlcoveTab.STARRED -> {
                InboxScreen(
                  folder = state.activeFolder,
                  messages = state.messages,
                  counts = state.mailboxCounts,
                  inboxFilter = state.inboxFilter,
                  searchQuery = state.searchQuery,
                  isSearchActive = state.isSearchActive,
                  selectedMessageId = state.selectedMessageId,
                  onSearchToggle = viewModel::setSearchActive,
                  onSearchQueryChange = viewModel::updateSearchQuery,
                  onFilterSelect = viewModel::setInboxFilter,
                  onOpenMessage = viewModel::openMessage,
                  onToggleStar = viewModel::toggleStar,
                  onToggleRead = viewModel::toggleRead,
                  onArchive = viewModel::archiveMessage,
                  onTrash = viewModel::moveToTrash,
                  onRestore = viewModel::restoreToInbox,
                  onEmptyTrash = viewModel::emptyTrash,
                )
              }
              AlcoveTab.FOLDERS -> {
                FoldersScreen(
                  currentUser = currentUser,
                  activeFolder = state.activeFolder,
                  counts = state.mailboxCounts,
                  onSelectFolder = viewModel::openFolder,
                )
              }
              AlcoveTab.ADMIN -> {
                AdminScreen(
                  currentUser = currentUser,
                  stats = state.adminStats,
                  invites = state.invites,
                  users = state.allUsers,
                  onGenerateCode = viewModel::generateFreshInviteCode,
                  onCreateInvite = { code, note, handle, maxUses, days, onResult ->
                    viewModel.createInvite(code, note, handle, maxUses, days) { ok, err ->
                      if (ok) {
                        onResult(
                          com.example.data.InviteCodeEntity(
                            code = code,
                            note = note,
                            suggestedHandle = handle,
                            maxUses = maxUses,
                            createdByEmail = currentUser.email,
                          ),
                          null,
                        )
                      } else {
                        onResult(null, err)
                      }
                    }
                  },
                  onRevokeInvite = viewModel::revokeInvite,
                  onDeleteInvite = viewModel::deleteInvite,
                  onSetMemberActive = viewModel::setMemberActive,
                  onMessageMember = { email -> viewModel.startCompose(prefillTo = email) },
                  onShowToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                )
              }
              AlcoveTab.SETTINGS -> {
                SettingsScreen(
                  currentUser = currentUser,
                  connectedAuthEmail = state.currentUserAuthEmail,
                  themeMode = state.themeMode,
                  onThemeModeChange = viewModel::setThemeMode,
                  onUpdateDisplayName = viewModel::updateDisplayName,
                  onSignOut = onSignOut,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun tabLabel(tab: AlcoveTab, activeFolder: MailFolder): String {
  return when (tab) {
    AlcoveTab.MAIL -> activeFolder.displayName
    else -> tab.label
  }
}

@Composable
private fun TabBadgeIcon(
  tab: AlcoveTab,
  selected: Boolean,
  unreadCount: Int,
) {
  val icon: ImageVector =
    when (tab) {
      AlcoveTab.MAIL -> if (selected) Icons.Filled.Inbox else Icons.Outlined.Inbox
      AlcoveTab.STARRED -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
      AlcoveTab.FOLDERS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
      AlcoveTab.ADMIN ->
        if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
      AlcoveTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }

  if (tab == AlcoveTab.MAIL && unreadCount > 0) {
    BadgedBox(
      badge = {
        Badge(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = Color.White,
        ) {
          Text(text = if (unreadCount > 99) "99+" else unreadCount.toString())
        }
      }
    ) {
      Icon(imageVector = icon, contentDescription = tab.label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.label)
  }
}
