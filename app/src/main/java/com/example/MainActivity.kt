package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ZafkielViewModel
import com.example.ui.screens.ZafkielAppShell
import com.example.ui.theme.ZafkielTheme

class MainActivity : FragmentActivity() {
  private val viewModel: ZafkielViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      ZafkielTheme(reduceMotion = uiState.prefs.reduceMotion) {
        ZafkielAppShell(viewModel = viewModel)
      }
    }
  }
}
