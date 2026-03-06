package com.scentsafe.android.ui.driving

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentDrivingBinding
import com.scentsafe.android.util.toBitmap
import com.scentsafe.android.model.DrowsinessState
import com.scentsafe.android.ui.main.MainActivity
import com.scentsafe.android.viewmodel.SoundManager
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import android.os.Handler
import android.os.Looper

class DrivingFragment : Fragment() {

    private var _binding: FragmentDrivingBinding? = null
    private val binding get() = _binding!!

    private val mainActivity: MainActivity
        get() = activity as MainActivity

    private val drowsinessManager get() = mainActivity.drowsinessDetectionManager
    private val faceLandmarker get() = mainActivity.faceLandmarkViewModel
    private val bluetoothManager get() = mainActivity.bluetoothManager
    private val soundManager get() = mainActivity.soundManager
    private val alertnessManager get() = mainActivity.alertnessScoreManager
    private val rideHistoryManager get() = mainActivity.rideHistoryManager
    private val drivingMonitor get() = mainActivity.drivingMonitor

    private var isDriving = false
    private var driveStartTime = 0L
    private val elapsedHandler = Handler(Looper.getMainLooper())
    private val elapsedRunnable = object : Runnable {
        override fun run() {
            if (isDriving) {
                val elapsed = (System.currentTimeMillis() - driveStartTime) / 1000
                val mins = elapsed / 60
                val secs = elapsed % 60
                binding.elapsedTimeText.text = "%d:%02d".format(mins, secs)
                elapsedHandler.postDelayed(this, 1000)
            }
        }
    }

    private var lastState = DrowsinessState.NORMAL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDrivingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        faceLandmarker.setupLandmarker(requireContext())

        setupDriveButton()
        setupCalibrateButton()
        observeState()
        observeMetrics()
        observeLandmarks()
    }

    private fun setupDriveButton() {
        binding.driveButton.setOnClickListener {
            if (isDriving) {
                endDrive()
            } else {
                startDrive()
            }
        }
    }

    private fun setupCalibrateButton() {
        binding.calibrateButton.setOnClickListener {
            // TODO: Navigate to calibration or show calibration dialog
            drowsinessManager.resetBaseline()
        }
    }

    private fun startDrive() {
        if (!hasCameraPermission()) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQ_CAMERA)
            return
        }

        isDriving = true
        driveStartTime = System.currentTimeMillis()
        binding.driveButton.text = getString(R.string.end_drive)
        binding.driveButton.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.danger))
        binding.elapsedTimeText.visibility = View.VISIBLE
        binding.cameraPreview.visibility = View.VISIBLE
        binding.placeholderLayout.visibility = View.GONE

        alertnessManager.handleStateTransition(lastState, DrowsinessState.NORMAL)
        rideHistoryManager.startRide(alertnessManager.score.value ?: 100)
        drivingMonitor.startMonitoring()

        startCamera()
        elapsedHandler.post(elapsedRunnable)
    }

    private fun endDrive() {
        isDriving = false
        elapsedHandler.removeCallbacks(elapsedRunnable)
        binding.driveButton.text = getString(R.string.start_drive)
        binding.driveButton.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.success))
        binding.elapsedTimeText.visibility = View.GONE
        binding.cameraPreview.visibility = View.GONE
        binding.placeholderLayout.visibility = View.VISIBLE

        rideHistoryManager.endRide(alertnessManager.score.value ?: 100)
        drivingMonitor.stopMonitoring()
        stopCamera()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                        processImage(imageProxy)
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun stopCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun processImage(imageProxy: ImageProxy) {
        try {
            val bitmap = imageProxy.toBitmap()
            faceLandmarker.processFrame(bitmap, System.currentTimeMillis())
        } finally {
            imageProxy.close()
        }
    }

    private fun observeLandmarks() {
        faceLandmarker.landmarks.observe(viewLifecycleOwner) { landmarks ->
            if (landmarks.isNotEmpty() && isDriving) {
                drowsinessManager.processDetection(landmarks, 640f, 480f)
            }
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                drowsinessManager.currentState.observe(viewLifecycleOwner) { state ->
                    updateBackgroundColor(state)
                    binding.statusChip.text = state.raw
                    binding.statusChip.setChipBackgroundColorResource(
                        when (state) {
                            DrowsinessState.NORMAL -> R.color.success
                            DrowsinessState.WARNING -> R.color.warning
                            DrowsinessState.DANGER -> R.color.danger
                        }
                    )

                    if (isDriving) {
                        alertnessManager.handleStateTransition(lastState, state)
                        rideHistoryManager.recordStateChange(state, alertnessManager.score.value ?: 100)
                        soundManager.playAlertForState(state)
                        bluetoothManager.sendState(state)
                        if (state == DrowsinessState.DANGER) {
                            SoundManager.triggerVibration(requireContext())
                        }
                    }
                    lastState = state
                }

                drowsinessManager.driverAdvice.observe(viewLifecycleOwner) { advice ->
                    binding.driverAdviceText.text = advice
                }
            }
        }
    }

    private fun observeMetrics() {
        drowsinessManager.eyeFatiguePercent.observe(viewLifecycleOwner) { value ->
            binding.eyeFatigueProgress.setProgressCompat((value).toInt(), true)
        }
        drowsinessManager.drowsinessPercent.observe(viewLifecycleOwner) { value ->
            binding.drowsinessProgress.setProgressCompat((value).toInt(), true)
        }
        drowsinessManager.focusPercent.observe(viewLifecycleOwner) { value ->
            binding.focusProgress.setProgressCompat((value).toInt(), true)
        }
    }

    private fun updateBackgroundColor(state: DrowsinessState) {
        val colorRes = when (state) {
            DrowsinessState.NORMAL -> R.color.state_normal_bg
            DrowsinessState.WARNING -> R.color.state_warning_bg
            DrowsinessState.DANGER -> R.color.state_danger_bg
        }
        binding.rootLayout.setBackgroundColor(ContextCompat.getColor(requireContext(), colorRes))
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAMERA && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startDrive()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (isDriving) endDrive()
        faceLandmarker.close()
        _binding = null
    }

    companion object {
        private const val REQ_CAMERA = 1001
    }
}
