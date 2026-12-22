package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.AlcoveMonogramMark
import com.example.ui.theme.AlcoveThemeTokens

const val ALCOVE_WEB_URL = "https://alcove-mail.netlify.app/"

private fun isAllowedInWebView(uri: Uri): Boolean {
  if (!uri.scheme.equals("https", ignoreCase = true)) return false
  val host = uri.host?.lowercase() ?: return false
  return host == "alcove-mail.netlify.app" ||
    host.endsWith(".alcove-mail.netlify.app") ||
    host.endsWith(".firebaseapp.com") ||
    host.endsWith(".web.app") ||
    host == "accounts.google.com" ||
    host.endsWith(".googleusercontent.com") ||
    host.endsWith(".gstatic.com")
}

private fun openExternally(context: android.content.Context, uri: Uri) {
  try {
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    // No handler installed on device; fail gracefully without crashing.
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AlcoveWebScreen(
  url: String = ALCOVE_WEB_URL,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val bgColor = MaterialTheme.colorScheme.background
  val bgColorInt = bgColor.toArgb()
  val isDark = AlcoveThemeTokens.colors.isDark

  var isInitialLoading by remember { mutableStateOf(true) }
  var progress by remember { mutableIntStateOf(0) }
  var hasError by remember { mutableStateOf(false) }
  var errorDescription by remember { mutableStateOf<String?>(null) }
  var canGoBack by remember { mutableStateOf(false) }
  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      pendingFileCallback?.onReceiveValue(uris.toTypedArray())
      pendingFileCallback = null
    }

  val webView =
    remember(context) {
      WebView(context).apply {
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        setBackgroundColor(bgColorInt)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = WebView.OVER_SCROLL_NEVER

        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          @Suppress("DEPRECATION")
          databaseEnabled = true
          useWideViewPort = true
          loadWithOverviewMode = true
          setSupportZoom(false)
          builtInZoomControls = false
          displayZoomControls = false
          allowFileAccess = false
          allowContentAccess = false
          mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
          javaScriptCanOpenWindowsAutomatically = false
          setSupportMultipleWindows(false)
          cacheMode = WebSettings.LOAD_DEFAULT
          mediaPlaybackRequiresUserGesture = true
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)
      }
    }

  DisposableEffect(webView, bgColorInt) {
    webView.setBackgroundColor(bgColorInt)
    onDispose {}
  }

  DisposableEffect(webView, lifecycleOwner) {
    webView.webViewClient =
      object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
          view: WebView?,
          request: WebResourceRequest?,
        ): Boolean {
          val target = request?.url ?: return false
          return if (isAllowedInWebView(target)) {
            false
          } else {
            openExternally(context, target)
            true
          }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
          hasError = false
          errorDescription = null
          canGoBack = view?.canGoBack() == true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
          isInitialLoading = false
          progress = 100
          canGoBack = view?.canGoBack() == true
          CookieManager.getInstance().flush()
        }

        override fun onReceivedError(
          view: WebView?,
          request: WebResourceRequest?,
          error: WebResourceError?,
        ) {
          if (request?.isForMainFrame == true) {
            hasError = true
            isInitialLoading = false
            errorDescription = error?.description?.toString()
          }
        }
      }

    webView.webChromeClient =
      object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
          progress = newProgress
          if (newProgress >= 85 && !hasError) {
            isInitialLoading = false
          }
        }

        override fun onShowFileChooser(
          webView: WebView?,
          filePathCallback: ValueCallback<Array<Uri>>?,
          fileChooserParams: FileChooserParams?,
        ): Boolean {
          pendingFileCallback?.onReceiveValue(null)
          pendingFileCallback = filePathCallback
          val acceptTypes =
            fileChooserParams?.acceptTypes
              ?.map { it.trim() }
              ?.filter { it.isNotEmpty() }
              ?.toTypedArray()
              ?.takeIf { it.isNotEmpty() }
              ?: arrayOf("*/*")
          return try {
            filePickerLauncher.launch(acceptTypes)
            true
          } catch (_: ActivityNotFoundException) {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            false
          }
        }
      }

    if (webView.url == null) {
      webView.loadUrl(url)
    }

    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> webView.onResume()
        Lifecycle.Event.ON_PAUSE -> {
          CookieManager.getInstance().flush()
          webView.onPause()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webView.stopLoading()
      webView.destroy()
    }
  }

  BackHandler(enabled = canGoBack) {
    webView.goBack()
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(bgColor)
        .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
        .testTag("alcove_webview_root"),
  ) {
    AndroidView(
      factory = { webView },
      modifier = Modifier.fillMaxSize().testTag("alcove_webview"),
    )

    if (!isInitialLoading && !hasError && progress in 1..99) {
      LinearProgressIndicator(
        progress = { progress / 100f },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
      )
    }

    AnimatedVisibility(
      visible = isInitialLoading && !hasError,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier.fillMaxSize().background(bgColor),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          AlcoveMonogramMark(size = 64.dp, darkBadge = !isDark)
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(24.dp),
          )
          Text(
            text = stringResource(R.string.web_loading_label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (hasError) {
      Box(
        modifier = Modifier.fillMaxSize().background(bgColor).padding(28.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 360.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AlcoveMonogramMark(size = 56.dp, darkBadge = !isDark)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.web_error_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Text(
            text = errorDescription?.takeIf { it.isNotBlank() }
              ?: stringResource(R.string.web_error_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Button(
            onClick = {
              hasError = false
              errorDescription = null
              isInitialLoading = true
              webView.loadUrl(webView.url ?: url)
            },
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("web_retry_button"),
          ) {
            Text(text = stringResource(R.string.web_action_retry))
          }
          TextButton(
            onClick = { openExternally(context, Uri.parse(url)) },
            modifier = Modifier.height(48.dp).testTag("web_open_browser_button"),
          ) {
            Text(text = stringResource(R.string.web_action_open_browser))
          }
        }
      }
    }
  }
}
