package com.scentsafe.android.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import com.scentsafe.android.model.DetectionConstants
import com.scentsafe.android.model.Point2D

class FaceLandmarkViewModel {

    private val _landmarks = MutableLiveData<List<Point2D>>(emptyList())
    val landmarks: LiveData<List<Point2D>> = _landmarks

    private val _faceDetected = MutableLiveData(false)
    val faceDetected: LiveData<Boolean> = _faceDetected

    private var faceLandmarker: FaceLandmarker? = null
    private var lastInferenceTime = 0L
    private val inferenceIntervalMs = (DetectionConstants.INFERENCE_INTERVAL_MS * 1000).toLong()

    fun setupLandmarker(context: Context) {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("face_landmarker.task")
                .build()

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumFaces(1)
                .setMinFaceDetectionConfidence(0.6f)
                .setMinFacePresenceConfidence(0.6f)
                .setMinTrackingConfidence(0.7f)
                .setResultListener { result, _ -> handleResult(result) }
                .setErrorListener { error ->
                    _faceDetected.postValue(false)
                    _landmarks.postValue(emptyList())
                }
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun processFrame(bitmap: Bitmap, timestampMs: Long) {
        val now = System.currentTimeMillis()
        if (now - lastInferenceTime < inferenceIntervalMs) return
        lastInferenceTime = now

        try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            faceLandmarker?.detectAsync(mpImage, timestampMs)
        } catch (e: Exception) {
            // Frame processing error; skip this frame
        }
    }

    private fun handleResult(result: FaceLandmarkerResult) {
        if (result.faceLandmarks().isEmpty()) {
            _faceDetected.postValue(false)
            _landmarks.postValue(emptyList())
            return
        }

        val points = result.faceLandmarks()[0].map { landmark ->
            Point2D(landmark.x(), landmark.y())
        }

        _faceDetected.postValue(true)
        _landmarks.postValue(points)
    }

    fun close() {
        faceLandmarker?.close()
        faceLandmarker = null
    }
}
