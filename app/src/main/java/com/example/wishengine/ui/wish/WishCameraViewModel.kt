package com.example.wishengine.ui.wish

import android.os.CountDownTimer
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

sealed interface CameraUiState {
    object Idle : CameraUiState
    object Recording : CameraUiState
    data class VideoReady(val file: File) : CameraUiState
    data class Error(val message: String) : CameraUiState
}

class WishCameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<CameraUiState>(CameraUiState.Idle)
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _secondsRemaining = MutableStateFlow(120)
    val secondsRemaining: StateFlow<Int> = _secondsRemaining.asStateFlow()

    private var countdownTimer: CountDownTimer? = null

    fun startRecording() {
        _uiState.value = CameraUiState.Recording
        _secondsRemaining.value = 120

        countdownTimer = object : CountDownTimer(120000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _secondsRemaining.value = (millisUntilFinished / 1000).toInt()
            }

            override fun onFinish() {
                _secondsRemaining.value = 0
                // Auto-stop triggered externally when this hits 0
            }
        }.start()
    }

    fun stopRecording(outputFile: File?) {
        countdownTimer?.cancel()
        countdownTimer = null

        if (outputFile != null && outputFile.exists() && outputFile.length() > 0) {
            _uiState.value = CameraUiState.VideoReady(outputFile)
        } else {
            _uiState.value = CameraUiState.Error("Recording failed or was empty.")
        }
    }

    fun resetCamera() {
        _uiState.value = CameraUiState.Idle
        _secondsRemaining.value = 120
    }
}