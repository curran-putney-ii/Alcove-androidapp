package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AlcoveConstants
import com.example.data.SecurityUtils
import com.example.data.onGoogleSignInClicked
import com.example.ui.OnboardingUiState
import com.example.ui.components.AlcoveMonogramMark
import com.example.ui.components.InlineBanner
import com.example.ui.theme.AlcoveThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val colors = AlcoveThemeTokens.colors

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AuthShell(modifier = modifier) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .border(0.75.dp, colors.hairline, RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "Shared Cloud Access",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "Verify your identity to connect to Alcove's shared Android & Web mailbox. New accounts still require an Admin invite code to claim an @alcovemail.com address.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        AnimatedVisibility(visible = errorMessage != null) {
          errorMessage?.let { InlineBanner(message = it, isError = true) }
        }

        Button(
          onClick = {
            errorMessage = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
              },
              scope = scope,
              onAuthCancelled = { isLoading = false },
            )
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.onBackground,
              contentColor = MaterialTheme.colorScheme.background,
            ),
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.background,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.AccountCircle,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Sign in with Google",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.CloudDone,
            contentDescription = null,
            tint = colors.success,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Real-time sync across Android & Web",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun OnboardingScreen(
  authEmail: String,
  isBootstrapAdmin: Boolean,
  onboardingState: OnboardingUiState,
  onClearError: () -> Unit,
  onValidateInvite: (String) -> Unit,
  onClaimAdmin: (displayName: String, handle: String) -> Unit,
  onRedeemInvite: (code: String, displayName: String, handle: String) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  val colors = AlcoveThemeTokens.colors

  var inviteCode by rememberSaveable { mutableStateOf("") }
  var displayName by rememberSaveable {
    mutableStateOf(if (isBootstrapAdmin) "Alcove Admin" else "")
  }
  var desiredHandle by rememberSaveable {
    mutableStateOf(if (isBootstrapAdmin) "admin" else "")
  }

  LaunchedEffect(onboardingState.invitePreview?.suggestedHandle) {
    val suggested = onboardingState.invitePreview?.suggestedHandle.orEmpty()
    if (suggested.isNotBlank() && desiredHandle.isBlank()) {
      desiredHandle = suggested
    }
  }

  AuthShell(modifier = modifier) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .border(0.75.dp, colors.hairline, RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector =
              if (isBootstrapAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Key,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = if (isBootstrapAdmin) "Set Up Admin Mailbox" else "Redeem Your Invite",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = authEmail,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (!isBootstrapAdmin) {
          AlcoveTextField(
            value = inviteCode,
            onValueChange = { raw ->
              val formatted =
                raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(20)
              inviteCode = formatted
              onClearError()
              onValidateInvite(formatted)
            },
            label = "Invite code",
            placeholder = "ALV-XXXX-XXXX",
            isMono = true,
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint =
                  if (onboardingState.invitePreview?.isValid == true) colors.success
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            },
            trailingIcon =
              if (onboardingState.invitePreview?.isValid == true) {
                {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Valid invite code",
                    tint = colors.success,
                    modifier = Modifier.size(20.dp),
                  )
                }
              } else null,
            keyboardOptions =
              KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Next,
              ),
            modifier = Modifier.testTag("invite_code_input"),
          )

          AnimatedVisibility(visible = onboardingState.invitePreview != null) {
            onboardingState.invitePreview?.let { preview ->
              InlineBanner(message = preview.message, isError = !preview.isValid)
            }
          }
        } else {
          InlineBanner(
            message = "Verified workspace owner. Claim your admin address to start generating invite codes.",
            isError = false,
          )
        }

        AlcoveTextField(
          value = displayName,
          onValueChange = {
            displayName = it
            onClearError()
          },
          label = "Full name",
          placeholder = if (isBootstrapAdmin) "Alcove Admin" else "Elena Rostova",
          keyboardOptions =
            KeyboardOptions(
              capitalization = KeyboardCapitalization.Words,
              imeAction = ImeAction.Next,
            ),
          modifier = Modifier.testTag("sign_up_name_input"),
        )

        AlcoveTextField(
          value = desiredHandle,
          onValueChange = { raw ->
            desiredHandle = SecurityUtils.normalizeHandleInput(raw)
            onClearError()
          },
          label = "Claim your @alcovemail.com address",
          placeholder = if (isBootstrapAdmin) "admin" else "elena",
          trailingText = AlcoveConstants.DOMAIN_SUFFIX,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Done,
            ),
          keyboardActions =
            KeyboardActions(
              onDone = {
                focusManager.clearFocus()
                if (isBootstrapAdmin) onClaimAdmin(displayName, desiredHandle)
                else onRedeemInvite(inviteCode, displayName, desiredHandle)
              }
            ),
          modifier = Modifier.testTag("sign_up_handle_input"),
        )

        AnimatedVisibility(visible = onboardingState.errorMessage != null) {
          onboardingState.errorMessage?.let { InlineBanner(message = it, isError = true) }
        }

        Button(
          onClick = {
            focusManager.clearFocus()
            if (isBootstrapAdmin) onClaimAdmin(displayName, desiredHandle)
            else onRedeemInvite(inviteCode, displayName, desiredHandle)
          },
          enabled = !onboardingState.isBusy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("claim_mailbox_button"),
        ) {
          if (onboardingState.isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Text(
              text = if (isBootstrapAdmin) "Claim Admin Mailbox" else "Claim Mailbox",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
          }
        }

        TextButton(
          onClick = onSignOut,
          modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
          Text(
            text = "Switch Google account",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun AuthShell(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val colors = AlcoveThemeTokens.colors
  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().height(250.dp).align(Alignment.TopCenter),
    ) {
      Image(
        painter = painterResource(R.drawable.img_alcove_hero),
        contentDescription = stringResource(R.string.cd_auth_hero),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().alpha(if (colors.isDark) 0.22f else 0.72f),
      )
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.background,
                  )
              )
            ),
      )
    }

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(modifier = Modifier.height(36.dp))
        AlcoveMonogramMark(size = 64.dp, darkBadge = !colors.isDark)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.alcove_tagline),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))
        content()
        Spacer(modifier = Modifier.height(24.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Invite-only · Shared Android & Web database",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
internal fun AlcoveTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  isMono: Boolean = false,
  trailingText: String? = null,
  leadingIcon: @Composable (() -> Unit)? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  singleLine: Boolean = true,
) {
  val colors = AlcoveThemeTokens.colors
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 2.dp),
    )
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      placeholder = {
        Text(
          text = placeholder,
          style =
            if (isMono) {
              MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
            } else {
              MaterialTheme.typography.bodyMedium
            },
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        )
      },
      textStyle =
        if (isMono) {
          MaterialTheme.typography.bodyLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
          )
        } else {
          MaterialTheme.typography.bodyLarge
        },
      leadingIcon = leadingIcon,
      trailingIcon =
        when {
          trailingIcon != null -> trailingIcon
          trailingText != null -> {
            {
              Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
              )
            }
          }
          else -> null
        },
      visualTransformation = visualTransformation,
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      singleLine = singleLine,
      shape = RoundedCornerShape(14.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = colors.hairline,
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
          cursorColor = MaterialTheme.colorScheme.primary,
        ),
      modifier = modifier.fillMaxWidth(),
    )
  }
}
