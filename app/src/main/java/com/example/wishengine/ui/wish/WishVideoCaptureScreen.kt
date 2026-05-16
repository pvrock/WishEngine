package com.example.wishengine.ui.wish

import android.annotation.SuppressLint
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File

@SuppressLint("MissingPermission")
@Composable
fun WishVideoCaptureScreen(
    viewModel: WishCameraViewModel = viewModel(),
    onVideoSaved: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val uiState by viewModel.uiState.collectAsState()
    val secondsRemaining by viewModel.secondsRemaining.collectAsState()

    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var currentRecording by remember { mutableStateOf<Recording?>(null) }

    // Enforce isolation mapping targeting secure local folder block
    val wishesDirectory = remember {
        File(context.filesDir, "wishes").apply { if (!exists()) mkdirs() }
    }
    val outputFile = remember { File(wishesDirectory, "raw_commitment_wish.mp4") }

    // Handle automated runtime limits enforced via view model countdown ticks
    LaunchedEffect(secondsRemaining) {
        if (secondsRemaining == 0 && uiState is CameraUiState.Recording) {
            currentRecording?.stop()
            currentRecording = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (uiState !is CameraUiState.VideoReady) {
            // Camera View Surface Layout Panel
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()

                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        // Optimize quality to lowest profile to minimize storage allocation footprint
                        val recorder = Recorder.Builder()
                            .setQualitySelector(QualitySelector.from(Quality.LOWEST))
                            .build()

                        videoCapture = VideoCapture.withOutput(recorder)

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA, // Enforced front camera spec
                                preview,
                                videoCapture
                            )
                        } catch (e: Exception) {
                            Log.e("WishCamera", "Use case binding failed", e)
                        }
                    }, mainExecutor)
                }
            )
        }

        // UI Layer Components: Timer Nudges & Recording Controls
        when (val state = uiState) {
            is CameraUiState.Idle -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Button(
                        onClick = {
                            if (outputFile.exists()) outputFile.delete() // Purge past cache run files

                            val outputOptions = FileOutputOptions.Builder(outputFile).build()
                            viewModel.startRecording()

                            currentRecording = videoCapture?.output
                                ?.prepareRecording(context, outputOptions)
                                ?.withAudioEnabled() // Required to catch voice tones for Gemini processing
                                ?.start(mainExecutor) { recordEvent ->
                                    if (recordEvent is VideoRecordEvent.Finalize) {
                                        viewModel.stopRecording(outputFile)
                                    }
                                }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text("Record Your Wish (Max 120s)")
                    }
                }
            }

            is CameraUiState.Recording -> {
                // Persistent Counter Ring Block Overlay
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        color = Color.Red.copy(alpha = 0.8f),
                        shape = CircleShape,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Text(
                            text = "${secondsRemaining}s remaining",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Button(
                        onClick = {
                            currentRecording?.stop()
                            currentRecording = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text("Lock Commitment")
                    }
                }
            }

            is CameraUiState.VideoReady -> {
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Your wish is captured and securely locked on your device.",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    Button(
                        onClick = { onVideoSaved(state.file) },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Generate My Roadmap")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(onClick = { viewModel.resetCamera() }) {
                        Text("Re-record Video")
                    }
                }
            }

            is CameraUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = state.message, color = Color.Red)
                }
            }
        }
    }
}