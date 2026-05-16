package com.example.wishengine.ui.auth

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wishengine.data.auth.AuthRepository
import com.example.wishengine.data.auth.OtpResult
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authRepository: AuthRepository = remember { AuthRepository() },
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()

    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationIdState by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Wish Engine",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Enter your mobile details to unlock your personal commitment machine.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        if (verificationIdState == null) {
            // Step 1: Input Mobile Number Phone Field
            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { if (it.length <= 10) mobileNumber = it },
                label = { Text("Mobile Number") },
                prefix = { Text("+91 ") }, // Locked to target market context
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (mobileNumber.length != 10) {
                        Toast.makeText(context, "Please type a valid 10-digit number", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isLoading = true
                    scope.launch {
                        authRepository.sendOtp("+91$mobileNumber", activity).collect { result ->
                            isLoading = false
                            when (result) {
                                is OtpResult.CodeSent -> {
                                    verificationIdState = result.verificationId
                                    Toast.makeText(context, "Verification code sent!", Toast.LENGTH_SHORT).show()
                                }
                                is OtpResult.VerificationCompleted -> {
                                    onAuthSuccess()
                                }
                                is OtpResult.VerificationFailed -> {
                                    Toast.makeText(context, result.errorMessage, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Get OTP Code")
                }
            }
        } else {
            // Step 2: Input Received SMS Verification Code Code
            OutlinedTextField(
                value = otpCode,
                onValueChange = { if (it.length <= 6) otpCode = it },
                label = { Text("Enter 6-Digit OTP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (otpCode.length != 6) {
                        Toast.makeText(context, "OTP must contain 6 digits", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isLoading = true
                    authRepository.verifyOtp(verificationIdState!!, otpCode) { success, error ->
                        isLoading = false
                        if (success) {
                            onAuthSuccess()
                        } else {
                            Toast.makeText(context, error ?: "Verification failed", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Verify & Enter Dashboard")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = { verificationIdState = null }) {
                Text("Change Mobile Number")
            }
        }
    }
}