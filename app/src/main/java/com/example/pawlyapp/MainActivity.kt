package com.example.pawlyapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.theme.PawlyBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) lifecycleScope.launch(Dispatchers.IO) {
            runCatching { WalkReminderRepository(applicationContext).restore() }
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        setContent {
            PawlyAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PawlyBackground
                ) {
                    AppNavigation()
                }
            }
        }
    }
}
