package com.scentsafe.android.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.scentsafe.android.data.db.AppDatabase
import com.scentsafe.android.data.db.RideEntity
import com.scentsafe.android.model.*
import kotlinx.coroutines.*

class RideHistoryManager(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _currentRide = MutableLiveData<RideSession?>(null)
    val currentRide: LiveData<RideSession?> = _currentRide

    private val _rideHistory = MutableLiveData<List<RideSession>>(emptyList())
    val rideHistory: LiveData<List<RideSession>> = _rideHistory

    private val _totalBehaviorPoints = MutableLiveData(0)
    val totalBehaviorPoints: LiveData<Int> = _totalBehaviorPoints

    private var normalTrackingStart: Long? = null
    private var lastKnownState = DrowsinessState.NORMAL

    init {
        loadRides()
    }

    fun startRide(currentScore: Int) {
        if (_currentRide.value != null) return
        val ride = RideSession(startScore = currentScore)
        _currentRide.postValue(ride)
        normalTrackingStart = System.currentTimeMillis()
        lastKnownState = DrowsinessState.NORMAL
    }

    fun endRide(currentScore: Int) {
        val ride = _currentRide.value ?: return
        val now = System.currentTimeMillis()

        ride.endTime = now
        ride.endScore = currentScore

        if (lastKnownState == DrowsinessState.NORMAL) {
            normalTrackingStart?.let { start ->
                ride.normalDuration += (now - start) / 1000.0
            }
        }

        val current = _rideHistory.value?.toMutableList() ?: mutableListOf()
        current.add(0, ride)
        if (current.size > 200) {
            while (current.size > 200) current.removeLast()
        }

        _rideHistory.postValue(current)
        _totalBehaviorPoints.postValue(current.sumOf { it.behaviorPoints })

        scope.launch {
            val entity = rideToEntity(ride)
            db.rideDao().insertRide(entity)
            db.rideDao().trimOldRides()
        }

        _currentRide.postValue(null)
        normalTrackingStart = null
    }

    fun recordStateChange(newState: DrowsinessState, score: Int) {
        val ride = _currentRide.value ?: return
        val now = System.currentTimeMillis()

        if (lastKnownState == DrowsinessState.NORMAL) {
            normalTrackingStart?.let { start ->
                ride.normalDuration += (now - start) / 1000.0
            }
        }

        when (newState) {
            DrowsinessState.WARNING -> {
                ride.warningCount++
                ride.events.add(AlertnessEvent(
                    timestamp = now,
                    eventType = AlertnessEventType.WARNING,
                    scoreDelta = -3,
                    scoreAfter = score
                ))
            }
            DrowsinessState.DANGER -> {
                ride.dangerCount++
                ride.events.add(AlertnessEvent(
                    timestamp = now,
                    eventType = AlertnessEventType.DANGER,
                    scoreDelta = -10,
                    scoreAfter = score
                ))
            }
            DrowsinessState.NORMAL -> {}
        }

        normalTrackingStart = if (newState == DrowsinessState.NORMAL) now else null
        lastKnownState = newState
        _currentRide.postValue(ride)
    }

    val perfectRideCount: Int
        get() = _rideHistory.value?.count { it.isPerfectRide } ?: 0

    val recentRides: List<RideSession>
        get() = _rideHistory.value?.take(20) ?: emptyList()

    val averageScore: Int
        get() {
            val rides = _rideHistory.value ?: return 100
            if (rides.isEmpty()) return 100
            return rides.sumOf { it.endScore } / rides.size
        }

    private fun loadRides() {
        scope.launch {
            val entities = db.rideDao().getAllRidesSync()
            val rides = entities.map { entityToRide(it) }
            withContext(Dispatchers.Main) {
                _rideHistory.value = rides
                _totalBehaviorPoints.value = rides.sumOf { it.behaviorPoints }
            }
        }
    }

    private fun rideToEntity(ride: RideSession): RideEntity {
        return RideEntity(
            id = ride.id,
            startTime = ride.startTime,
            endTime = ride.endTime,
            warningCount = ride.warningCount,
            dangerCount = ride.dangerCount,
            normalDuration = ride.normalDuration,
            startScore = ride.startScore,
            endScore = ride.endScore,
            events = gson.toJson(ride.events)
        )
    }

    private fun entityToRide(entity: RideEntity): RideSession {
        val eventsType = object : TypeToken<List<AlertnessEvent>>() {}.type
        val events: List<AlertnessEvent> = try {
            gson.fromJson(entity.events, eventsType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        return RideSession(
            id = entity.id,
            startTime = entity.startTime,
            endTime = entity.endTime,
            warningCount = entity.warningCount,
            dangerCount = entity.dangerCount,
            normalDuration = entity.normalDuration,
            startScore = entity.startScore,
            endScore = entity.endScore,
            events = events.toMutableList()
        )
    }
}
