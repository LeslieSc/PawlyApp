package com.example.pawlyapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import android.graphics.Color
class MainActivity : FragmentActivity() {

    private val homeViewModel: HomePersonalinformationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            val darkModeEnabled by
            homeViewModel.isDarkModeEnabled.collectAsState()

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
                    AppNavigation()
                }
            }
        }
    }
}