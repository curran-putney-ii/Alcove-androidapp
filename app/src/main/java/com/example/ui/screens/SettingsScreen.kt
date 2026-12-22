package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.data.UserEntity
import com.example.ui.components.AlcoveDateFormat
import com.example.ui.components.AlcoveSegmentedControl
import com.example.ui.components.AvatarCircle
import com.example.ui.components.GroupedCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlcoveThemeTokens

@Composable
fun SettingsScreen(
  currentUser: UserEntity,
  connectedAuthEmail: String,
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  onUpdateDisplayName: (String, (String?) -> Unit) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = AlcoveThemeTokens.colors
  var showEditName by remember { mutableStateOf(false) }
  var showSignOutConfirm by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Text(
      text = "Settings",
      style = MaterialTheme.typography.displayMedium,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )

    Spacer(modifier = Modifier.height(14.dp))

    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier =
        Modifier
          .fillMaxWidth()
          .border(0.75.dp, colors.hairline, RoundedCornerShape(24.dp)),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AvatarCircle(
          name = currentUser.displayName,
          colorIndex = currentUser.avatarColorIndex,
          size = 58.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = currentUser.displayName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            StatusPill(
              text = if (currentUser.isAdmin) "Admin" else "Member",
              containerColor =
                if (currentUser.isAdmin) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              contentColor =
                if (currentUser.isAdmin) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = currentUser.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Member since ${AlcoveDateFormat.formatDateOnly(currentUser.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = "APPEARANCE",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )

    GroupedCard {
      Column(modifier = Modifier.padding(14.dp)) {
        AlcoveSegmentedControl(
          options = ThemeMode.entries.map { it.label },
          selectedIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0),
          onSelect = { idx -> onThemeModeChange(ThemeMode.entries[idx]) },
          testTagPrefix = "theme_segment",
        )
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = "ACCOUNT",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )

    GroupedCard {
      SettingsActionRow(
        icon = Icons.Outlined.Person,
        iconTint = MaterialTheme.colorScheme.primary,
        title = "Display Name",
        subtitle = currentUser.displayName,
        onClick = { showEditName = true },
        modifier = Modifier.testTag("settings_edit_name"),
      )
      HairlineDivider(modifier = Modifier.padding(start = 58.dp))
      SettingsInfoRow(
        icon = Icons.Outlined.CloudDone,
        iconTint = colors.success,
        title = "Shared Cloud Sync",
        subtitle = "Connected via Google ($connectedAuthEmail). Messages & invites sync between Android and Web.",
      )
      currentUser.invitedByCode?.let { inviteCode ->
        HairlineDivider(modifier = Modifier.padding(start = 58.dp))
        SettingsInfoRow(
          icon = Icons.Outlined.Badge,
          iconTint = colors.warning,
          title = "Invite Code Used",
          subtitle = inviteCode,
        )
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = "PRIVACY",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )

    GroupedCard {
      SettingsInfoRow(
        icon = Icons.Outlined.Shield,
        iconTint = Color(0xFF5E5CE6),
        title = "Isolated mailboxes",
        subtitle = "Security rules restrict every mailbox to its owner. Only admins can create or revoke invite codes.",
      )
    }

    Spacer(modifier = Modifier.height(26.dp))

    Button(
      onClick = { showSignOutConfirm = true },
      shape = RoundedCornerShape(18.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = colors.destructive,
        ),
      modifier =
        Modifier
          .fillMaxWidth()
          .height(54.dp)
          .border(0.75.dp, colors.hairline, RoundedCornerShape(18.dp))
          .testTag("settings_sign_out_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.Logout,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Sign Out",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      )
    }

    Spacer(modifier = Modifier.height(100.dp))
  }

  if (showEditName) {
    var nameInput by remember { mutableStateOf(currentUser.displayName) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { showEditName = false },
      title = { Text("Display Name") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          AlcoveTextField(
            value = nameInput,
            onValueChange = { nameInput = it; errorMsg = null },
            label = "Name shown on sent mail",
            placeholder = "Your name",
          )
          AnimatedVisibility(visible = errorMsg != null) {
            errorMsg?.let { InlineBanner(message = it, isError = true) }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateDisplayName(nameInput) { err ->
              if (err == null) showEditName = false else errorMsg = err
            }
          }
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showEditName = false }) { Text("Cancel") }
      },
    )
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      title = { Text("Sign out of Alcove?") },
      text = { Text("You can sign back in anytime on Android or Web.") },
      confirmButton = {
        TextButton(
          onClick = {
            showSignOutConfirm = false
            onSignOut()
          }
        ) { Text("Sign Out", color = colors.destructive) }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(iconTint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun SettingsInfoRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(iconTint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
