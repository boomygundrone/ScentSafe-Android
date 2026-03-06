package com.scentsafe.android.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.scentsafe.android.model.*
import com.scentsafe.android.util.CalculationUtils

class DrowsinessDetectionManager {

    private val _currentState = MutableLiveData(DrowsinessState.NORMAL)
    val currentState: LiveData<DrowsinessState> = _currentState

    private val _currentEAR = MutableLiveData(0.3)
    val currentEAR: LiveData<Double> = _currentEAR

    private val _currentMAR = MutableLiveData(0.3)
    val currentMAR: LiveData<Double> = _currentMAR

    private val _blinkCount = MutableLiveData(0)
    val blinkCount: LiveData<Int> = _blinkCount

    private val _yawnCount = MutableLiveData(0)
    val yawnCount: LiveData<Int> = _yawnCount

    private val _rapidBlinkCount = MutableLiveData(0)

    private val _frameCount = MutableLiveData(0)
    val frameCount: LiveData<Int> = _frameCount

    private val _isBaselineSet = MutableLiveData(false)
    val isBaselineSet: LiveData<Boolean> = _isBaselineSet

    private val _eyeFatiguePercent = MutableLiveData(0.0)
    val eyeFatiguePercent: LiveData<Double> = _eyeFatiguePercent

    private val _drowsinessPercent = MutableLiveData(0.0)
    val drowsinessPercent: LiveData<Double> = _drowsinessPercent

    private val _focusPercent = MutableLiveData(100.0)
    val focusPercent: LiveData<Double> = _focusPercent

    private val _driverAdvice = MutableLiveData("")
    val driverAdvice: LiveData<String> = _driverAdvice

    private val _activeConditions = MutableLiveData<List<String>>(emptyList())
    val activeConditions: LiveData<List<String>> = _activeConditions

    // PERCLOS
    private var perclosLong = 0.0
    private var perclosMedium = 0.0
    private var perclosShort = 0.0
    private val eyeClosureHistory = mutableListOf<EyeClosureRecord>()

    // Head pose
    private var headPitch = 0.0
    private var headYaw = 0.0
    private var headRoll = 0.0

    // Calibration
    private var calibrationProfile: CalibrationProfile? = null
    private var neutralPitch = 0.0
    private var warmupUntil: Long? = null

    // Internal state
    private var currentEARThresh = DetectionConstants.EAR_THRESH
    private var currentMARThresh = DetectionConstants.MAR_THRESH
    private var baselineEAR = 0.0
    private var baselineMAR = 0.0
    private var internalFrameCount = 0

    private var wasEyesClosed = false
    private var wasYawning = false
    private var eyesClosedStartTime: Long? = null
    private var yawnStartTime: Long? = null
    private var lastBlinkTime = 0L

    private var earHistory = mutableListOf<Double>()
    private var marHistory = mutableListOf<Double>()

    private var resetTime = System.currentTimeMillis()
    private var blinkResetTime = System.currentTimeMillis()
    private var rapidBlinkResetTime = System.currentTimeMillis()

    // State machine
    private var lastStateChangeTime = System.currentTimeMillis()
    private var warningStartTime: Long? = null
    private val warningEntryDelay = 1000L
    private val dangerEntryDelay = 500L
    private val warningExitDelay = 3000L
    private val dangerExitDelay = 7000L
    private val warningToDangerTimeout = 10000L
    private var drowsinessEpisodeCount = 0
    private var lastDangerExitTime = 0L

    // Prolonged closure
    private var prolongedClosureDetected = false

    // Head pose tracking
    private var headBobTimestamps = mutableListOf<Long>()
    private var previousPitchAboveThreshold = false
    private var headDropStartTime: Long? = null

    // Early fatigue
    private var earlyFatigueScore = 0.0
    private var blinkQualityHistory = mutableListOf<BlinkQualityRecord>()
    private var lastEAR = 0.3

    private var internalBlinkCount = 0
    private var internalYawnCount = 0
    private var internalRapidBlinkCount = 0

    fun processDetection(landmarks: List<Point2D>, imageWidth: Float = 640f, imageHeight: Float = 480f) {
        val ear = CalculationUtils.calculateEAR(landmarks)
        val mar = CalculationUtils.calculateMAR(landmarks)
        val (pitch, yaw, roll) = CalculationUtils.calculateHeadPose(landmarks, imageWidth, imageHeight)
        processDetection(ear, mar, pitch, yaw, roll)
    }

    fun processDetection(ear: Double, mar: Double, pitch: Double, yaw: Double, roll: Double) {
        internalFrameCount++
        _frameCount.postValue(internalFrameCount)
        val now = System.currentTimeMillis()

        _currentEAR.postValue(ear)
        _currentMAR.postValue(mar)

        warmupUntil?.let { if (now < it) return }
        warmupUntil = null

        establishBaseline(ear, mar)
        addToHistory(ear, mar)

        val smoothEAR = smoothedEAR()
        val smoothMAR = smoothedMAR()

        calibrationProfile?.let { profile ->
            currentEARThresh = profile.earThreshold
            currentMARThresh = profile.marThreshold
        } ?: run {
            if (_isBaselineSet.value == true) {
                currentEARThresh = baselineEAR * 0.70
                currentMARThresh = baselineMAR * 1.4
            } else {
                currentEARThresh = DetectionConstants.EAR_THRESH
                currentMARThresh = DetectionConstants.MAR_THRESH
            }
        }

        detectYawn(smoothMAR, currentMARThresh, now)
        detectBlink(smoothEAR, currentEARThresh, now)

        headPitch = pitch
        headYaw = yaw
        headRoll = roll

        updateHeadPoseTracking(now)
        updatePERCLOS(smoothEAR, currentEARThresh, now)
        updateEarlyFatigueScore()
        resetCounters(now)
        updateDrowsinessState(now)
        updateMetrics()
        updateDriverAdvice()

        lastEAR = smoothEAR
    }

    private fun establishBaseline(ear: Double, mar: Double) {
        if (_isBaselineSet.value == true || internalFrameCount > DetectionConstants.BASELINE_FRAMES) return

        baselineEAR = (baselineEAR * (internalFrameCount - 1) + ear) / internalFrameCount
        baselineMAR = (baselineMAR * (internalFrameCount - 1) + mar) / internalFrameCount

        if (internalFrameCount == DetectionConstants.BASELINE_FRAMES) {
            _isBaselineSet.postValue(true)
        }
    }

    fun resetBaseline() {
        _isBaselineSet.postValue(false)
        baselineEAR = 0.0
        baselineMAR = 0.0
        neutralPitch = 0.0
        internalFrameCount = 0
        internalBlinkCount = 0
        internalYawnCount = 0
        internalRapidBlinkCount = 0
        _frameCount.postValue(0)
        _blinkCount.postValue(0)
        _yawnCount.postValue(0)
        _rapidBlinkCount.postValue(0)
        _currentState.postValue(DrowsinessState.NORMAL)
        earHistory.clear()
        marHistory.clear()
        eyeClosureHistory.clear()
        blinkQualityHistory.clear()
        earlyFatigueScore = 0.0
        perclosLong = 0.0
        perclosMedium = 0.0
        perclosShort = 0.0
        drowsinessEpisodeCount = 0
        lastDangerExitTime = 0L
        wasEyesClosed = false
        wasYawning = false
        eyesClosedStartTime = null
        yawnStartTime = null
        headBobTimestamps.clear()
        previousPitchAboveThreshold = false
        headDropStartTime = null
        resetTime = System.currentTimeMillis()
    }

    private fun addToHistory(ear: Double, mar: Double) {
        earHistory.add(ear)
        marHistory.add(mar)
        if (earHistory.size > DetectionConstants.HISTORY_SIZE) earHistory.removeFirst()
        if (marHistory.size > DetectionConstants.HISTORY_SIZE) marHistory.removeFirst()
    }

    private fun smoothedEAR(): Double =
        if (earHistory.isEmpty()) 0.3 else earHistory.average()

    private fun smoothedMAR(): Double =
        if (marHistory.isEmpty()) 0.3 else marHistory.average()

    private fun detectYawn(mar: Double, threshold: Double, time: Long) {
        if (mar >= threshold) {
            if (!wasYawning) {
                yawnStartTime = time
                wasYawning = true
            }
        } else {
            if (wasYawning) {
                yawnStartTime?.let { start ->
                    val duration = (time - start) / 1000.0
                    if (duration >= DetectionConstants.YAWN_DURATION) {
                        internalYawnCount++
                        _yawnCount.postValue(internalYawnCount)
                    }
                }
                wasYawning = false
                yawnStartTime = null
            }
        }
    }

    private fun detectBlink(ear: Double, threshold: Double, time: Long) {
        if (ear < threshold) {
            if (!wasEyesClosed) {
                wasEyesClosed = true
                eyesClosedStartTime = time
            }
        } else {
            if (wasEyesClosed) {
                internalBlinkCount++
                _blinkCount.postValue(internalBlinkCount)

                val earDrop = lastEAR - ear
                eyesClosedStartTime?.let { start ->
                    val duration = (time - start) / 1000.0
                    blinkQualityHistory.add(BlinkQualityRecord(time, duration, earDrop))
                    if (blinkQualityHistory.size > 100) blinkQualityHistory.removeFirst()
                }

                if (time - lastBlinkTime < 400) {
                    internalRapidBlinkCount++
                    _rapidBlinkCount.postValue(internalRapidBlinkCount)
                }

                lastBlinkTime = time
                wasEyesClosed = false
                eyesClosedStartTime = null
            }
        }

        eyesClosedStartTime?.let { start ->
            prolongedClosureDetected = (time - start) / 1000.0 >= DetectionConstants.EYES_CLOSED_DURATION
        } ?: run { prolongedClosureDetected = false }
    }

    private fun updatePERCLOS(ear: Double, threshold: Double, time: Long) {
        val isClosed = ear < threshold
        eyeClosureHistory.add(EyeClosureRecord(time, isClosed))

        val longWindowStart = time - (DetectionConstants.TIME_WINDOW * 1000).toLong()
        val mediumWindowStart = time - 30_000L
        val shortWindowStart = time - (DetectionConstants.BLINK_TIME_WINDOW * 1000).toLong()
        eyeClosureHistory.removeAll { it.timestamp < longWindowStart }

        val longRecords = eyeClosureHistory
        val mediumRecords = eyeClosureHistory.filter { it.timestamp >= mediumWindowStart }
        val shortRecords = eyeClosureHistory.filter { it.timestamp >= shortWindowStart }

        if (longRecords.isNotEmpty()) {
            perclosLong = longRecords.count { it.isClosed }.toDouble() / longRecords.size * 100.0
        }
        if (mediumRecords.isNotEmpty()) {
            perclosMedium = mediumRecords.count { it.isClosed }.toDouble() / mediumRecords.size * 100.0
        }
        if (shortRecords.isNotEmpty()) {
            perclosShort = shortRecords.count { it.isClosed }.toDouble() / shortRecords.size * 100.0
        }
    }

    private fun updateEarlyFatigueScore() {
        var score = 0.0
        val effectivePerclos = if (drowsinessEpisodeCount == 1) perclosMedium else perclosLong

        when {
            effectivePerclos > 50 -> score += 30
            effectivePerclos > 35 -> score += 25
            effectivePerclos > 20 -> score += 15
            effectivePerclos > 15 -> score += 10
        }

        when {
            internalBlinkCount > DetectionConstants.DROWSINESS_BLINK_THRESH -> score += 20
            internalBlinkCount > DetectionConstants.BLINK_THRESH -> score += 10
        }

        when {
            internalRapidBlinkCount > DetectionConstants.DROWSINESS_RAPID_BLINK_THRESH -> score += 15
            internalRapidBlinkCount > DetectionConstants.RAPID_BLINK_THRESH -> score += 8
        }

        when {
            internalYawnCount >= DetectionConstants.DROWSINESS_YAWN_THRESH -> score += 20
            internalYawnCount >= DetectionConstants.YAWN_THRESH -> score += 10
        }

        if (headBobTimestamps.size >= DetectionConstants.HEAD_BOB_THRESHOLD) {
            score += 15
        }

        earlyFatigueScore = score.coerceAtMost(100.0)
    }

    private fun updateHeadPoseTracking(time: Long) {
        val pitchDeviation = headPitch - neutralPitch
        val isHeadDropping = pitchDeviation > DetectionConstants.HEAD_DROP_DEVIATION

        if (isHeadDropping) {
            if (headDropStartTime == null) headDropStartTime = time
        } else {
            headDropStartTime = null
        }

        if (previousPitchAboveThreshold && !isHeadDropping) {
            headBobTimestamps.add(time)
        }
        previousPitchAboveThreshold = isHeadDropping

        val windowStart = time - (DetectionConstants.HEAD_BOB_WINDOW * 1000).toLong()
        headBobTimestamps.removeAll { it < windowStart }
    }

    private fun isSustainedHeadDrop(time: Long): Boolean {
        val start = headDropStartTime ?: return false
        return (time - start) / 1000.0 >= DetectionConstants.SUSTAINED_HEAD_DROP_DURATION
    }

    private fun resetCounters(time: Long) {
        if ((time - resetTime) / 1000.0 > DetectionConstants.YAWN_TIME_WINDOW) {
            internalYawnCount = 0
            _yawnCount.postValue(0)
            resetTime = time
        }
        if ((time - blinkResetTime) / 1000.0 > DetectionConstants.BLINK_TIME_WINDOW) {
            internalBlinkCount = 0
            _blinkCount.postValue(0)
            blinkResetTime = time
        }
        if ((time - rapidBlinkResetTime) / 1000.0 > DetectionConstants.RAPID_BLINK_WINDOW) {
            internalRapidBlinkCount = 0
            _rapidBlinkCount.postValue(0)
            rapidBlinkResetTime = time
        }
    }

    private fun updateDrowsinessState(time: Long) {
        val rawState: DrowsinessState
        val headBobDetected = headBobTimestamps.size >= DetectionConstants.HEAD_BOB_THRESHOLD
        val effectivePerclos = if (drowsinessEpisodeCount == 1) perclosMedium else perclosLong

        val conditions = mutableListOf<String>()

        val isDangerYawn = internalYawnCount >= DetectionConstants.DROWSINESS_YAWN_THRESH
        val isDangerBlink = internalBlinkCount >= DetectionConstants.DROWSINESS_BLINK_THRESH
        val isDangerRapid = internalRapidBlinkCount >= DetectionConstants.DROWSINESS_RAPID_BLINK_THRESH
        val isDangerYawnDur = wasYawning && yawnStartTime?.let { (time - it) / 1000.0 > DetectionConstants.DROWSINESS_YAWN_DURATION } ?: false
        val isDangerPerclos = effectivePerclos > 35
        val isDangerFatigue = earlyFatigueScore > 70
        val isDangerClosure = prolongedClosureDetected
        val isDangerHeadBob = headBobDetected
        val isDangerHeadDrop = isSustainedHeadDrop(time)

        val hasDanger = isDangerYawn || isDangerBlink || isDangerRapid ||
                isDangerYawnDur || isDangerPerclos || isDangerFatigue ||
                isDangerClosure || isDangerHeadBob || isDangerHeadDrop

        if (hasDanger) {
            rawState = DrowsinessState.DANGER
            if (isDangerYawn) conditions.add("Yawns ${internalYawnCount}/${DetectionConstants.DROWSINESS_YAWN_THRESH}")
            if (isDangerBlink) conditions.add("Blinks ${internalBlinkCount}/${DetectionConstants.DROWSINESS_BLINK_THRESH}")
            if (isDangerRapid) conditions.add("RapidBlinks ${internalRapidBlinkCount}/${DetectionConstants.DROWSINESS_RAPID_BLINK_THRESH}")
            if (isDangerYawnDur) conditions.add("YawnDur >${DetectionConstants.DROWSINESS_YAWN_DURATION}s")
            if (isDangerPerclos) conditions.add("PERCLOS ${"%.0f".format(effectivePerclos)}%>35%")
            if (isDangerFatigue) conditions.add("Fatigue ${"%.0f".format(earlyFatigueScore)}>70")
            if (isDangerClosure) conditions.add("EyesClosed >1.5s")
            if (isDangerHeadBob) conditions.add("HeadBobs ${headBobTimestamps.size}x")
            if (isDangerHeadDrop) conditions.add("HeadDrop >${DetectionConstants.SUSTAINED_HEAD_DROP_DURATION.toInt()}s")
        } else {
            val isWarningYawn = internalYawnCount >= DetectionConstants.YAWN_THRESH
            val isWarningBlink = internalBlinkCount >= DetectionConstants.BLINK_THRESH
            val isWarningRapid = internalRapidBlinkCount >= DetectionConstants.RAPID_BLINK_THRESH
            val isWarningYawning = wasYawning
            val isWarningPerclos = effectivePerclos > 15
            val isWarningFatigue = earlyFatigueScore > 40

            val hasWarning = isWarningYawn || isWarningBlink || isWarningRapid ||
                    isWarningYawning || isWarningPerclos || isWarningFatigue

            if (hasWarning) {
                rawState = DrowsinessState.WARNING
                if (isWarningYawn) conditions.add("Yawns ${internalYawnCount}/${DetectionConstants.YAWN_THRESH}")
                if (isWarningBlink) conditions.add("Blinks ${internalBlinkCount}/${DetectionConstants.BLINK_THRESH}")
                if (isWarningRapid) conditions.add("RapidBlinks ${internalRapidBlinkCount}/${DetectionConstants.RAPID_BLINK_THRESH}")
                if (isWarningYawning) conditions.add("Yawning now")
                if (isWarningPerclos) conditions.add("PERCLOS ${"%.0f".format(effectivePerclos)}%>15%")
                if (isWarningFatigue) conditions.add("Fatigue ${"%.0f".format(earlyFatigueScore)}>40")
            } else {
                rawState = DrowsinessState.NORMAL
            }
        }

        _activeConditions.postValue(conditions)
        applyHysteresis(rawState, time)
    }

    private fun applyHysteresis(rawState: DrowsinessState, time: Long) {
        val elapsed = time - lastStateChangeTime
        val current = _currentState.value ?: DrowsinessState.NORMAL

        when (current) {
            DrowsinessState.NORMAL -> {
                if (rawState == DrowsinessState.DANGER && elapsed >= dangerEntryDelay)
                    transitionTo(DrowsinessState.DANGER, time)
                else if (rawState == DrowsinessState.WARNING && elapsed >= warningEntryDelay) {
                    transitionTo(DrowsinessState.WARNING, time)
                    warningStartTime = time
                }
            }
            DrowsinessState.WARNING -> {
                if (rawState == DrowsinessState.DANGER && elapsed >= dangerEntryDelay)
                    transitionTo(DrowsinessState.DANGER, time)
                else if (rawState == DrowsinessState.NORMAL && elapsed >= warningExitDelay)
                    transitionTo(DrowsinessState.NORMAL, time)

                warningStartTime?.let { start ->
                    if (time - start > warningToDangerTimeout && time - lastDangerExitTime > 30_000L)
                        transitionTo(DrowsinessState.DANGER, time)
                }
            }
            DrowsinessState.DANGER -> {
                if ((rawState == DrowsinessState.NORMAL || rawState == DrowsinessState.WARNING) && elapsed >= dangerExitDelay)
                    transitionTo(DrowsinessState.NORMAL, time)
            }
        }
    }

    private fun transitionTo(state: DrowsinessState, time: Long) {
        val current = _currentState.value ?: DrowsinessState.NORMAL
        if (current == DrowsinessState.DANGER && state != DrowsinessState.DANGER) {
            lastDangerExitTime = time
        }
        _currentState.postValue(state)
        lastStateChangeTime = time
        if (state == DrowsinessState.DANGER) drowsinessEpisodeCount++
        if (state == DrowsinessState.WARNING) warningStartTime = time
        if (state == DrowsinessState.NORMAL) warningStartTime = null
    }

    private fun updateMetrics() {
        _eyeFatiguePercent.postValue((perclosLong * 2.0).coerceAtMost(100.0))
        _drowsinessPercent.postValue(earlyFatigueScore)

        var focusDeduction = 0.0
        if (Math.abs(headYaw) > 15) focusDeduction += Math.abs(headYaw)
        val pitchDev = headPitch - neutralPitch
        if (pitchDev > 10) focusDeduction += pitchDev
        if (perclosShort > 10) focusDeduction += perclosShort
        _focusPercent.postValue((100.0 - focusDeduction).coerceAtLeast(0.0))
    }

    private fun updateDriverAdvice() {
        val state = _currentState.value ?: DrowsinessState.NORMAL
        val advice = when (state) {
            DrowsinessState.NORMAL -> {
                if (earlyFatigueScore > 20) "Stay alert. Early signs of fatigue detected."
                else "Drive safely. You're doing great!"
            }
            DrowsinessState.WARNING -> {
                when {
                    internalYawnCount >= DetectionConstants.YAWN_THRESH ->
                        "Frequent yawning detected. Consider taking a break."
                    internalRapidBlinkCount >= DetectionConstants.RAPID_BLINK_THRESH ->
                        "Rapid blinking detected. You may be getting tired."
                    else -> "Warning: Signs of drowsiness detected."
                }
            }
            DrowsinessState.DANGER -> {
                if (perclosLong > 35) "DANGER: Prolonged eye closure! Pull over immediately."
                else "ALERT: You appear drowsy. Please stop and rest."
            }
        }
        _driverAdvice.postValue(advice)
    }

    fun resetDetectionState() {
        wasEyesClosed = false
        wasYawning = false
        eyesClosedStartTime = null
        yawnStartTime = null
        headBobTimestamps.clear()
        previousPitchAboveThreshold = false
        headDropStartTime = null
    }

    fun applyCalibrationProfile(profile: CalibrationProfile) {
        resetBaseline()
        calibrationProfile = profile
        neutralPitch = profile.neutralPitch
        currentEARThresh = profile.earThreshold
        currentMARThresh = profile.marThreshold
        _isBaselineSet.postValue(true)
        prolongedClosureDetected = false
        warmupUntil = System.currentTimeMillis() + 3000L
    }
}
