package com.example.data

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

object PhoneAuthService {
    fun sendVerificationCode(
        activity: Activity,
        phoneNumber: String,
        onCodeDispatched: (String) -> Unit,
        onVerified: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val auth = try {
            FirebaseAuth.getInstance()
        } catch (_: IllegalStateException) {
            onFailure("Phone verification is not configured. Add this app to Firebase and enable Phone sign-in.")
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { onVerified() }
                    .addOnFailureListener { error ->
                        onFailure(error.localizedMessage ?: "Phone verification failed.")
                    }
            }

            override fun onVerificationFailed(error: FirebaseException) {
                onFailure(error.localizedMessage ?: "Could not send the verification code.")
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeDispatched(verificationId)
            }
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(
                PhoneAuthOptions.newBuilder(auth)
                    .setPhoneNumber(phoneNumber)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(activity)
                    .setCallbacks(callbacks)
                    .build()
            )
        } catch (error: IllegalArgumentException) {
            onFailure(error.localizedMessage ?: "Enter a valid phone number.")
        } catch (error: IllegalStateException) {
            onFailure("Phone verification is not configured. Check the Firebase app configuration.")
        }
    }

    fun verifyCode(
        verificationId: String,
        code: String,
        onVerified: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val auth = try {
            FirebaseAuth.getInstance()
        } catch (_: IllegalStateException) {
            onFailure("Phone verification is not configured. Add this app to Firebase and enable Phone sign-in.")
            return
        }

        val credential = PhoneAuthProvider.getCredential(verificationId, code)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { onVerified() }
            .addOnFailureListener { error ->
                onFailure(error.localizedMessage ?: "The verification code is invalid or expired.")
            }
    }
}
