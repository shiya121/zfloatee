package com.zfloatee.app.capture

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScreenCaptureManager {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false

    @Volatile
    var lastCapturedBitmap: Bitmap? = null
        private set

    fun isCurrentlyRecording(): Boolean = isRecording

    fun initProjection(context: Context, resultCode: Int, data: Intent): MediaProjection? {
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection?.stop()
        mediaProjection = mgr.getMediaProjection(resultCode, data)?.also { proj ->
            proj.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    virtualDisplay?.release()
                    virtualDisplay = null
                }
            }, Handler(Looper.getMainLooper()))
        }
        return mediaProjection
    }

    fun captureOnce(context: Context, onCaptured: ((Bitmap?) -> Unit)? = null) {
        val proj = mediaProjection ?: run {
            onCaptured?.invoke(null)
            return
        }
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val display = proj.createVirtualDisplay(
            "zfloatee_capture",
            width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface, null, null
        )

        Handler(Looper.getMainLooper()).postDelayed({
            val image = reader.acquireLatestImage()
            var bmp: Bitmap? = null
            if (image != null) {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val raw = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                raw.copyPixelsFromBuffer(buffer)
                bmp = Bitmap.createBitmap(raw, 0, 0, width, height)
                raw.recycle()
                image.close()
                lastCapturedBitmap = bmp
                saveBitmapToGallery(context, bmp)
            }
            display.release()
            reader.close()
            onCaptured?.invoke(bmp)
        }, 250L)
    }

    fun toggleRecording(context: Context): Boolean {
        return if (isRecording) {
            stopRecording(context)
            false
        } else {
            startRecording(context)
            true
        }
    }

    private fun startRecording(context: Context) {
        val proj = mediaProjection ?: return
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceAtMost(1080)
        val height = metrics.heightPixels.coerceAtMost(2400)

        val outFile = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "zfloatee_${timestamp()}.mp4"
        )

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        recorder.apply {
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setOutputFile(outFile.absolutePath)
            setVideoSize(width, height)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            setVideoEncodingBitRate(4_000_000)
            setVideoFrameRate(30)
            prepare()
        }

        virtualDisplay = proj.createVirtualDisplay(
            "zfloatee_record",
            width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            recorder.surface, null, null
        )
        recorder.start()
        mediaRecorder = recorder
        isRecording = true
        Toast.makeText(context, "Rekam layar dimulai", Toast.LENGTH_SHORT).show()
    }

    private fun stopRecording(context: Context) {
        runCatching {
            mediaRecorder?.stop()
            mediaRecorder?.reset()
            mediaRecorder?.release()
        }
        virtualDisplay?.release()
        mediaRecorder = null
        virtualDisplay = null
        isRecording = false
        Toast.makeText(context, "Rekam layar disimpan", Toast.LENGTH_SHORT).show()
    }

    private fun saveBitmapToGallery(context: Context, bmp: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "zfloatee_${timestamp()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/zfloatee")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Screenshot disimpan ke Pictures/zfloatee", Toast.LENGTH_SHORT).show()
        }
    }

    fun release() {
        virtualDisplay?.release()
        mediaProjection?.stop()
        virtualDisplay = null
        mediaProjection = null
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}
