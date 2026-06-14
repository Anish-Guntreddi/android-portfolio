package dev.anish.accesscheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.anish.accesscheck.ui.AccessCheckApp
import dev.anish.accesscheck.ui.theme.AccessCheckTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AccessCheckTheme {
                AccessCheckApp()
            }
        }
    }
}
