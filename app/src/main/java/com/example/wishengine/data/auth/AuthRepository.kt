package com.example.wishengine.data.auth

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.TimeUnit

class AuthRepository(private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()) {

    // Emits verification events back to the ViewModel via a Kotlin Coroutine Flow
    fun sendOtp(phoneNumber: String, activity: Activity) = callbackFlow {
        val options = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    trySend(OtpResult.VerificationCompleted(credential))
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    trySend(OtpResult.VerificationFailed(e.localizedMessage ?: "OTP sending failed"))
                }

                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    trySend(OtpResult.CodeSent(verificationId))
                }
            })
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
        awaitClose {}
    }

    fun verifyOtp(verificationId: String, otpCode: String, onResult: (Boolean, String?) -> Unit) {
        val credential = PhoneAuthProvider.getCredential(verificationId, otpCode)
        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Invalid Verification Code")
                }
            }
    }
}

sealed interface OtpResult {
    data class CodeSent(val verificationId: String) : OtpResult
    data class VerificationCompleted(val credential: PhoneAuthCredential) : OtpResult
    data class VerificationFailed(val errorMessage: String) : OtpResult
}