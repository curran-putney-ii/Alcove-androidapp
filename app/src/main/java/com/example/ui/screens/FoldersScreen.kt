package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MailFolder
import com.example.data.MailboxCounts
import com.example.data.UserEntity
import com.example.ui.components.GroupedCard
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.AlcoveThemeTokens

@Composable
fun FoldersScreen(
  currentUser: UserEntity,
  activeFolder: MailFolder,
  counts: MailboxCounts,
  onSelectFolder: (MailFolder) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = AlcoveThemeTokens.colors

  val primaryFolders =
    listOf(
      FolderItem(MailFolder.INBOX, Icons.Outlined.Inbox, MaterialTheme.colorScheme.primary, counts.inboxUnread, true),
      FolderItem(MailFolder.STARRED, Icons.Outlined.StarOutline, colors.star, counts.starredTotal, false),
      FolderItem(MailFolder.SENT, Icons.Outlined.Send, Color(0xFF5E5CE6), counts.sentTotal, false),
      FolderItem(MailFolder.DRAFTS, Icons.Outlined.Drafts, Color(0xFF6E6E73), counts.draftsTotal, false),
    )

  val secondaryFolders =
    listOf(
      FolderItem(MailFolder.ARCHIVE, Icons.Outlined.Archive, colors.success, counts.archiveTotal, false),
      FolderItem(MailFolder.TRASH, Icons.Outlined.DeleteOutline, colors.destructive, counts.trashTotal, false),
    )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
      Text(
        text = "Mailboxes",
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = currentUser.email,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
      text = "ALCOVE",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )

    GroupedCard {
      primaryFolders.forEachIndexed { index, item ->
        FolderRow(
          item = item,
          selected = item.folder == activeFolder,
          onClick = { onSelectFolder(item.folder) },
        )
        if (index != primaryFolders.lastIndex) {
          HairlineDivider(modifier = Modifier.padding(start = 58.dp))
        }
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = "ORGANIZE",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )

    GroupedCard {
      secondaryFolders.forEachIndexed { index, item ->
        FolderRow(
          item = item,
          selected = item.folder == activeFolder,
          onClick = { onSelectFolder(item.folder) },
        )
        if (index != secondaryFolders.lastIndex) {
          HairlineDivider(modifier = Modifier.padding(start = 58.dp))
        }
      }
    }

    Spacer(modifier = Modifier.height(100.dp))
  }
}

private data class FolderItem(
  val folder: MailFolder,
  val icon: ImageVector,
  val tint: Color,
  val count: Int,
  val emphasizeCount: Boolean,
)

@Composable
private fun FolderRow(
  item: FolderItem,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(56.dp)
        .background(
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else Color.Transparent
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp)
        .testTag("folder_row_${item.folder.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(item.tint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = item.icon,
        contentDescription = null,
        tint = item.tint,
        modifier = Modifier.size(18.dp),
      )
    }

    Spacer(modifier = Modifier.width(14.dp))

    Text(
      text = item.folder.displayName,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )

    if (item.count > 0) {
      Text(
        text = item.count.toString(),
        style =
          MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (item.emphasizeCount) FontWeight.SemiBold else FontWeight.Normal
          ),
        color =
          if (item.emphasizeCount) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.width(6.dp))
    }

    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
      modifier = Modifier.size(20.dp),
    )
  }
}
