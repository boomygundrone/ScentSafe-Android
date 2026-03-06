package com.scentsafe.android.model

import java.util.UUID

enum class CharacterType(val raw: String, val displayName: String, val displayNameZh: String) {
    BATTERY_BUDDY("battery", "Battery Buddy", "電池夥伴"),
    SLEEPY_CAT("cat", "Sleepy Cat", "瞌睡貓"),
    COFFEE_BUDDY("coffee", "Coffee Buddy", "咖啡夥伴"),
    OWL_BUDDY("owl", "Night Owl", "夜貓頭鷹"),
    PILLOW_PAL("pillow", "Pillow Pal", "枕頭夥伴"),
    FUEL_GAUGE("fuel", "Fuel Gauge", "油量表");

    companion object {
        fun fromRaw(raw: String): CharacterType =
            entries.find { it.raw == raw } ?: COFFEE_BUDDY
    }
}

enum class AlertnessLevel(val value: Int) {
    ENERGIZED(4),
    CONTENT(3),
    TIRED(2),
    DRAINED(1),
    EXHAUSTED(0);

    companion object {
        fun from(score: Int): AlertnessLevel = when (score) {
            in 80..100 -> ENERGIZED
            in 50..79 -> CONTENT
            in 30..49 -> TIRED
            in 20..29 -> DRAINED
            else -> EXHAUSTED
        }
    }
}

data class AlertnessEvent(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val eventType: AlertnessEventType,
    val scoreDelta: Int,
    val scoreAfter: Int
)

enum class AlertnessEventType(val raw: String) {
    WARNING("warning"),
    DANGER("danger"),
    REST_RECOVERY("restRecovery"),
    SLEEP_REPLENISH("sleepReplenish");

    companion object {
        fun fromRaw(raw: String): AlertnessEventType =
            entries.find { it.raw == raw } ?: WARNING
    }
}

enum class SleepDuration(
    val label: String,
    val labelZh: String,
    val replenishScore: Int,
    val icon: String
) {
    LESS_THAN_4("<4h", "少於4小時", 25, "bedtime"),
    FOUR_TO_SIX("4-6h", "4-6小時", 50, "nightlight"),
    SIX_TO_EIGHT("6-8h", "6-8小時", 75, "dark_mode"),
    EIGHT_PLUS("8h+", "8小時以上", 100, "wb_sunny");
}

data class RideSession(
    val id: String = UUID.randomUUID().toString(),
    val startTime: Long = System.currentTimeMillis(),
    var endTime: Long? = null,
    var warningCount: Int = 0,
    var dangerCount: Int = 0,
    var normalDuration: Double = 0.0,
    var startScore: Int = 100,
    var endScore: Int = 100,
    var events: MutableList<AlertnessEvent> = mutableListOf()
) {
    val isPerfectRide: Boolean
        get() = warningCount == 0 && dangerCount == 0

    val duration: Double
        get() {
            val end = endTime ?: System.currentTimeMillis()
            return (end - startTime) / 1000.0
        }

    val normalPercentage: Double
        get() {
            val dur = duration
            if (dur <= 0) return 100.0
            return (normalDuration / dur * 100).coerceAtMost(100.0)
        }

    val behaviorPoints: Int
        get() = when {
            isPerfectRide -> 10
            dangerCount == 0 -> 5
            else -> 0
        }
}

data class DrivingInsight(
    val id: String = UUID.randomUUID().toString(),
    val icon: String,
    val title: String,
    val titleZh: String,
    val description: String,
    val descriptionZh: String,
    val category: InsightCategory
)

enum class InsightCategory(val raw: String) {
    TIME_PATTERN("timePattern"),
    DURATION_PATTERN("durationPattern"),
    STREAK("streak"),
    TREND("trend"),
    TIP("tip");
}
