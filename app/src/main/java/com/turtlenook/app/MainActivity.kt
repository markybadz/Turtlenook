package com.turtlenook.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.turtlenook.app.ui.navigation.TurtlenookApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TurtlenookApplication).container
        if (savedInstanceState == null) handleShortcut(intent)
        setContent { TurtlenookApp(container) }
    }

    override fun onDestroy() {
        // Closing the app ends any calming sound; a screen rotation does not.
        if (isFinishing) (application as TurtlenookApplication).container.calmSounds.stop()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    private fun handleShortcut(intent: Intent?) {
        if (intent?.action == ACTION_CALM_NOW) {
            (application as TurtlenookApplication).container.openCalmRequest.value = true
        }
    }

    companion object {
        const val ACTION_CALM_NOW = "com.turtlenook.app.CALM_NOW"
    }
}
