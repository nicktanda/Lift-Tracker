package com.tke.lifttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tke.lifttracker.ui.navigation.AppNavHost
import com.tke.lifttracker.ui.theme.LiftTrackerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Swap from splash theme → regular app theme once Compose is attached.
        setTheme(R.style.Theme_LiftTracker)

        setContent {
            LiftTrackerAppContent()
        }
    }
}

@Composable
private fun LiftTrackerAppContent() {
    LiftTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNavHost()
        }
    }
}
