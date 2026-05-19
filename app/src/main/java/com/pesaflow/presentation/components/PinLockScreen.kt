package com.pesaflow.presentation.components

import android.app.Activity
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.pesaflow.presentation.theme.GreenPrimary
import java.util.concurrent.Executor

@Composable
fun PinLockScreen(
    correctPin: String,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var canUseBiometric by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val bm = BiometricManager.from(context)
            canUseBiometric = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            canUseBiometric = false
        }
    }

    fun launchBiometric() {
        try {
            val activity = context as? FragmentActivity ?: (context as? Activity)?.let {
                // Try to find FragmentActivity wrapper
                null
            } ?: return
            val executor = ContextCompat.getMainExecutor(context)
            val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {}
                override fun onAuthenticationFailed() {}
            })
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle("PesaFlow")
                    .setDescription("Use fingerprint to unlock")
                    .setNegativeButtonText("Cancel")
                    .build()
            )
        } catch (_: Exception) {}
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(modifier = Modifier.padding(32.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "", modifier = Modifier.size(48.dp), tint = GreenPrimary)
                Text("Enter PIN", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Enter your 4-digit PIN to unlock", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                            pin = it; error = false
                            if (it.length == 4) {
                                if (it == correctPin) onUnlocked()
                                else { error = true; pin = "" }
                            }
                        }
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = error,
                    supportingText = { if (error) Text("Incorrect PIN") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (canUseBiometric) {
                    OutlinedButton(onClick = { launchBiometric() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = "")
                        Spacer(Modifier.width(8.dp))
                        Text("Use Fingerprint")
                    }
                }
            }
        }
    }
}
