package com.example.x_parentalcontrol.core.device

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

class RemoteCameraManager(private val context: Context) : LifecycleOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    companion object {
        private const val TAG = "RemoteCameraManager"
    }

    init {
        Handler(Looper.getMainLooper()).post {
            try {
                lifecycleRegistry.currentState = Lifecycle.State.CREATED
                lifecycleRegistry.currentState = Lifecycle.State.STARTED
                lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            } catch (e: Exception) {
                Log.e(TAG, "Lifecycle init error: ${e.message}")
            }
        }
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun capturePhotoInBackground(
        useFrontCamera: Boolean,
        enableFlash: Boolean,
        onPhotoReady: (String?) -> Unit
    ) {
        if (!hasCameraPermission()) {
            Log.w(TAG, "CAMERA permission missing on device!")
            onPhotoReady(null)
            return
        }

        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

        if (enableFlash && !useFrontCamera) {
            // For Flash Photos: Use CameraX Native Flash Shutter (Auto-Extinguishes Flash Hardware)
            Log.i(TAG, "Executing Flash Photo via CameraX Engine...")
            tryCameraXCapture(useFrontCamera = false, enableFlash = true) { base64Photo ->
                if (!base64Photo.isNullOrBlank()) {
                    onPhotoReady(base64Photo)
                } else {
                    Log.w(TAG, "CameraX flash photo returned null. Falling back to Camera2 engine...")
                    val matchingIds = getMatchingCameraIds(cameraManager, wantFront = false)
                    tryCamera2WithCandidates(cameraManager, matchingIds, 0, useFrontCamera = false, enableFlash = true, onPhotoReady)
                }
            }
        } else {
            // Standard Photo (No Flash / Front Selfie): Use Camera2 Engine
            val matchingIds = getMatchingCameraIds(cameraManager, useFrontCamera)
            tryCamera2WithCandidates(cameraManager, matchingIds, 0, useFrontCamera, enableFlash = false, onPhotoReady)
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryCamera2WithCandidates(
        cameraManager: CameraManager,
        candidateIds: List<String>,
        candidateIndex: Int,
        useFrontCamera: Boolean,
        enableFlash: Boolean,
        onPhotoReady: (String?) -> Unit
    ) {
        if (candidateIndex >= candidateIds.size) {
            Log.w(TAG, "All Camera2 candidate IDs exhausted. Falling back to CameraX engine...")
            tryCameraXCapture(useFrontCamera, enableFlash, onPhotoReady)
            return
        }

        val cameraId = candidateIds[candidateIndex]
        Log.i(TAG, "Trying Camera2 capture with Camera ID: $cameraId (Candidate ${candidateIndex + 1}/${candidateIds.size})")

        val cameraThread = HandlerThread("CameraBgThread_$cameraId").apply { start() }
        val backgroundHandler = Handler(cameraThread.looper)

        try {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val optimalSize = getOptimalJpegSize(characteristics)
            val imageReader = ImageReader.newInstance(optimalSize.width, optimalSize.height, ImageFormat.JPEG, 2)

            var activeCameraDevice: CameraDevice? = null
            var activeCaptureSession: CameraCaptureSession? = null

            imageReader.setOnImageAvailableListener({ reader ->
                try {
                    val image = reader.acquireLatestImage()
                    if (image != null) {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        image.close()

                        val base64 = processJpegBytesToBase64(bytes)
                        Log.i(TAG, "Successfully captured fresh Camera2 photo on Camera ID $cameraId! Base64 len: ${base64?.length}")
                        onPhotoReady(base64)
                    } else {
                        tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "ImageReader error on Camera ID $cameraId: ${e.message}")
                    tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                } finally {
                    extinguishTorchAndCloseCamera(activeCameraDevice, activeCaptureSession, imageReader.surface, cameraManager, cameraId, cameraThread, imageReader)
                }
            }, backgroundHandler)

            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    activeCameraDevice = camera
                    try {
                        val surface = imageReader.surface

                        camera.createCaptureSession(
                            listOf(surface),
                            object : CameraCaptureSession.StateCallback() {
                                override fun onConfigured(session: CameraCaptureSession) {
                                    activeCaptureSession = session
                                    try {
                                        if (enableFlash && !useFrontCamera) {
                                            val torchBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                                addTarget(surface)
                                                set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
                                            }
                                            session.setRepeatingRequest(torchBuilder.build(), null, backgroundHandler)

                                            backgroundHandler.postDelayed({
                                                try {
                                                    val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                                        addTarget(surface)
                                                        set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                                        set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
                                                    }
                                                    session.capture(captureBuilder.build(), object : CameraCaptureSession.CaptureCallback() {
                                                        override fun onCaptureCompleted(
                                                            session: CameraCaptureSession,
                                                            request: CaptureRequest,
                                                            result: TotalCaptureResult
                                                        ) {
                                                            super.onCaptureCompleted(session, request, result)
                                                        }
                                                    }, backgroundHandler)
                                                } catch (e: Exception) {
                                                    extinguishTorchAndCloseCamera(camera, session, surface, cameraManager, cameraId, cameraThread, imageReader)
                                                }
                                            }, 350)

                                        } else {
                                            val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                                addTarget(surface)
                                                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                            }
                                            session.capture(captureBuilder.build(), object : CameraCaptureSession.CaptureCallback() {
                                                override fun onCaptureCompleted(
                                                    session: CameraCaptureSession,
                                                    request: CaptureRequest,
                                                    result: TotalCaptureResult
                                                ) {
                                                    super.onCaptureCompleted(session, request, result)
                                                }
                                            }, backgroundHandler)
                                        }
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Capture session error on Camera ID $cameraId: ${e.message}")
                                        extinguishTorchAndCloseCamera(camera, session, surface, cameraManager, cameraId, cameraThread, imageReader)
                                        tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                                    }
                                }

                                override fun onConfigureFailed(session: CameraCaptureSession) {
                                    Log.e(TAG, "Session onConfigureFailed on Camera ID $cameraId")
                                    extinguishTorchAndCloseCamera(camera, session, surface, cameraManager, cameraId, cameraThread, imageReader)
                                    tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                                }
                            },
                            backgroundHandler
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error opening session on Camera ID $cameraId: ${e.message}")
                        extinguishTorchAndCloseCamera(camera, null, imageReader.surface, cameraManager, cameraId, cameraThread, imageReader)
                        tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    extinguishTorchAndCloseCamera(camera, null, imageReader.surface, cameraManager, cameraId, cameraThread, imageReader)
                    tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    Log.e(TAG, "CameraDevice onError code $error on Camera ID $cameraId")
                    extinguishTorchAndCloseCamera(camera, null, imageReader.surface, cameraManager, cameraId, cameraThread, imageReader)
                    tryNextCandidate(cameraManager, candidateIds, candidateIndex, useFrontCamera, enableFlash, cameraThread, imageReader, onPhotoReady)
                }
            }, backgroundHandler)

        } catch (e: Exception) {
            Log.e(TAG, "Camera2 setup error on Camera ID $cameraId: ${e.message}")
            cameraThread.quitSafely()
            tryCamera2WithCandidates(cameraManager, candidateIds, candidateIndex + 1, useFrontCamera, enableFlash, onPhotoReady)
        }
    }

    private fun extinguishTorchAndCloseCamera(
        camera: CameraDevice?,
        session: CameraCaptureSession?,
        surface: Surface,
        cameraManager: CameraManager,
        cameraId: String,
        cameraThread: HandlerThread,
        imageReader: ImageReader
    ) {
        try { session?.stopRepeating() } catch (e: Exception) {}

        try {
            if (session != null && camera != null) {
                val offBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    addTarget(surface)
                    set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                }
                session.capture(offBuilder.build(), null, null)
            }
        } catch (e: Exception) {}

        try { session?.close() } catch (e: Exception) {}
        try { camera?.close() } catch (e: Exception) {}
        try { imageReader.close() } catch (e: Exception) {}

        // Post Delayed Force Torch Shutdown after HAL unbinds CameraDevice
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                cameraManager.setTorchMode(cameraId, false)
            } catch (e: Exception) {}
        }, 500)

        try { cameraThread.quitSafely() } catch (e: Exception) {}
    }

    private fun tryNextCandidate(
        cameraManager: CameraManager,
        candidateIds: List<String>,
        currentIndex: Int,
        useFrontCamera: Boolean,
        enableFlash: Boolean,
        cameraThread: HandlerThread,
        imageReader: ImageReader,
        onPhotoReady: (String?) -> Unit
    ) {
        try { imageReader.close() } catch (e: Exception) {}
        try { cameraThread.quitSafely() } catch (e: Exception) {}

        Handler(Looper.getMainLooper()).post {
            tryCamera2WithCandidates(cameraManager, candidateIds, currentIndex + 1, useFrontCamera, enableFlash, onPhotoReady)
        }
    }

    private fun tryCameraXCapture(
        useFrontCamera: Boolean,
        enableFlash: Boolean,
        onPhotoReady: (String?) -> Unit
    ) {
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            try {
                lifecycleRegistry.currentState = Lifecycle.State.INITIALIZED
                lifecycleRegistry.currentState = Lifecycle.State.CREATED
                lifecycleRegistry.currentState = Lifecycle.State.STARTED
                lifecycleRegistry.currentState = Lifecycle.State.RESUMED

                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()

                        val cameraSelector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        val flashMode = if (enableFlash && !useFrontCamera) {
                            ImageCapture.FLASH_MODE_ON
                        } else {
                            ImageCapture.FLASH_MODE_OFF
                        }

                        val imageCapture = ImageCapture.Builder()
                            .setFlashMode(flashMode)
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(this@RemoteCameraManager, cameraSelector, imageCapture)

                        imageCapture.takePicture(
                            cameraExecutor,
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val base64 = processImageProxyToBase64(image)
                                    image.close()
                                    mainHandler.post {
                                        try { cameraProvider.unbindAll() } catch (e: Exception) {}
                                    }
                                    onPhotoReady(base64)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.e(TAG, "CameraX capture error: ${exception.message}", exception)
                                    mainHandler.post {
                                        try { cameraProvider.unbindAll() } catch (e: Exception) {}
                                    }
                                    onPhotoReady(null)
                                }
                            }
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed CameraX capture listener: ${e.message}", e)
                        onPhotoReady(null)
                    }
                }, ContextCompat.getMainExecutor(context))

            } catch (e: Exception) {
                Log.e(TAG, "Failed CameraX capture mainHandler post: ${e.message}", e)
                onPhotoReady(null)
            }
        }
    }

    private fun getMatchingCameraIds(cameraManager: CameraManager, wantFront: Boolean): List<String> {
        val matchingIds = mutableListOf<String>()
        try {
            val targetFacing = if (wantFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            for (id in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == targetFacing) {
                    matchingIds.add(id)
                }
            }
            if (matchingIds.isEmpty()) {
                matchingIds.addAll(cameraManager.cameraIdList)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error querying camera IDs: ${e.message}")
        }
        return matchingIds
    }

    private fun getOptimalJpegSize(characteristics: CameraCharacteristics): Size {
        val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val sizes = map?.getOutputSizes(ImageFormat.JPEG) ?: emptyArray()

        return sizes.firstOrNull { it.width in 1280..1920 && it.height in 720..1080 }
            ?: sizes.firstOrNull { it.width <= 1920 }
            ?: sizes.firstOrNull()
            ?: Size(1280, 720)
    }

    private fun processJpegBytesToBase64(bytes: ByteArray): String? {
        return try {
            var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

            val maxDim = maxOf(bitmap.width, bitmap.height)
            if (maxDim > 480) {
                val scale = 480f / maxDim
                val scaled = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
                bitmap.recycle()
                bitmap = scaled
            }

            val outputStream = ByteArrayOutputStream()
            val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, 50, outputStream)
            val compressedBytes = outputStream.toByteArray()
            bitmap.recycle()

            "data:image/webp;base64," + Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Error converting JPEG to Base64: ${e.message}")
            null
        }
    }

    private fun processImageProxyToBase64(image: ImageProxy): String? {
        return try {
            val buffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val rotationDegrees = image.imageInfo.rotationDegrees
            var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

            if (rotationDegrees != 0) {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                bitmap.recycle()
                bitmap = rotated
            }

            val maxDim = maxOf(bitmap.width, bitmap.height)
            if (maxDim > 480) {
                val scale = 480f / maxDim
                val scaled = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
                bitmap.recycle()
                bitmap = scaled
            }

            val outputStream = ByteArrayOutputStream()
            val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, 50, outputStream)
            val compressedBytes = outputStream.toByteArray()
            bitmap.recycle()

            "data:image/webp;base64," + Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Error processing ImageProxy: ${e.message}")
            null
        }
    }
}
