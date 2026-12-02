package com.alexlive.studio

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val capturePermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
            else startService(serviceIntent)
            captureStateListener?.invoke(true, "Screen sharing permission granted. Capture service starting.")
        } else {
            captureStateListener?.invoke(false, "Screen sharing permission was not granted.")
        }
    }

    private var captureStateListener: ((Boolean, String) -> Unit)? = null

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capturePermission.launch(manager.createScreenCaptureIntent())
    }

    private fun stopScreenCapture() {
        startService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
        captureStateListener?.invoke(false, "Screen capture stopped.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var capturing by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf("Ready to share your screen.") }
            captureStateListener = { active, status ->
                capturing = active
                message = status
            }
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xFF090707)) {
                    CanvaExactStructureApp(
                        isCapturing = capturing,
                        captureMessage = message,
                        onStartCapture = ::requestScreenCapture,
                        onStopCapture = ::stopScreenCapture
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        captureStateListener = null
        super.onDestroy()
    }
}
