package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InboxFilter
import com.example.data.MailFolder
import com.example.data.MailboxCounts
import com.example.data.MessageEntity
import com.example.data.SecurityUtils
import com.example.ui.components.AlcoveDateFormat
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CompactFilterChip
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SearchPill
import com.example.ui.theme.AlcoveThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
  folder: MailFolder,
  messages: List<MessageEntity>,
  counts: MailboxCounts,
  inboxFilter: InboxFilter,
  searchQuery: String,
  isSearchActive: Boolean,
  selectedMessageId: Long?,
  onSearchToggle: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onFilterSelect: (InboxFilter) -> Unit,
  onOpenMessage: (MessageEntity) -> Unit,
  onToggleStar: (MessageEntity) -> Unit,
  onToggleRead: (MessageEntity) -> Unit,
  onArchive: (MessageEntity) -> Unit,
  onTrash: (MessageEntity) -> Unit,
  onRestore: (MessageEntity) -> Unit,
  onEmptyTrash: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showEmptyTrashConfirm by remember { mutableStateOf(false) }
  val colors = AlcoveThemeTokens.colors

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    // Large Apple-style minimalist header
    Column(
      modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (searchQuery.isNotBlank()) "Search" else folder.displayName,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          val subtitle =
            when {
              searchQuery.isNotBlank() ->
                "${messages.size} result${if (messages.size == 1) "" else "s"}"
              folder == MailFolder.INBOX && counts.inboxUnread > 0 ->
                "${counts.inboxUnread} unread"
              folder == MailFolder.INBOX -> "All caught up"
              else -> "${messages.size} message${if (messages.size == 1) "" else "s"}"
            }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (folder == MailFolder.TRASH && messages.isNotEmpty() && searchQuery.isBlank()) {
          IconButton(
            onClick = { showEmptyTrashConfirm = true },
            modifier = Modifier.testTag("empty_trash_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = "Empty Trash",
              tint = colors.destructive,
            )
          }
        }

        IconButton(
          onClick = { onSearchToggle(!isSearchActive) },
          modifier = Modifier.testTag("toggle_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = stringResource(R.string.cd_search),
            tint =
              if (isSearchActive) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      AnimatedVisibility(visible = isSearchActive || searchQuery.isNotBlank()) {
        SearchPill(
          query = searchQuery,
          onQueryChange = onSearchQueryChange,
          onClear = { onSearchQueryChange("") },
          placeholder = "Search sender, subject, or message",
          modifier = Modifier.padding(top = 10.dp, end = 8.dp),
        )
      }

      if (folder == MailFolder.INBOX && searchQuery.isBlank()) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(top = 12.dp, end = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CompactFilterChip(
            label = InboxFilter.ALL.label,
            selected = inboxFilter == InboxFilter.ALL,
            onClick = { onFilterSelect(InboxFilter.ALL) },
            badgeCount = counts.inboxTotal,
            modifier = Modifier.testTag("filter_all"),
          )
          CompactFilterChip(
            label = InboxFilter.UNREAD.label,
            selected = inboxFilter == InboxFilter.UNREAD,
            onClick = { onFilterSelect(InboxFilter.UNREAD) },
            badgeCount = counts.inboxUnread,
            modifier = Modifier.testTag("filter_unread"),
          )
          CompactFilterChip(
            label = InboxFilter.STARRED.label,
            selected = inboxFilter == InboxFilter.STARRED,
            onClick = { onFilterSelect(InboxFilter.STARRED) },
            badgeCount = counts.starredTotal,
            modifier = Modifier.testTag("filter_starred"),
          )
        }
      }
    }

    if (messages.isEmpty()) {
      EmptyMailboxView(
        folder = folder,
        isSearching = searchQuery.isNotBlank(),
        modifier = Modifier.weight(1f),
      )
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("message_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
      ) {
        itemsIndexed(
          items = messages,
          key = { _, item -> "${folder.name}_${item.id}" },
        ) { index, message ->
          val isFirst = index == 0
          val isLast = index == messages.lastIndex
          val isSelected = selectedMessageId == message.id
          val shape =
            when {
              isFirst && isLast -> RoundedCornerShape(22.dp)
              isFirst -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
              isLast -> RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
              else -> RoundedCornerShape(0.dp)
            }

          SwipeableMessageRow(
            message = message,
            folder = folder,
            shape = shape,
            isSelected = isSelected,
            onOpen = { onOpenMessage(message) },
            onToggleStar = { onToggleStar(message) },
            onToggleRead = { onToggleRead(message) },
            onArchive = { onArchive(message) },
            onTrash = { onTrash(message) },
            onRestore = { onRestore(message) },
          )

          if (!isLast) {
            Box(
              modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
            ) {
              HairlineDivider(modifier = Modifier.padding(start = 74.dp))
            }
          }
        }
      }
    }
  }

  if (showEmptyTrashConfirm) {
    AlertDialog(
      onDismissRequest = { showEmptyTrashConfirm = false },
      title = { Text("Empty Trash?") },
      text = {
        Text("All messages in Trash will be permanently deleted from your mailbox.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showEmptyTrashConfirm = false
            onEmptyTrash()
          }
        ) {
          Text("Empty Trash", color = colors.destructive)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEmptyTrashConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableMessageRow(
  message: MessageEntity,
  folder: MailFolder,
  shape: RoundedCornerShape,
  isSelected: Boolean,
  onOpen: () -> Unit,
  onToggleStar: () -> Unit,
  onToggleRead: () -> Unit,
  onArchive: () -> Unit,
  onTrash: () -> Unit,
  onRestore: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val colors = AlcoveThemeTokens.colors

  val dismissState =
    rememberSwipeToDismissBoxState(
      confirmValueChange = { value ->
        when (value) {
          SwipeToDismissBoxValue.StartToEnd -> {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (folder == MailFolder.TRASH) onRestore() else onToggleRead()
            false
          }
          SwipeToDismissBoxValue.EndToStart -> {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (folder == MailFolder.INBOX) onArchive() else onTrash()
            true
          }
          SwipeToDismissBoxValue.Settled -> false
        }
      }
    )

  SwipeToDismissBox(
    state = dismissState,
    modifier = Modifier.clip(shape),
    backgroundContent = {
      val direction = dismissState.dismissDirection
      val bgColor by animateColorAsState(
        targetValue =
          when (direction) {
            SwipeToDismissBoxValue.StartToEnd ->
              if (folder == MailFolder.TRASH) colors.success else MaterialTheme.colorScheme.primary
            SwipeToDismissBoxValue.EndToStart ->
              if (folder == MailFolder.INBOX) Color(0xFF5E5CE6) else colors.destructive
            else -> Color.Transparent
          },
        label = "swipe_bg",
      )
      Box(
        modifier = Modifier.fillMaxSize().background(bgColor).padding(horizontal = 24.dp),
        contentAlignment =
          if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart
          else Alignment.CenterEnd,
      ) {
        if (direction == SwipeToDismissBoxValue.StartToEnd) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector =
                when {
                  folder == MailFolder.TRASH -> Icons.Rounded.RestoreFromTrash
                  message.isRead -> Icons.Outlined.MarkEmailUnread
                  else -> Icons.Outlined.MarkEmailRead
                },
              contentDescription = null,
              tint = Color.White,
            )
            Text(
              text =
                when {
                  folder == MailFolder.TRASH -> "Restore"
                  message.isRead -> "Unread"
                  else -> "Read"
                },
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else if (direction == SwipeToDismissBoxValue.EndToStart) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text =
                when (folder) {
                  MailFolder.INBOX -> "Archive"
                  MailFolder.TRASH -> "Delete"
                  else -> "Trash"
                },
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
            Icon(
              imageVector =
                if (folder == MailFolder.INBOX) Icons.Outlined.Archive
                else Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = Color.White,
            )
          }
        }
      }
    },
  ) {
    val rowBg =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
      else MaterialTheme.colorScheme.surface

    val counterpartLabel =
      when (folder) {
        MailFolder.SENT -> "To: ${message.recipientEmails.substringBefore("@")}"
        MailFolder.DRAFTS -> "Draft"
        else -> message.senderName
      }
    val avatarSeed =
      if (folder == MailFolder.SENT) message.recipientEmails else message.senderEmail
    val isUnread = !message.isRead && folder != MailFolder.SENT && folder != MailFolder.DRAFTS

    Surface(
      color = rowBg,
      modifier =
        Modifier
          .fillMaxWidth()
          .clickable(onClick = onOpen)
          .testTag("message_row_${message.id}"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Box(contentAlignment = Alignment.CenterStart) {
          AvatarCircle(
            name = if (folder == MailFolder.SENT) message.recipientEmails else message.senderName,
            colorIndex = SecurityUtils.pickAvatarColorIndex(avatarSeed),
            size = 44.dp,
          )
          if (isUnread) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopStart)
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = counterpartLabel,
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                  fontSize = 15.5.sp,
                ),
              color =
                if (folder == MailFolder.DRAFTS) colors.destructive
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = AlcoveDateFormat.formatRelative(message.timestamp),
              style = MaterialTheme.typography.labelMedium,
              color =
                if (isUnread) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = message.subject.ifBlank { "(No Subject)" },
              style =
                MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Medium,
                ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (message.attachmentUri != null) {
              Icon(
                imageVector = Icons.Rounded.Attachment,
                contentDescription = "Has attachment",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text = message.snippet.ifBlank { " " },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (folder != MailFolder.TRASH && folder != MailFolder.DRAFTS) {
          IconButton(
            onClick = onToggleStar,
            modifier = Modifier.testTag("star_toggle_${message.id}"),
          ) {
            Icon(
              imageVector =
                if (message.isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
              contentDescription =
                if (message.isStarred) stringResource(R.string.action_unstar)
                else stringResource(R.string.action_star),
              tint =
                if (message.isStarred) colors.star
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }
      }
    }
  }
}

@Composable
internal fun EmptyMailboxView(
  folder: MailFolder,
  isSearching: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = AlcoveThemeTokens.colors
  val title =
    when {
      isSearching -> "No matching messages"
      folder == MailFolder.INBOX -> "Inbox Zero"
      folder == MailFolder.STARRED -> "No starred mail"
      folder == MailFolder.SENT -> "Nothing sent yet"
      folder == MailFolder.DRAFTS -> "No saved drafts"
      folder == MailFolder.ARCHIVE -> "Archive is empty"
      MailFolder.TRASH == folder -> "Trash is clear"
      else -> "Nothing here yet"
    }
  val subtitle =
    when {
      isSearching -> "Try searching another name, subject, or keyword."
      folder == MailFolder.INBOX -> "Quiet and clear. New @alcovemail.com messages will arrive here."
      folder == MailFolder.STARRED -> "Star important notes to keep them close at hand."
      folder == MailFolder.SENT -> "Messages you send to Alcove members appear here."
      folder == MailFolder.DRAFTS -> "Unfinished messages save safely until you’re ready."
      folder == MailFolder.ARCHIVE -> "Swipe left on any inbox email to archive it."
      else -> "Deleted messages appear here before removal."
    }

  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 36.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(R.drawable.img_empty_inbox),
      contentDescription = stringResource(R.string.cd_empty_inbox),
      contentScale = ContentScale.Crop,
      modifier =
        Modifier
          .size(width = 210.dp, height = 154.dp)
          .clip(RoundedCornerShape(24.dp))
          .alpha(if (colors.isDark) 0.72f else 1f),
    )
    Spacer(modifier = Modifier.height(22.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}
