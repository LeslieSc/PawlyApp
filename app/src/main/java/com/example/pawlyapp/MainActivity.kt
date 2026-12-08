package com.example.pawlyapp

import android.os.Bundle
import android.content.Intent
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.pawlyapp.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val homeViewModel: HomePersonalinformationViewModel by viewModels()

    private var abrirAlertas by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        abrirAlertas = intent.getBooleanExtra(AlertasExtraviosJob.OPEN_INBOX, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        abrirAlertas = savedInstanceState == null && intent.getBooleanExtra(AlertasExtraviosJob.OPEN_INBOX, false)
        if (savedInstanceState == null) lifecycleScope.launch(Dispatchers.IO) {
            runCatching { WalkReminderRepository(applicationContext).restore() }
        }

        setContent {

            val themeMode by homeViewModel.themeMode.collectAsState()

            val darkModeEnabled = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                ).isAppearanceLightStatusBars = !darkModeEnabled

                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                ).isAppearanceLightNavigationBars = !darkModeEnabled

                window.navigationBarColor = if (darkModeEnabled) {
                    Color.parseColor("#222929")
                } else {
                    Color.parseColor("#F8FAF9")
                }
            }


            PawlyAppTheme(darkTheme = darkModeEnabled) {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(abrirAlertas = abrirAlertas, alAbrirAlertas = { abrirAlertas = false })
                }
            }
        }
    }
}