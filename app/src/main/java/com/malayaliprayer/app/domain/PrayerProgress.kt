package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.DailyPrayerTimes
import java.time.LocalDate

data class PrayerLogDay(
    val date: LocalDate,
    val completed: Set<PrayerName>,
    val missed: Set<PrayerName>,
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

data class PrayerDayState(
    val completed: Set<PrayerName>,
    val missed: Set<PrayerName>
)

object PrayerProgress {
    val trackablePrayers: List<PrayerName> = PrayerName.entries.filter { it != PrayerName.SUNRISE }

    fun key(date: LocalDate): String = date.toString()

    fun legacyKey(locationId: String, date: LocalDate): String = "$locationId-$date"

    fun toggle(completed: Set<PrayerName>, prayer: PrayerName): Set<PrayerName> {
        if (prayer !in trackablePrayers) return completed
        return if (prayer in completed) completed - prayer else completed + prayer
    }

    fun dayState(
        state: AppState,
        date: LocalDate,
        locationId: String = state.selectedLocationId
    ): PrayerDayState {
        val completed = completedOn(state.completedPrayers, date, locationId)
        val missed = missedOn(state.missedPrayers, date, locationId, completed)
        return PrayerDayState(completed = completed, missed = missed)
    }

    fun toggleCompleted(
        state: AppState,
        date: LocalDate,
        prayer: PrayerName,
        locationId: String = state.selectedLocationId
    ): AppState {
        val current = dayState(state, date, locationId)
        val nextCompleted = toggle(current.completed, prayer)
        val nextMissed = if (prayer in nextCompleted) current.missed - prayer else current.missed
        return writeDayState(state, date, locationId, PrayerDayState(nextCompleted, nextMissed))
    }

    fun markCompleted(
        state: AppState,
        date: LocalDate,
        prayer: PrayerName,
        locationId: String = state.selectedLocationId
    ): AppState {
        if (prayer !in trackablePrayers) return state
        val current = dayState(state, date, locationId)
        return writeDayState(
            state = state,
            date = date,
            locationId = locationId,
            next = PrayerDayState(
                completed = current.completed + prayer,
                missed = current.missed - prayer
            )
        )
    }

    fun ratio(completed: Set<PrayerName>): Float {
        if (trackablePrayers.isEmpty()) return 0f
        return completed.count { it in trackablePrayers } / trackablePrayers.size.toFloat()
    }

    fun missedAfter(
        daily: DailyPrayerTimes,
        now: java.time.ZonedDateTime,
        completed: Set<PrayerName>
    ): Set<PrayerName> = daily.prayers
        .filter { it.name in trackablePrayers && it.time.isBefore(now) && it.name !in completed }
        .map { it.name }
        .toSet()

    fun reconcileMissed(
        existing: Set<PrayerName>,
        daily: DailyPrayerTimes,
        now: java.time.ZonedDateTime,
        completed: Set<PrayerName>
    ): Set<PrayerName> = (existing + missedAfter(daily, now, completed)) - completed

    fun reconcileState(
        state: AppState,
        date: LocalDate,
        daily: DailyPrayerTimes,
        now: java.time.ZonedDateTime,
        locationId: String = state.selectedLocationId
    ): AppState {
        val current = dayState(state, date, locationId)
        val reconciled = reconcileMissed(current.missed, daily, now, current.completed)
        return if (reconciled == current.missed) {
            state
        } else {
            writeDayState(state, date, locationId, current.copy(missed = reconciled))
        }
    }

    fun daysEndingOn(
        completedByDate: Map<String, Set<PrayerName>>,
        endDate: LocalDate,
        days: Int,
        missedByDate: Map<String, Set<PrayerName>> = emptyMap(),
        legacyLocationId: String? = null
    ): List<PrayerLogDay> {
        return (0 until days.coerceAtLeast(0)).map { offset ->
            val date = endDate.minusDays(offset.toLong())
            val completed = completedOn(completedByDate, date, legacyLocationId)
            val missed = missedOn(missedByDate, date, legacyLocationId, completed)
            PrayerLogDay(
                date = date,
                completed = completed,
                missed = missed,
                completedCount = completed.size,
                totalCount = trackablePrayers.size
            )
        }
    }

    fun summary(
        completedByDate: Map<String, Set<PrayerName>>,
        endDate: LocalDate,
        days: Int,
        missedByDate: Map<String, Set<PrayerName>> = emptyMap(),
        legacyLocationId: String? = null
    ): PrayerLogSummary {
        val rows = daysEndingOn(completedByDate, endDate, days, missedByDate, legacyLocationId)
        return PrayerLogSummary(
            days = rows.size,
            completedCount = rows.sumOf { it.completedCount },
            possibleCount = rows.sumOf { it.totalCount }
        )
    }

    private fun completedOn(
        completedByDate: Map<String, Set<PrayerName>>,
        date: LocalDate,
        legacyLocationId: String?
    ): Set<PrayerName> {
        return readDaySet(completedByDate, date, legacyLocationId)
            .filter { it in trackablePrayers }
            .toSet()
    }

    private fun missedOn(
        missedByDate: Map<String, Set<PrayerName>>,
        date: LocalDate,
        legacyLocationId: String?,
        completed: Set<PrayerName>
    ): Set<PrayerName> {
        return readDaySet(missedByDate, date, legacyLocationId)
            .filter { it in trackablePrayers && it !in completed }
            .toSet()
    }

    private fun readDaySet(
        source: Map<String, Set<PrayerName>>,
        date: LocalDate,
        legacyLocationId: String?
    ): Set<PrayerName> {
        val canonical = source[key(date)].orEmpty()
        val legacy = legacyLocationId?.let { source[legacyKey(it, date)].orEmpty() }.orEmpty()
        return canonical + legacy
    }

    private fun writeDayState(
        state: AppState,
        date: LocalDate,
        locationId: String,
        next: PrayerDayState
    ): AppState {
        val canonical = key(date)
        val legacy = legacyKey(locationId, date)
        val completedMap = state.completedPrayers
            .minus(legacy)
            .let { map ->
                if (next.completed.isEmpty()) map.minus(canonical) else map + (canonical to next.completed)
            }
        val missedMap = state.missedPrayers
            .minus(legacy)
            .let { map ->
                if (next.missed.isEmpty()) map.minus(canonical) else map + (canonical to next.missed)
            }
        return state.copy(
            completedPrayers = completedMap,
            missedPrayers = missedMap
        )
    }
}
