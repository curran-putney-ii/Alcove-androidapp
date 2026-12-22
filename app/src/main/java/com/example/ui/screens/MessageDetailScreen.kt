package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.ReplyAll
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MailFolder
import com.example.data.MessageEntity
import com.example.data.SecurityUtils
import com.example.ui.components.AlcoveDateFormat
import com.example.ui.components.AvatarCircle
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.AlcoveThemeTokens

@Composable
fun MessageDetailScreen(
  threadMessages: List<MessageEntity>,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onReply: (MessageEntity, Boolean) -> Unit,
  onForward: (MessageEntity) -> Unit,
  onToggleStar: (MessageEntity) -> Unit,
  onArchiveThread: (String) -> Unit,
  onTrashThread: (String, Boolean) -> Unit,
  onRestoreThread: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (showBackButton) {
    BackHandler(onBack = onBack)
  }

  val colors = AlcoveThemeTokens.colors
  val latest = threadMessages.lastOrNull()
  if (latest == null) {
    Box(
      modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Select a message to read",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val inTrash = latest.folderEnum == MailFolder.TRASH
  val inArchive = latest.folderEnum == MailFolder.ARCHIVE

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    // Minimal top toolbar
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showBackButton) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }
      } else {
        Spacer(modifier = Modifier.width(12.dp))
      }

      Spacer(modifier = Modifier.weight(1f))

      if (inTrash || inArchive) {
        IconButton(
          onClick = { onRestoreThread(latest.threadId) },
          modifier = Modifier.testTag("detail_restore_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestoreFromTrash,
            contentDescription = stringResource(R.string.action_restore),
            tint = colors.success,
          )
        }
      } else {
        IconButton(
          onClick = { onArchiveThread(latest.threadId) },
          modifier = Modifier.testTag("detail_archive_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Archive,
            contentDescription = stringResource(R.string.action_archive),
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      IconButton(
        onClick = { onToggleStar(latest) },
        modifier = Modifier.testTag("detail_star_button"),
      ) {
        Icon(
          imageVector = if (latest.isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
          contentDescription =
            if (latest.isStarred) stringResource(R.string.action_unstar)
            else stringResource(R.string.action_star),
          tint = if (latest.isStarred) colors.star else MaterialTheme.colorScheme.onBackground,
        )
      }

      IconButton(
        onClick = { onTrashThread(latest.threadId, inTrash) },
        modifier = Modifier.testTag("detail_trash_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription =
            if (inTrash) stringResource(R.string.action_delete_forever)
            else stringResource(R.string.action_trash),
          tint = if (inTrash) colors.destructive else MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    HairlineDivider()

    // Scrollable thread content
    Column(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = latest.subject.ifBlank { "(No Subject)" },
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )

      if (threadMessages.size > 1) {
        Text(
          text = "${threadMessages.size} messages in thread",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      threadMessages.forEachIndexed { index, msg ->
        val isLatest = index == threadMessages.lastIndex
        ThreadMessageCard(
          message = msg,
          initiallyExpanded = isLatest,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
    }

    // Bottom minimalist action bar
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        HairlineDivider()
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          ReaderActionItem(
            icon = Icons.AutoMirrored.Rounded.Reply,
            label = stringResource(R.string.action_reply),
            onClick = { onReply(latest, false) },
            modifier = Modifier.testTag("detail_reply_button"),
          )
          ReaderActionItem(
            icon = Icons.AutoMirrored.Rounded.ReplyAll,
            label = stringResource(R.string.action_reply_all),
            onClick = { onReply(latest, true) },
            modifier = Modifier.testTag("detail_reply_all_button"),
          )
          ReaderActionItem(
            icon = Icons.AutoMirrored.Rounded.Forward,
            label = stringResource(R.string.action_forward),
            onClick = { onForward(latest) },
            modifier = Modifier.testTag("detail_forward_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun ThreadMessageCard(
  message: MessageEntity,
  initiallyExpanded: Boolean,
) {
  var expanded by remember(message.id) { mutableStateOf(initiallyExpanded) }
  val colors = AlcoveThemeTokens.colors

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(0.75.dp, colors.hairline, RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AvatarCircle(
          name = message.senderName,
          colorIndex = SecurityUtils.pickAvatarColorIndex(message.senderEmail),
          size = 40.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = message.senderName,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = AlcoveDateFormat.formatRelative(message.timestamp),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text =
              if (expanded) message.senderEmail
              else message.snippet.ifBlank { "(Empty message)" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (expanded) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "To: ${message.recipientEmails}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (message.ccEmails.isNotBlank()) {
              Text(
                text = "Cc: ${message.ccEmails}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = AlcoveDateFormat.formatFull(message.timestamp),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = message.body.ifBlank { " " },
          style =
            MaterialTheme.typography.bodyLarge.copy(
              lineHeight = 25.sp,
              fontSize = 15.5.sp,
            ),
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (!message.attachmentUri.isNullOrBlank() || !message.attachmentName.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(16.dp))
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier
                .fillMaxWidth()
                .border(0.75.dp, colors.hairline, RoundedCornerShape(16.dp)),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier =
                  Modifier.padding(
                    start = 4.dp,
                    end = 4.dp,
                    top = 2.dp,
                    bottom = if (!message.attachmentUri.isNullOrBlank()) 8.dp else 2.dp,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Attachment,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = message.attachmentName ?: "Attached photo",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (!message.attachmentUri.isNullOrBlank()) {
                AsyncImage(
                  model = message.attachmentUri,
                  contentDescription = stringResource(R.string.cd_attachment_preview),
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(210.dp)
                      .clip(RoundedCornerShape(12.dp)),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReaderActionItem(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
