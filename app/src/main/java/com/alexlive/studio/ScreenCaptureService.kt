package com.alexlive.studio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.view.TextureView
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.audio.MixAudioSource
import com.pedro.encoder.input.sources.video.NoVideoSource
import com.pedro.encoder.input.sources.video.ScreenSource
import com.pedro.library.base.recording.RecordController
import com.pedro.library.generic.GenericStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StreamEngineStatus(
    val ready: Boolean = false,
    val captureActive: Boolean = false,
    val streaming: Boolean = false,
    val recording: Boolean = false,
    val message: String = "Studio engine is starting"
)

object StreamEngineBridge {
    private val mutableStatus = MutableStateFlow(StreamEngineStatus())
    val status = mutableStatus.asStateFlow()
    @Volatile internal var stream: GenericStream? = null
    @Volatile internal var service: ScreenCaptureService? = null

    internal fun update(status: StreamEngineStatus) { mutableStatus.value = status }

    fun setMicrophoneVolume(value: Float) {
        (stream?.audioSource as? MixAudioSource)?.microphoneVolume = value.coerceIn(0f, 2f)
    }

    fun setSystemVolume(value: Float) {
        (stream?.audioSource as? MixAudioSource)?.internalVolume = value.coerceIn(0f, 2f)
    }

    fun attachPreview(textureView: TextureView) {
        val engine = stream ?: return
        if (!engine.isOnPreview && status.value.captureActive) {
            runCatching { engine.startPreview(textureView, true) }
                .onFailure { update(status.value.copy(message = "Preview error: ${it.message}")) }
        }
    }

    fun detachPreview() {
        val engine = stream ?: return
        if (engine.isOnPreview) runCatching { engine.stopPreview(true) }
    }

    fun startStream(context: Context, endpoint: String) {
        context.startService(Intent(context, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STREAM_START
            putExtra(ScreenCaptureService.EXTRA_ENDPOINT, endpoint)
        })
    }

    fun stopStream(context: Context) {
        context.startService(Intent(context, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STREAM_STOP
        })
    }

    fun startRecording(context: Context) {
        context.startService(Intent(context, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_RECORD_START
        })
    }

    fun stopRecording(context: Context) {
        context.startService(Intent(context, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_RECORD_STOP
        })
    }
}

class ScreenCaptureService : Service(), ConnectChecker {
    private var projection: MediaProjection? = null
    private var genericStream: GenericStream? = null
    private var prepared = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        StreamEngineBridge.service = this
        val engine = GenericStream(this, this, NoVideoSource(), MicrophoneSource()).apply {
            getGlInterface().setForceRender(true, 30)
        }
        genericStream = engine
        prepared = try {
            engine.prepareVideo(1280, 720, 2_500_000, fps = 30) &&
                engine.prepareAudio(44_100, true, 128_000, echoCanceler = true, noiseSuppressor = true)
        } catch (error: Exception) {
            StreamEngineBridge.update(StreamEngineStatus(message = "Media engine preparation failed: ${error.message}"))
            false
        }
        StreamEngineBridge.stream = if (prepared) engine else null
        StreamEngineBridge.update(StreamEngineStatus(
            ready = prepared,
            message = if (prepared) "Encoder ready. Grant screen capture to begin." else "Media encoder could not prepare on this device."
        ))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCapture(intent)
            ACTION_STOP -> stopCapture()
            ACTION_STREAM_START -> startStreaming(intent.getStringExtra(EXTRA_ENDPOINT).orEmpty())
            ACTION_STREAM_STOP -> stopStreaming()
            ACTION_RECORD_START -> startRecording()
            ACTION_RECORD_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent) {
        // Android 14+ treats each MediaProjection permission result as a one-use token.
        // A repeated START intent must never call getMediaProjection() a second time.
        if (projection != null || StreamEngineBridge.status.value.captureActive) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(
                message = "Screen capture is already active. Reusing the existing session."
            ))
            return
        }
        if (!prepared) {
            StreamEngineBridge.update(StreamEngineStatus(message = "Media engine is not ready."))
            stopSelf()
            return
        }
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        val resultData = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        } ?: run {
            StreamEngineBridge.update(StreamEngineStatus(ready = prepared, message = "Screen permission data missing."))
            stopSelf()
            return
        }

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, resultData)
            val activeProjection = projection ?: error("Android did not create a MediaProjection session")
            // ScreenSource receives an already-oriented MediaProjection frame; camera auto-rotation
            // must be disabled or the GL preview can remain blank on some Android devices.
            genericStream?.getGlInterface()?.setCameraOrientation(0)
            genericStream?.changeVideoSource(ScreenSource(applicationContext, activeProjection))
            val audioMessage = try {
                genericStream?.changeAudioSource(MixAudioSource(activeProjection))
                "Screen, microphone and supported device audio sources connected."
            } catch (audioError: Exception) {
                genericStream?.changeAudioSource(MicrophoneSource())
                "Screen and microphone connected. System audio unavailable: ${audioError.message}"
            }
            StreamEngineBridge.update(StreamEngineStatus(
                ready = true,
                captureActive = true,
                message = "$audioMessage Preview is ready; streaming starts only when you press Go Live."
            ))
        } catch (error: Exception) {
            StreamEngineBridge.update(StreamEngineStatus(ready = prepared, message = "Could not start screen source: ${error.message}"))
            stopCapture()
        }
    }

    private fun startStreaming(endpoint: String) {
        val engine = genericStream
        if (engine == null || !StreamEngineBridge.status.value.captureActive) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Start screen capture before going live."))
            return
        }
        if (!endpoint.startsWith("rtmp://", true) && !endpoint.startsWith("rtmps://", true)) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Enter a valid RTMP or RTMPS publishing URL."))
            return
        }
        try {
            engine.startStream(endpoint)
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Connecting to streaming server…"))
        } catch (error: Exception) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Stream could not start: ${error.message}"))
        }
    }

    private fun stopStreaming() {
        val engine = genericStream ?: return
        if (engine.isStreaming) engine.stopStream()
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = false, message = "Stream stopped."))
    }

    private fun startRecording() {
        val engine = genericStream
        if (engine == null || !StreamEngineBridge.status.value.captureActive) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Start screen capture before recording."))
            return
        }
        if (engine.isRecording) return
        try {
            val folder = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "ALEX-LIVE-STUDIO")
            if (!folder.exists() && !folder.mkdirs()) error("Cannot create recording folder")
            val name = "ALEX_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
            val output = File(folder, name)
            engine.startRecord(output.absolutePath, listener = RecordController.Listener { state ->
                val recording = state == RecordController.Status.RECORDING
                StreamEngineBridge.update(StreamEngineBridge.status.value.copy(
                    recording = recording,
                    message = if (recording) "Recording: ${output.name}" else StreamEngineBridge.status.value.message
                ))
                if (state == RecordController.Status.STOPPED) {
                    MediaScannerConnection.scanFile(this, arrayOf(output.absolutePath), arrayOf("video/mp4"), null)
                }
            })
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(recording = true, message = "Recording started."))
        } catch (error: Exception) {
            StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Recording failed: ${error.message}"))
        }
    }

    private fun stopRecording() {
        val engine = genericStream ?: return
        if (engine.isRecording) engine.stopRecord()
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(recording = false, message = "Recording stopped."))
    }

    private fun stopCapture() {
        stopStreaming()
        stopRecording()
        StreamEngineBridge.detachPreview()
        runCatching { genericStream?.changeVideoSource(NoVideoSource()) }
        projection?.stop()
        projection = null
        StreamEngineBridge.update(StreamEngineStatus(
            ready = prepared,
            message = "Screen capture stopped. Encoder remains ready for the next session."
        ))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
        else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder.setContentTitle("ALEX LIVE STUDIO")
            .setContentText("Screen capture / media engine is active")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "ALEX Live Studio", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onConnectionStarted(url: String) {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Connecting to destination…"))
    }

    override fun onConnectionSuccess() {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = true, message = "LIVE • Connected to streaming server"))
    }

    override fun onNewBitrate(bitrate: Long) {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = true, message = "LIVE • ${bitrate / 1000} kbps"))
    }

    override fun onConnectionFailed(reason: String) {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = false, message = "Connection failed: $reason"))
        stopStreaming()
    }

    override fun onDisconnect() {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = false, message = "Disconnected from streaming server."))
    }

    override fun onAuthError() {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(streaming = false, message = "Destination authentication failed."))
    }

    override fun onAuthSuccess() {
        StreamEngineBridge.update(StreamEngineBridge.status.value.copy(message = "Destination authentication accepted."))
    }

    override fun onDestroy() {
        stopStreaming()
        stopRecording()
        StreamEngineBridge.detachPreview()
        projection?.stop()
        projection = null
        genericStream?.release()
        genericStream = null
        StreamEngineBridge.stream = null
        StreamEngineBridge.service = null
        StreamEngineBridge.update(StreamEngineStatus(message = "Studio engine stopped."))
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.alexlive.studio.action.START_CAPTURE"
        const val ACTION_STOP = "com.alexlive.studio.action.STOP_CAPTURE"
        const val ACTION_STREAM_START = "com.alexlive.studio.action.STREAM_START"
        const val ACTION_STREAM_STOP = "com.alexlive.studio.action.STREAM_STOP"
        const val ACTION_RECORD_START = "com.alexlive.studio.action.RECORD_START"
        const val ACTION_RECORD_STOP = "com.alexlive.studio.action.RECORD_STOP"
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_RESULT_DATA = "capture_result_data"
        const val EXTRA_ENDPOINT = "stream_endpoint"
        private const val CHANNEL_ID = "alex_live_studio_engine"
        private const val NOTIFICATION_ID = 4201
    }
}
