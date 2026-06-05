package com.fini.presentation.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.GlassCard

@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val state by viewModel.authState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state) {
        if (state is AuthState.WaitingForAuth) {
            val biometricManager = BiometricManager.from(context)
            val canAuth = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            )
            if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                showBiometricPrompt(context, viewModel)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (val s = state) {
            is AuthState.Loading -> CircularProgressIndicator(color = FiniGold)
            is AuthState.NeedsPinSetup -> PinSetupContent(viewModel)
            is AuthState.WaitingForAuth -> PinEntryContent(viewModel, null)
            is AuthState.Error -> PinEntryContent(viewModel, s.message)
            is AuthState.LockedOut -> LockedOutContent(s.secondsRemaining)
            is AuthState.Authenticated -> {}
        }
    }
}

@Composable
private fun AuthPanel(content: @Composable ColumnScope.() -> Unit) {
    GlassCard(cornerRadius = 22.dp) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.padding(24.dp),
            content = content,
        )
    }
}

@Composable
private fun PinSetupContent(viewModel: AuthViewModel) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }

    AuthPanel {
        Text("Set your PIN", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            if (isConfirming) "Confirm PIN" else "Choose a 6-digit PIN",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        PinDots(length = if (isConfirming) confirmPin.length else pin.length)
        PinKeypad(
            onDigit = { digit ->
                if (!isConfirming) {
                    if (pin.length < 6) pin += digit
                    if (pin.length == 6) isConfirming = true
                } else {
                    if (confirmPin.length < 6) confirmPin += digit
                    if (confirmPin.length == 6) {
                        if (confirmPin == pin) viewModel.setupPin(pin)
                        else {
                            pin = ""
                            confirmPin = ""
                            isConfirming = false
                        }
                    }
                }
            },
            onDelete = {
                if (isConfirming && confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                else if (pin.isNotEmpty()) pin = pin.dropLast(1)
            },
        )
    }
}

@Composable
private fun PinEntryContent(viewModel: AuthViewModel, errorMessage: String?) {
    var pin by remember { mutableStateOf("") }

    AuthPanel {
        Text("Fini", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = FiniGold)
        Text("Enter PIN", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        PinDots(length = pin.length)
        if (errorMessage != null) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
        }
        PinKeypad(
            onDigit = { digit ->
                if (pin.length < 6) {
                    pin += digit
                    if (pin.length == 6) {
                        viewModel.submitPin(pin)
                        pin = ""
                    }
                }
            },
            onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
        )
    }
}

@Composable
private fun LockedOutContent(secondsRemaining: Int) {
    AuthPanel {
        Text("Too many attempts", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        Text("Try again in ${secondsRemaining}s", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}

@Composable
private fun PinDots(length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(6) { index ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (index < length) FiniGold
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                    )
            )
        }
    }
}

@Composable
private fun PinKeypad(onDigit: (String) -> Unit, onDelete: () -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "delete")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.chunked(3).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row.forEach { key ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (key.isEmpty()) return@Box
                        if (key == "delete") {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.fillMaxWidth().height(64.dp),
                            ) {
                                Icon(Icons.Default.Backspace, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onDigit(key) },
                                modifier = Modifier.fillMaxWidth().height(64.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                Text(key, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun showBiometricPrompt(context: android.content.Context, viewModel: AuthViewModel) {
    val activity = context as? FragmentActivity ?: return
    val executor = ContextCompat.getMainExecutor(context)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            viewModel.onBiometricSuccess()
        }

        override fun onAuthenticationFailed() {}

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            viewModel.onBiometricError()
        }
    }
    val prompt = BiometricPrompt(activity, executor, callback)
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock Fini")
        .setSubtitle("Use fingerprint to access your finances")
        .setNegativeButtonText("Use PIN")
        .build()
    prompt.authenticate(info)
}
