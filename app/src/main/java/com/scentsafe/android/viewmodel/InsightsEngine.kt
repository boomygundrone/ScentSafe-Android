package com.scentsafe.android.viewmodel

import com.scentsafe.android.model.*
import java.util.Calendar
import kotlin.math.abs

object InsightsEngine {

    fun generateInsights(rides: List<RideSession>): List<DrivingInsight> {
        if (rides.size < 3) {
            return listOf(notEnoughDataInsight(3, rides.size))
        }

        val insights = mutableListOf<DrivingInsight>()

        sleepyTimeInsight(rides)?.let { insights.add(it) }
        durationPatternInsight(rides)?.let { insights.add(it) }
        postLunchInsight(rides)?.let { insights.add(it) }
        streakInsight(rides)?.let { insights.add(it) }
        trendInsight(rides)?.let { insights.add(it) }
        weeklyPatternInsight(rides)?.let { insights.add(it) }

        return insights
    }

    private fun sleepyTimeInsight(rides: List<RideSession>): DrivingInsight? {
        val hourBuckets = mutableMapOf<Int, Int>()
        for (ride in rides) {
            for (event in ride.events) {
                if (event.eventType == AlertnessEventType.WARNING || event.eventType == AlertnessEventType.DANGER) {
                    val cal = Calendar.getInstance().apply { timeInMillis = event.timestamp }
                    val hour = cal.get(Calendar.HOUR_OF_DAY)
                    hourBuckets[hour] = (hourBuckets[hour] ?: 0) + 1
                }
            }
        }

        val peak = hourBuckets.maxByOrNull { it.value } ?: return null
        if (peak.value < 2) return null

        val hourStr = "%d:00".format(peak.key)
        val nextHour = "%d:00".format((peak.key + 1) % 24)

        return DrivingInsight(
            icon = "bedtime",
            title = "Sleepiest Hour",
            titleZh = "最嗜睡時段",
            description = "You tend to get drowsy around $hourStr-$nextHour. Plan breaks during this window.",
            descriptionZh = "你通常在 $hourStr-$nextHour 左右感到困倦。建議在此時段安排休息。",
            category = InsightCategory.TIME_PATTERN
        )
    }

    private fun durationPatternInsight(rides: List<RideSession>): DrivingInsight? {
        val ridesWithWarnings = rides.filter { it.events.isNotEmpty() }
        if (ridesWithWarnings.size < 2) return null

        val durations = ridesWithWarnings.mapNotNull { ride ->
            ride.events.firstOrNull()?.let { event ->
                val d = (event.timestamp - ride.startTime) / 1000.0
                if (d > 0) d else null
            }
        }

        if (durations.isEmpty()) return null
        val avgSeconds = durations.average()
        val minutes = (avgSeconds / 60).toInt()
        if (minutes < 10) return null

        val hours = minutes / 60
        val mins = minutes % 60
        val timeStr = if (hours > 0) "${hours}h ${mins}m" else "$mins min"

        return DrivingInsight(
            icon = "timer",
            title = "Fatigue Onset",
            titleZh = "疲勞出現時間",
            description = "Drowsiness signs typically appear after $timeStr of driving. Take a break before then.",
            descriptionZh = "疲勞跡象通常在駕駛 $timeStr 後出現。建議提前休息。",
            category = InsightCategory.DURATION_PATTERN
        )
    }

    private fun postLunchInsight(rides: List<RideSession>): DrivingInsight? {
        var lunchEvents = 0
        var totalEvents = 0

        for (ride in rides) {
            for (event in ride.events) {
                if (event.eventType == AlertnessEventType.WARNING || event.eventType == AlertnessEventType.DANGER) {
                    totalEvents++
                    val cal = Calendar.getInstance().apply { timeInMillis = event.timestamp }
                    val hour = cal.get(Calendar.HOUR_OF_DAY)
                    if (hour in 13..14) lunchEvents++
                }
            }
        }

        if (totalEvents < 4) return null
        if (lunchEvents.toDouble() / totalEvents <= 0.25) return null

        return DrivingInsight(
            icon = "restaurant",
            title = "Post-Lunch Dip",
            titleZh = "午後低迷",
            description = "A large portion of your drowsiness events occur between 1-3 PM. Consider a short rest after lunch.",
            descriptionZh = "你的大部分疲勞事件發生在下午 1-3 點之間。建議午餐後短暫休息。",
            category = InsightCategory.TIME_PATTERN
        )
    }

    private fun streakInsight(rides: List<RideSession>): DrivingInsight? {
        var streak = 0
        for (ride in rides) {
            if (ride.isPerfectRide) streak++ else break
        }
        if (streak < 2) return null

        return DrivingInsight(
            icon = "local_fire_department",
            title = "$streak Perfect Rides",
            titleZh = "${streak} 次完美駕駛",
            description = "You've had $streak rides in a row with no alerts. Keep up the great driving!",
            descriptionZh = "你已連續 $streak 次無警報駕駛。繼續保持！",
            category = InsightCategory.STREAK
        )
    }

    private fun trendInsight(rides: List<RideSession>): DrivingInsight? {
        if (rides.size < 6) return null

        val recent = rides.take(3)
        val older = rides.drop(3).take(3)

        val recentAvg = recent.sumOf { it.endScore } / recent.size.coerceAtLeast(1)
        val olderAvg = older.sumOf { it.endScore } / older.size.coerceAtLeast(1)
        val diff = recentAvg - olderAvg

        if (abs(diff) < 5) return null

        return if (diff > 0) {
            DrivingInsight(
                icon = "trending_up",
                title = "Improving",
                titleZh = "持續進步",
                description = "Your recent alertness scores are $diff points higher than before. Nice improvement!",
                descriptionZh = "你最近的警覺分數比之前高了 $diff 分。不錯的進步！",
                category = InsightCategory.TREND
            )
        } else {
            DrivingInsight(
                icon = "trending_down",
                title = "Declining",
                titleZh = "有所下降",
                description = "Your recent alertness scores dropped by ${abs(diff)} points. Consider getting more rest.",
                descriptionZh = "你最近的警覺分數下降了 ${abs(diff)} 分。建議多休息。",
                category = InsightCategory.TREND
            )
        }
    }

    private fun weeklyPatternInsight(rides: List<RideSession>): DrivingInsight? {
        if (rides.size < 5) return null

        val weekdayScores = mutableListOf<Int>()
        val weekendScores = mutableListOf<Int>()

        for (ride in rides) {
            val cal = Calendar.getInstance().apply { timeInMillis = ride.startTime }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                weekendScores.add(ride.endScore)
            } else {
                weekdayScores.add(ride.endScore)
            }
        }

        if (weekdayScores.isEmpty() || weekendScores.isEmpty()) return null

        val weekdayAvg = weekdayScores.average().toInt()
        val weekendAvg = weekendScores.average().toInt()
        val diff = weekdayAvg - weekendAvg

        if (abs(diff) < 8) return null

        return if (diff > 0) {
            DrivingInsight(
                icon = "calendar_today",
                title = "Weekend Fatigue",
                titleZh = "週末疲勞",
                description = "Your weekend alertness is ${abs(diff)} points lower than weekdays. Weekend drives may need extra caution.",
                descriptionZh = "你週末的警覺分數比平日低 ${abs(diff)} 分。週末駕駛需要格外注意。",
                category = InsightCategory.TIME_PATTERN
            )
        } else {
            DrivingInsight(
                icon = "calendar_today",
                title = "Weekday Fatigue",
                titleZh = "平日疲勞",
                description = "Your weekday alertness is ${abs(diff)} points lower than weekends. Work-week fatigue may be building up.",
                descriptionZh = "你平日的警覺分數比週末低 ${abs(diff)} 分。工作日疲勞可能正在累積。",
                category = InsightCategory.TIME_PATTERN
            )
        }
    }

    private fun notEnoughDataInsight(needed: Int, current: Int): DrivingInsight {
        return DrivingInsight(
            icon = "bar_chart",
            title = "Building Your Profile",
            titleZh = "建立你的資料",
            description = "Complete ${needed - current} more rides to unlock personalized insights about your driving patterns.",
            descriptionZh = "再完成 ${needed - current} 次駕駛即可解鎖個人化的駕駛習慣分析。",
            category = InsightCategory.TIP
        )
    }
}
