package com.pesaflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.pesaflow.data.preferences.AppPreferences
import com.pesaflow.presentation.navigation.PesaFlowNavGraph
import com.pesaflow.presentation.theme.PesaFlowTheme
import com.pesaflow.utils.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: AppPreferences
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sessionManager = SessionManager(this)

        setContent {
            val isDarkMode = preferences.isDarkMode

            PesaFlowTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PesaFlowNavGraph()
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        sessionManager.lock()
    }

    override fun onResume() {
        super.onResume()
        if (sessionManager.isLocked) {
            sessionManager.updateActivity()
        }
    }
}
