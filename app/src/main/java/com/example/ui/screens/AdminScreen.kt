package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AdminStats
import com.example.data.AlcoveConstants
import com.example.data.InviteCodeEntity
import com.example.data.InviteStatus
import com.example.data.SecurityUtils
import com.example.data.UserEntity
import com.example.ui.components.AlcoveDateFormat
import com.example.ui.components.AlcoveSegmentedControl
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CompactFilterChip
import com.example.ui.components.InlineBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlcoveThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
  currentUser: UserEntity,
  stats: AdminStats,
  invites: List<InviteCodeEntity>,
  users: List<UserEntity>,
  onGenerateCode: () -> String,
  onCreateInvite: (
    code: String,
    note: String,
    suggestedHandle: String,
    maxUses: Int,
    expiresInDays: Int?,
    onResult: (InviteCodeEntity?, String?) -> Unit,
  ) -> Unit,
  onRevokeInvite: (String) -> Unit,
  onDeleteInvite: (String) -> Unit,
  onSetMemberActive: (String, Boolean) -> Unit,
  onMessageMember: (String) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = AlcoveThemeTokens.colors
  var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
  var showCreateSheet by remember { mutableStateOf(false) }
  var inviteToDelete by remember { mutableStateOf<InviteCodeEntity?>(null) }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    // Large Apple-minimal header with New Invite pill
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Admin Console",
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Invitations & @alcovemail.com directory",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Button(
        onClick = { showCreateSheet = true },
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.height(48.dp).testTag("admin_new_invite_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Invite",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Compact stats grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AdminStatCard(
            label = "Active",
            value = stats.activeInvites.toString(),
            accent = colors.success,
            modifier = Modifier.weight(1f),
          )
          AdminStatCard(
            label = "Redeemed",
            value = stats.redeemedUses.toString(),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          AdminStatCard(
            label = "Members",
            value = stats.totalMembers.toString(),
            accent = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
          )
          AdminStatCard(
            label = "Mail",
            value = stats.totalMessages.toString(),
            accent = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Segmented toggle
      item {
        AlcoveSegmentedControl(
          options = listOf("Invite Codes (${invites.size})", "Members (${users.size})"),
          selectedIndex = sectionIndex,
          onSelect = { sectionIndex = it },
          testTagPrefix = "admin_section_tab",
          modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
        )
      }

      if (sectionIndex == 0) {
        if (invites.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Key,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(32.dp),
                )
                Text(
                  text = "No invite codes yet",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Create an invite code so someone can claim an @alcovemail.com address.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(invites, key = { it.code }) { invite ->
            InviteCodeCard(
              invite = invite,
              onCopy = {
                copyInviteToClipboard(context, invite.code)
                onShowToast("Copied ${invite.code}")
              },
              onShare = { shareInvite(context, invite) },
              onRevoke = { onRevokeInvite(invite.code) },
              onDelete = { inviteToDelete = invite },
            )
          }
        }
      } else {
        items(users, key = { it.email }) { member ->
          MemberRowCard(
            member = member,
            isSelf = member.email.equals(currentUser.email, ignoreCase = true),
            onMessage = { onMessageMember(member.email) },
            onToggleSuspend = { onSetMemberActive(member.email, !member.isActive) },
          )
        }
      }
    }
  }

  if (showCreateSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showCreateSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      CreateInviteSheetContent(
        initialCode = onGenerateCode(),
        onRegenerate = onGenerateCode,
        onCreate = { code, note, handle, maxUses, expiresDays, onError ->
          onCreateInvite(code, note, handle, maxUses, expiresDays) { created, error ->
            if (created != null) {
              showCreateSheet = false
            } else {
              onError(error ?: "Unable to create invite code.")
            }
          }
        },
        onCancel = { showCreateSheet = false },
      )
    }
  }

  inviteToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { inviteToDelete = null },
      title = { Text("Delete invite ${target.code}?") },
      text = { Text("This code will be removed from your invite log.") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteInvite(target.code)
            inviteToDelete = null
          }
        ) {
          Text("Delete", color = colors.destructive)
        }
      },
      dismissButton = {
        TextButton(onClick = { inviteToDelete = null }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun AdminStatCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val colors = AlcoveThemeTokens.colors
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier.border(0.75.dp, colors.hairline, RoundedCornerShape(18.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun InviteCodeCard(
  invite: InviteCodeEntity,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onRevoke: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = AlcoveThemeTokens.colors
  val status = invite.status()
  val (pillBg, pillFg) =
    when (status) {
      InviteStatus.ACTIVE -> colors.success.copy(alpha = 0.14f) to colors.success
      InviteStatus.USED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
      InviteStatus.EXPIRED -> colors.warning.copy(alpha = 0.14f) to colors.warning
      InviteStatus.REVOKED -> colors.destructive.copy(alpha = 0.14f) to colors.destructive
    }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(0.75.dp, colors.hairline, RoundedCornerShape(22.dp))
        .testTag("invite_card_${invite.code}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = invite.code,
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 0.8.sp,
            ),
          color =
            if (status == InviteStatus.ACTIVE) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        StatusPill(text = status.label, containerColor = pillBg, contentColor = pillFg)
      }

      if (invite.note.isNotBlank() || invite.suggestedHandle.isNotBlank()) {
        val meta =
          listOfNotNull(
            invite.note.takeIf { it.isNotBlank() },
            invite.suggestedHandle.takeIf { it.isNotBlank() }?.let { "for $it@alcovemail.com" },
          ).joinToString(" · ")
        Text(
          text = meta,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Usage meter
      val usageText =
        if (invite.maxUses == AlcoveConstants.UNLIMITED_USES) {
          "${invite.usedCount} used · Unlimited"
        } else {
          "${invite.usedCount} / ${invite.maxUses} used"
        }
      val expiryText =
        invite.expiresAt?.let { "Expires ${AlcoveDateFormat.formatDateOnly(it)}" } ?: "No expiration"

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (invite.maxUses != AlcoveConstants.UNLIMITED_USES && invite.maxUses > 0) {
          LinearProgressIndicator(
            progress = { (invite.usedCount.toFloat() / invite.maxUses.toFloat()).coerceIn(0f, 1f) },
            color =
              when (status) {
                InviteStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                InviteStatus.USED -> colors.success
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = usageText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = expiryText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      invite.lastUsedByEmail?.let { lastEmail ->
        Text(
          text = "Last redeemed by $lastEmail",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Action row (48.dp touch targets on every icon button)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onCopy, modifier = Modifier.testTag("copy_invite_${invite.code}")) {
          Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.action_copy),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }
        if (status == InviteStatus.ACTIVE) {
          IconButton(onClick = onShare, modifier = Modifier.testTag("share_invite_${invite.code}")) {
            Icon(
              imageVector = Icons.Outlined.Share,
              contentDescription = stringResource(R.string.action_share),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp),
            )
          }
          TextButton(onClick = onRevoke, modifier = Modifier.testTag("revoke_invite_${invite.code}")) {
            Text(
              text = stringResource(R.string.action_revoke),
              style = MaterialTheme.typography.labelLarge,
              color = colors.warning,
            )
          }
        } else {
          IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_invite_${invite.code}")) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = colors.destructive,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MemberRowCard(
  member: UserEntity,
  isSelf: Boolean,
  onMessage: () -> Unit,
  onToggleSuspend: () -> Unit,
) {
  val colors = AlcoveThemeTokens.colors
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(0.75.dp, colors.hairline, RoundedCornerShape(20.dp)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AvatarCircle(
        name = member.displayName,
        colorIndex = member.avatarColorIndex,
        size = 42.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = member.displayName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color =
              if (member.isActive) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (member.isAdmin) {
            StatusPill(
              text = "Admin",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          } else if (!member.isActive) {
            StatusPill(
              text = "Suspended",
              containerColor = colors.destructive.copy(alpha = 0.14f),
              contentColor = colors.destructive,
            )
          }
        }
        Text(
          text = member.email,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        member.invitedByCode?.let { code ->
          Text(
            text = "Joined via $code",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )
        }
      }

      IconButton(onClick = onMessage) {
        Icon(
          imageVector = Icons.Outlined.MailOutline,
          contentDescription = "Message ${member.displayName}",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }

      if (!isSelf && !member.isAdmin) {
        IconButton(onClick = onToggleSuspend) {
          Icon(
            imageVector =
              if (member.isActive) Icons.Outlined.Block
              else Icons.Rounded.CheckCircleOutline,
            contentDescription = if (member.isActive) "Suspend account" else "Restore account",
            tint = if (member.isActive) colors.destructive else colors.success,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CreateInviteSheetContent(
  initialCode: String,
  onRegenerate: () -> String,
  onCreate: (
    code: String,
    note: String,
    suggestedHandle: String,
    maxUses: Int,
    expiresInDays: Int?,
    onError: (String) -> Unit,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  var code by remember { mutableStateOf(initialCode) }
  var note by remember { mutableStateOf("") }
  var suggestedHandle by remember { mutableStateOf("") }
  var maxUses by remember { mutableIntStateOf(1) }
  var expiresDays by remember { mutableStateOf<Int?>(7) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val useOptions = listOf(1 to "1 use", 3 to "3 uses", 5 to "5 uses", 10 to "10 uses", AlcoveConstants.UNLIMITED_USES to "Unlimited")
  val expiryOptions = listOf(1 to "24h", 7 to "7 days", 30 to "30 days", null to "Never")

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = "Create Invite Code",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Share this code with someone to let them register an @alcovemail.com account.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    AlcoveTextField(
      value = code,
      onValueChange = {
        code = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(16)
        errorMsg = null
      },
      label = "Invite code",
      placeholder = "ALV-XXXX-XXXX",
      isMono = true,
      trailingIcon = {
        IconButton(onClick = { code = onRegenerate(); errorMsg = null }) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = stringResource(R.string.cd_regenerate_code),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      },
      modifier = Modifier.testTag("create_invite_code_input"),
    )

    AlcoveTextField(
      value = note,
      onValueChange = { note = it; errorMsg = null },
      label = "Label (optional)",
      placeholder = "e.g., Elena Rostova or Design Team",
      modifier = Modifier.testTag("create_invite_note_input"),
    )

    AlcoveTextField(
      value = suggestedHandle,
      onValueChange = { suggestedHandle = SecurityUtils.normalizeHandleInput(it); errorMsg = null },
      label = "Suggested username (optional)",
      placeholder = "elena",
      trailingText = AlcoveConstants.DOMAIN_SUFFIX,
      modifier = Modifier.testTag("create_invite_handle_input"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Maximum uses",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        useOptions.forEach { (value, label) ->
          CompactFilterChip(
            label = label,
            selected = maxUses == value,
            onClick = { maxUses = value },
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Expiration",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        expiryOptions.forEach { (days, label) ->
          CompactFilterChip(
            label = label,
            selected = expiresDays == days,
            onClick = { expiresDays = days },
          )
        }
      }
    }

    AnimatedVisibility(visible = errorMsg != null) {
      errorMsg?.let { InlineBanner(message = it, isError = true) }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.weight(1f).height(50.dp),
      ) {
        Text("Cancel")
      }
      Button(
        onClick = {
          onCreate(code, note, suggestedHandle, maxUses, expiresDays) { err ->
            errorMsg = err
          }
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.weight(1.4f).height(50.dp).testTag("confirm_create_invite_button"),
      ) {
        Text("Generate Invite", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
      }
    }
  }
}

private fun copyInviteToClipboard(context: Context, code: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  clipboard?.setPrimaryClip(ClipData.newPlainText("Alcove Invite Code", code))
}

private fun shareInvite(context: Context, invite: InviteCodeEntity) {
  val message =
    buildString {
      append("You’re invited to Alcove — private @alcovemail.com email.\n\n")
      append("Invite code: ${invite.code}\n")
      if (invite.suggestedHandle.isNotBlank()) {
        append("Suggested address: ${invite.suggestedHandle}@alcovemail.com\n")
      }
      append("\nOpen Alcove and tap “Have an Invite?” to claim your mailbox.")
    }
  val sendIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.invite_share_subject))
      putExtra(Intent.EXTRA_TEXT, message)
    }
  context.startActivity(Intent.createChooser(sendIntent, "Share Alcove Invite"))
}
