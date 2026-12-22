package com.example.ui.screens

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserEntity
import com.example.ui.ComposeDraftState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineBanner
import com.example.ui.theme.AlcoveThemeTokens

@Composable
fun ComposeScreen(
  currentUser: UserEntity,
  composeState: ComposeDraftState,
  activeMembers: List<UserEntity>,
  onUpdate: ((ComposeDraftState) -> ComposeDraftState) -> Unit,
  onSend: () -> Unit,
  onSaveDraftAndClose: () -> Unit,
  onDiscard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = AlcoveThemeTokens.colors
  var showCancelDialog by remember { mutableStateOf(false) }

  val hasContent =
    composeState.to.isNotBlank() ||
      composeState.subject.isNotBlank() ||
      composeState.body.isNotBlank() ||
      composeState.attachmentUri != null

  val requestClose = {
    if (hasContent) showCancelDialog = true else onDiscard()
  }

  BackHandler(onBack = requestClose)

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        try {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        } catch (_: SecurityException) {
          // Some providers return temporary grants; continue gracefully
        }
        val fileName =
          context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
          } ?: "Photo attachment"
        onUpdate { it.copy(attachmentUri = uri.toString(), attachmentName = fileName) }
      }
    }

  val memberSuggestions =
    remember(activeMembers, composeState.to, currentUser.email) {
      val currentToken = composeState.to.substringAfterLast(",").trim().lowercase()
      activeMembers
        .filter { member ->
          !composeState.to.lowercase().contains(member.email.lowercase())
        }
        .filter { member ->
          currentToken.isEmpty() ||
            member.email.lowercase().contains(currentToken) ||
            member.displayName.lowercase().contains(currentToken)
        }
        .take(6)
    }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    modifier =
      modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Apple-style modal header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = requestClose, modifier = Modifier.testTag("compose_cancel_button")) {
          Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Text(
          text = composeState.titleLabel,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clickable(enabled = !composeState.isSending, onClick = onSend)
              .testTag("compose_send_button"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                  if (composeState.to.isNotBlank()) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (composeState.isSending) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = stringResource(R.string.action_send),
                tint =
                  if (composeState.to.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }

      HairlineDivider()

      AnimatedVisibility(visible = composeState.errorMessage != null) {
        composeState.errorMessage?.let {
          InlineBanner(
            message = it,
            isError = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
      ) {
        // From row
        ComposeHeaderRow(label = "From") {
          Text(
            text = currentUser.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        HairlineDivider(modifier = Modifier.padding(start = 20.dp))

        // To row
        ComposeHeaderRow(
          label = "To",
          trailing = {
            if (!composeState.showCc) {
              TextButton(
                onClick = { onUpdate { it.copy(showCc = true) } },
                modifier = Modifier.testTag("compose_cc_toggle"),
              ) {
                Text(
                  text = "Cc",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          },
        ) {
          BasicTextField(
            value = composeState.to,
            onValueChange = { raw -> onUpdate { it.copy(to = raw) } },
            singleLine = true,
            textStyle =
              MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { inner ->
              if (composeState.to.isEmpty()) {
                Text(
                  text = "member@alcovemail.com",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
              }
              inner()
            },
            modifier = Modifier.fillMaxWidth().testTag("compose_to_input"),
          )
        }

        // Quick active directory suggestion chips
        if (memberSuggestions.isNotEmpty()) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            memberSuggestions.forEach { member ->
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier =
                  Modifier.clickable {
                    onUpdate { draft ->
                      val prefix =
                        if (draft.to.contains(",")) {
                          draft.to.substringBeforeLast(",").trim() + ", "
                        } else {
                          ""
                        }
                      draft.copy(to = "$prefix${member.email}")
                    }
                  },
              ) {
                Text(
                  text = "${member.displayName} · ${member.handle}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }
        }

        HairlineDivider(modifier = Modifier.padding(start = 20.dp))

        if (composeState.showCc) {
          ComposeHeaderRow(label = "Cc") {
            BasicTextField(
              value = composeState.cc,
              onValueChange = { raw -> onUpdate { it.copy(cc = raw) } },
              singleLine = true,
              textStyle =
                MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              decorationBox = { inner ->
                if (composeState.cc.isEmpty()) {
                  Text(
                    text = "Optional @alcovemail.com recipients",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                  )
                }
                inner()
              },
              modifier = Modifier.fillMaxWidth().testTag("compose_cc_input"),
            )
          }
          HairlineDivider(modifier = Modifier.padding(start = 20.dp))
        }

        // Subject row
        ComposeHeaderRow(label = "Subject") {
          BasicTextField(
            value = composeState.subject,
            onValueChange = { raw -> onUpdate { it.copy(subject = raw) } },
            singleLine = true,
            textStyle =
              MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
              ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { inner ->
              if (composeState.subject.isEmpty()) {
                Text(
                  text = "Subject",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
              }
              inner()
            },
            modifier = Modifier.fillMaxWidth().testTag("compose_subject_input"),
          )
        }
        HairlineDivider(modifier = Modifier.padding(start = 20.dp))

        // Message body
        BasicTextField(
          value = composeState.body,
          onValueChange = { raw -> onUpdate { it.copy(body = raw) } },
          textStyle =
            MaterialTheme.typography.bodyLarge.copy(
              color = MaterialTheme.colorScheme.onSurface,
              lineHeight = 25.sp,
            ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          decorationBox = { inner ->
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
              if (composeState.body.isEmpty()) {
                Text(
                  text = "Write your message…",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                )
              }
              inner()
            }
          },
          modifier = Modifier.fillMaxWidth().height(260.dp).testTag("compose_body_input"),
        )

        if (!composeState.attachmentUri.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .border(0.75.dp, colors.hairline, RoundedCornerShape(16.dp)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AsyncImage(
                model = composeState.attachmentUri,
                contentDescription = stringResource(R.string.cd_attachment_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = composeState.attachmentName ?: "Attached photo",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
                Text(
                  text = "Photo attachment",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { onUpdate { it.copy(attachmentUri = null, attachmentName = null) } }
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_remove_attachment),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Minimal bottom composer toolbar (zero-permission Photo Picker)
      HairlineDivider()
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.testTag("compose_attach_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AttachFile,
            contentDescription = stringResource(R.string.cd_attach_image),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        Text(
          text = "Attach photo",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = onSaveDraftAndClose, modifier = Modifier.testTag("compose_save_draft_button")) {
          Text(
            text = "Save Draft",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showCancelDialog) {
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Save this draft?") },
      text = { Text("You can pick up where you left off inside Drafts.") },
      confirmButton = {
        TextButton(
          onClick = {
            showCancelDialog = false
            onSaveDraftAndClose()
          }
        ) {
          Text("Save Draft")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showCancelDialog = false
            onDiscard()
          }
        ) {
          Text("Discard", color = colors.destructive)
        }
      },
    )
  }
}

@Composable
private fun ComposeHeaderRow(
  label: String,
  trailing: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(64.dp),
    )
    Box(modifier = Modifier.weight(1f)) { content() }
    if (trailing != null) trailing()
  }
}
