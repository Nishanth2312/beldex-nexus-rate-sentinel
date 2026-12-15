package com.sentrix.beldex

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.sentrix.beldex.ui.theme.BeldexBlack
import com.sentrix.beldex.ui.theme.SentrixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val darkBar = SystemBarStyle.dark(Color.parseColor("#060807"))
        enableEdgeToEdge(
            statusBarStyle = darkBar,
            navigationBarStyle = darkBar,
        )

        setContent {
            SentrixTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BeldexBlack,
                ) {
                    MainNavigation()
                }
            }
        }
    }
}
