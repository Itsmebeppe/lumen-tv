package com.itsmebeppe.lumentv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.itsmebeppe.lumentv.ui.navigation.LumenNavHost
import com.itsmebeppe.lumentv.ui.theme.LumenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumenTheme {
                LumenNavHost()
            }
        }
    }
}
