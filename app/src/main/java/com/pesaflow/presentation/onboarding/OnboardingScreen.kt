package com.pesaflow.presentation.onboarding

import android.Manifest
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.pesaflow.presentation.theme.*

data class OnboardingPage(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val description: String
)

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit
) {
    val context = LocalContext.current
    var currentPage by remember { mutableIntStateOf(0) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val smsPermission = rememberPermissionState(Manifest.permission.READ_SMS)

    val pages = listOf(
        OnboardingPage(Icons.Filled.AccountBalance, "Welcome to PesaFlow", "Automatically organize your M-Pesa transactions from SMS messages into a smart financial tracker."),
        OnboardingPage(Icons.Filled.Security, "100% Private & Offline", "All your data stays on your phone. No cloud storage, no internet required."),
        OnboardingPage(Icons.Filled.Sms, "SMS Permission Required", "PesaFlow needs SMS permission to read M-Pesa messages. Tap below to grant access."),
        OnboardingPage(Icons.Filled.Lock, "Set Up PIN Lock", "Create a 4-digit PIN to secure your financial data. You can skip this and set it later in Settings."),
        OnboardingPage(Icons.Filled.CheckCircle, "You're All Set!", "PesaFlow will now scan your SMS inbox and organize all your M-Pesa transactions.")
    )

    fun finishOnboarding() {
        val prefs = context.getSharedPreferences("pesaflow_settings", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("onboarding_complete", true)
            .apply()
        // Save PIN if set
        if (pin.length == 4) {
            prefs.edit()
                .putBoolean("pin_enabled", true)
                .putString("pin_code", pin)
                .apply()
        }
        onOnboardingComplete()
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (currentPage < pages.size - 1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { finishOnboarding() }) { Text("Skip") }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            AnimatedContent(
                targetState = currentPage,
                transitionSpec = { fadeIn() + slideInHorizontally { it } togetherWith fadeOut() + slideOutHorizontally { -it } },
                label = "page"
            ) { pageIndex ->
                val page = pages[pageIndex]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(100.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(page.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(page.description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // PIN setup page content
            if (currentPage == 3) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { pin = it; pinError = false } },
                    placeholder = { Text("Enter 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (pin.length == 4) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) confirmPin = it },
                        placeholder = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = pinError,
                        supportingText = { if (pinError) Text("PINs don't match") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Page indicators
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 24.dp)) {
                pages.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .size(if (index == currentPage) 24.dp else 8.dp, 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index == currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }

            // Buttons
            when (currentPage) {
                2 -> { // SMS permission page
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!smsPermission.status.isGranted) {
                            Button(
                                onClick = { smsPermission.launchPermissionRequest() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Grant SMS Permission", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = { currentPage++ },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                        ) { Text("Next", fontWeight = FontWeight.SemiBold) }
                    }
                }
                3 -> { // PIN page
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { currentPage++; pin = ""; confirmPin = "" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Skip PIN") }
                        Button(
                            onClick = {
                                if (pin.length == 4 && pin == confirmPin) {
                                    currentPage++
                                } else if (pin.length == 4 && confirmPin.length == 4) {
                                    pinError = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = pin.length == 4 && confirmPin.length == 4,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                        ) { Text("Set PIN", fontWeight = FontWeight.SemiBold) }
                    }
                }
                4 -> { // Final page
                    Button(
                        onClick = { finishOnboarding() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                    ) {
                        Text("Get Started", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.ArrowForward, contentDescription = null)
                    }
                }
                else -> {
                    Button(
                        onClick = { currentPage++ },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) { Text("Next", fontWeight = FontWeight.SemiBold) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
