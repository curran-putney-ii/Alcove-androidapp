package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.ThemeMode
import com.example.ui.screens.ALCOVE_WEB_URL
import com.example.ui.screens.AlcoveWebScreen
import com.example.ui.theme.AlcoveTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AlcoveTheme(themeMode = ThemeMode.SYSTEM) {
        AlcoveWebScreen(url = ALCOVE_WEB_URL)
      }
    }
  }
}
