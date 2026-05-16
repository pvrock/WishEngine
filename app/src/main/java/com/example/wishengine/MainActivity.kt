package com.example.wishengine

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.wishengine.ui.auth.AuthScreen
import com.example.wishengine.ui.theme.WishEngineTheme
// 1. IMPORT YOUR NEW VIDEO CAPTURE SCREEN HERE
import com.example.wishengine.ui.wish.WishVideoCaptureScreen
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            WishEngineTheme {
                // Tracks navigation state locally for Phase 1
                // Automatically skips login if a Firebase Session is active
                var isAuthenticated by remember {
                    mutableStateOf(firebaseAuth.currentUser != null)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = { Text("Wish Engine") }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (!isAuthenticated) {
                            // Route to Step 1: Firebase Phone OTP Setup
                            AuthScreen(
                                onAuthSuccess = {
                                    isAuthenticated = true
                                }
                            )
                        } else {
                            // 2. REPLACED DASHBOARDSTUB WITH THE ACTUAL CAMERA WORKFLOW SCREEN
                            WishVideoCaptureScreen(
                                onVideoSaved = { videoFile ->
                                    // Task 1.6 & 1.7 Execution Hook:
                                    Log.d("WishEngine", "Video stored securely at path: ${videoFile.absolutePath}")
                                    // Up next: We will pass this video/audio data payload onto your Retrofit Gateway layer!
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}