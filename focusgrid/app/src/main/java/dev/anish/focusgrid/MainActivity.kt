package dev.anish.focusgrid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.anish.focusgrid.ui.FocusGridApp
import dev.anish.focusgrid.ui.theme.FocusGridTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FocusGridTheme {
                FocusGridApp()
            }
        }
    }
}
