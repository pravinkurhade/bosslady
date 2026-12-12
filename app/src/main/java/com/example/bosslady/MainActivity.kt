package com.example.bosslady

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.bosslady.ui.BossLadyApp
import com.example.bosslady.ui.theme.BossLadyTheme
import com.example.bosslady.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by (application as BossLadyApplication).settings.themeMode
                .collectAsState(ThemeMode.SYSTEM)
            BossLadyTheme(themeMode = themeMode) {
                BossLadyApp()
            }
        }
    }
}
