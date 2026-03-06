package com.scentsafe.android.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.scentsafe.android.data.db.AppDatabase
import com.scentsafe.android.data.db.AlertnessEventEntity
import com.scentsafe.android.data.db.ScoreStateEntity
import com.scentsafe.android.model.*
import kotlinx.coroutines.*
import kotlin.math.ceil

class AlertnessScoreManager(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _score = MutableLiveData(100)
    val score: LiveData<Int> = _score

    private val _behaviorScore = MutableLiveData(0)
    val behaviorScore: LiveData<Int> = _behaviorScore

    private val _alertnessLevel = MutableLiveData(AlertnessLevel.ENERGIZED)
    val alertnessLevel: LiveData<AlertnessLevel> = _alertnessLevel

    private val _isResting = MutableLiveData(false)
    val isResting: LiveData<Boolean> = _isResting

    private val _restStartTime = MutableLiveData<Long?>(null)
    val restStartTime: LiveData<Long?> = _restStartTime

    private val _showRestSuggestion = MutableLiveData(false)
    val showRestSuggestion: LiveData<Boolean> = _showRestSuggestion

    private var previousState = DrowsinessState.NORMAL
    private var restJob: Job? = null
    private var restDismissedAt: Long? = null
    private var restDismissedScore: Int? = null

    private val warningPenalty = 3
    private val dangerPenalty = 10
    private val restBonus = 20
    private val restIntervalMs = 10 * 60 * 1000L
    private val restSuggestionThreshold = 20

    init {
        loadState()
    }

    fun handleStateTransition(oldState: DrowsinessState, newState: DrowsinessState) {
        if (oldState == newState) return
        previousState = newState

        when (newState) {
            DrowsinessState.WARNING -> applyDelta(-warningPenalty, AlertnessEventType.WARNING)
            DrowsinessState.DANGER -> applyDelta(-dangerPenalty, AlertnessEventType.DANGER)
            DrowsinessState.NORMAL -> {}
        }
        checkRestSuggestion()
    }

    fun startResting() {
        if (_isResting.value == true) return
        _isResting.postValue(true)
        _restStartTime.postValue(System.currentTimeMillis())
        startRestTimer()
        saveState()
    }

    fun stopResting() {
        if (_isResting.value != true) return
        _isResting.postValue(false)
        restJob?.cancel()
        restJob = null
        _restStartTime.postValue(null)
        saveState()
    }

    fun dismissRestSuggestion() {
        _showRestSuggestion.postValue(false)
        restDismissedAt = System.currentTimeMillis()
        restDismissedScore = _score.value
    }

    val restMinutesToFullRecharge: Int
        get() {
            val deficit = 100 - (_score.value ?: 100)
            if (deficit <= 0) return 0
            return (ceil(deficit.toDouble() / restBonus) * 10).toInt()
        }

    fun applyDailySleepReplenish(duration: SleepDuration) {
        val target = duration.replenishScore
        val currentScore = _score.value ?: 100
        val delta = target - currentScore
        _score.postValue(target)
        _alertnessLevel.postValue(AlertnessLevel.from(target))

        scope.launch {
            val event = AlertnessEventEntity(
                id = java.util.UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                eventType = AlertnessEventType.SLEEP_REPLENISH.raw,
                scoreDelta = delta,
                scoreAfter = target
            )
            db.alertnessEventDao().insertEvent(event)
        }
        saveState()
    }

    fun addBehaviorPoints(points: Int) {
        _behaviorScore.postValue((_behaviorScore.value ?: 0) + points)
        saveState()
    }

    fun resetScore() {
        _score.postValue(100)
        _alertnessLevel.postValue(AlertnessLevel.ENERGIZED)
        _showRestSuggestion.postValue(false)
        restDismissedAt = null
        restDismissedScore = null
        saveState()
    }

    private fun applyDelta(delta: Int, eventType: AlertnessEventType) {
        val currentScore = _score.value ?: 100
        val newScore = (currentScore + delta).coerceIn(0, 100)
        _score.postValue(newScore)
        _alertnessLevel.postValue(AlertnessLevel.from(newScore))

        scope.launch {
            val event = AlertnessEventEntity(
                id = java.util.UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                eventType = eventType.raw,
                scoreDelta = delta,
                scoreAfter = newScore
            )
            db.alertnessEventDao().insertEvent(event)
            db.alertnessEventDao().trimOldEvents()
        }
        saveState()
    }

    private fun startRestTimer() {
        restJob?.cancel()
        restJob = scope.launch {
            while (isActive) {
                delay(restIntervalMs)
                withContext(Dispatchers.Main) {
                    applyRestRecovery()
                }
            }
        }
    }

    private fun applyRestRecovery() {
        val currentScore = _score.value ?: 100
        if (currentScore >= 100) return
        applyDelta(restBonus, AlertnessEventType.REST_RECOVERY)
        checkRestSuggestion()
    }

    private fun checkRestSuggestion() {
        val currentScore = _score.value ?: 100
        if (currentScore > restSuggestionThreshold) {
            _showRestSuggestion.postValue(false)
            return
        }

        restDismissedAt?.let { dismissedAt ->
            restDismissedScore?.let { dismissedScore ->
                val timeSince = System.currentTimeMillis() - dismissedAt
                val scoreDrop = dismissedScore - currentScore
                if (timeSince < 15 * 60 * 1000L && scoreDrop < 10) return
            }
        }

        _showRestSuggestion.postValue(true)
    }

    private fun saveState() {
        scope.launch {
            db.scoreStateDao().saveScoreState(
                ScoreStateEntity(
                    score = _score.value ?: 100,
                    behaviorScore = _behaviorScore.value ?: 0,
                    lastRestStart = if (_isResting.value == true) _restStartTime.value else null,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    private fun loadState() {
        scope.launch {
            val state = db.scoreStateDao().getScoreState() ?: return@launch
            withContext(Dispatchers.Main) {
                _score.value = state.score
                _behaviorScore.value = state.behaviorScore
                _alertnessLevel.value = AlertnessLevel.from(state.score)

                state.lastRestStart?.let { restStart ->
                    val elapsed = System.currentTimeMillis() - restStart
                    val ticks = (elapsed / restIntervalMs).toInt()
                    if (ticks > 0) {
                        val currentScore = state.score
                        val recovery = minOf(100 - currentScore, ticks * restBonus)
                        val newScore = minOf(100, currentScore + recovery)
                        _score.value = newScore
                        _alertnessLevel.value = AlertnessLevel.from(newScore)
                    }
                }
            }
        }
    }
}
