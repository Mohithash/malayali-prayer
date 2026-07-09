package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.PrayerName
import java.time.LocalDate

data class PrayerLogDay(
    val date: LocalDate,
    val completed: Set<PrayerName>,
    val completedCount: Int,
    val totalCount: Int
)

data class PrayerLogSummary(
    val days: Int,
    val completedCount: Int,
    val possibleCount: Int
) {
    val ratio: Float
        get() = if (possibleCount == 0) 0f else completedCount / possibleCount.toFloat()
}

object PrayerProgress {
    val trackablePrayers: List<PrayerName> = PrayerName.entries.filter { it != PrayerName.SUNRISE }

    fun key(date: LocalDate): String = date.toString()

    fun toggle(completed: Set<PrayerName>, prayer: PrayerName): Set<PrayerName> {
        if (prayer !in trackablePrayers) return completed
        return if (prayer in completed) completed - prayer else completed + prayer
    }

    fun ratio(completed: Set<PrayerName>): Float {
        if (trackablePrayers.isEmpty()) return 0f
        return completed.count { it in trackablePrayers } / trackablePrayers.size.toFloat()
    }

    fun daysEndingOn(
        completedByDate: Map<String, Set<PrayerName>>,
        endDate: LocalDate,
        days: Int
    ): List<PrayerLogDay> {
        return (0 until days.coerceAtLeast(0)).map { offset ->
            val date = endDate.minusDays(offset.toLong())
            val completed = completedByDate[key(date)].orEmpty().filter { it in trackablePrayers }.toSet()
            PrayerLogDay(
                date = date,
                completed = completed,
                completedCount = completed.size,
                totalCount = trackablePrayers.size
            )
        }
    }

    fun summary(
        completedByDate: Map<String, Set<PrayerName>>,
        endDate: LocalDate,
        days: Int
    ): PrayerLogSummary {
        val rows = daysEndingOn(completedByDate, endDate, days)
        return PrayerLogSummary(
            days = rows.size,
            completedCount = rows.sumOf { it.completedCount },
            possibleCount = rows.sumOf { it.totalCount }
        )
    }
}
