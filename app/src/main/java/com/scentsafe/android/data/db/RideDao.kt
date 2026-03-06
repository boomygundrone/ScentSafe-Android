package com.scentsafe.android.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long?,
    val warningCount: Int,
    val dangerCount: Int,
    val normalDuration: Double,
    val startScore: Int,
    val endScore: Int,
    val events: String
)

@Entity(tableName = "alertness_events")
data class AlertnessEventEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val eventType: String,
    val scoreDelta: Int,
    val scoreAfter: Int
)

@Entity(tableName = "score_state")
data class ScoreStateEntity(
    @PrimaryKey val id: Int = 0,
    val score: Int,
    val behaviorScore: Int,
    val lastRestStart: Long?,
    val lastUpdated: Long
)

@Dao
interface RideDao {
    @Query("SELECT * FROM rides ORDER BY startTime DESC")
    fun getAllRides(): Flow<List<RideEntity>>

    @Query("SELECT * FROM rides ORDER BY startTime DESC")
    suspend fun getAllRidesSync(): List<RideEntity>

    @Query("SELECT * FROM rides ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecentRides(limit: Int = 20): List<RideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideEntity)

    @Query("DELETE FROM rides WHERE id NOT IN (SELECT id FROM rides ORDER BY startTime DESC LIMIT 200)")
    suspend fun trimOldRides()
}

@Dao
interface AlertnessEventDao {
    @Query("SELECT * FROM alertness_events ORDER BY timestamp DESC")
    suspend fun getAllEvents(): List<AlertnessEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: AlertnessEventEntity)

    @Query("DELETE FROM alertness_events WHERE id NOT IN (SELECT id FROM alertness_events ORDER BY timestamp DESC LIMIT 5000)")
    suspend fun trimOldEvents()
}

@Dao
interface ScoreStateDao {
    @Query("SELECT * FROM score_state WHERE id = 0")
    suspend fun getScoreState(): ScoreStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveScoreState(state: ScoreStateEntity)
}
