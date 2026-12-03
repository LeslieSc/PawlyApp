package com.example.pawlyapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.theme.PawlyBackground

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
