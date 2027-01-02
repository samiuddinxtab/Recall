package com.example.domain.modes

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Pure-Kotlin java.time date, business-day, DST-safe interval, and offline time-zone planner solvers.
 */
object DateTimeSolvers {

    data class DateIntervalResult(
        val isNegative: Boolean,
        val years: Int,
        val months: Int,
        val days: Int,
        val totalDays: Long,
        val totalWeeks: Long,
        val remainingDaysAfterWeeks: Long,
        val businessDays: Long,
        val weekendDays: Long,
        val includesDstTransition: Boolean
    )

    data class WorldCity(
        val id: String,
        val city: String,
        val region: String,
        val zoneId: String
    )

    enum class DayPhase {
        NIGHT,
        DAWN,
        DAY,
        DUSK
    }

    data class CityClockRow(
        val city: WorldCity,
        val zonedDateTime: ZonedDateTime,
        val formattedTime: String,
        val formattedDate: String,
        val utcOffsetLabel: String,
        val diffFromHomeMinutes: Int,
        val dayDelta: Int,
        val phase: DayPhase,
        val minuteOfDay: Int
    )

    val worldCities: List<WorldCity> = listOf(
        WorldCity("local", "New York", "US East", "America/New_York"),
        WorldCity("sfo", "San Francisco", "US West", "America/Los_Angeles"),
        WorldCity("lon", "London", "UK", "Europe/London"),
        WorldCity("ber", "Berlin", "Europe", "Europe/Berlin"),
        WorldCity("dxb", "Dubai", "Gulf", "Asia/Dubai"),
        WorldCity("bom", "Mumbai", "India", "Asia/Kolkata"),
        WorldCity("sgp", "Singapore", "SE Asia", "Asia/Singapore"),
        WorldCity("tyo", "Tokyo", "Japan", "Asia/Tokyo"),
        WorldCity("syd", "Sydney", "Australia", "Australia/Sydney")
    )

    fun weekendDaysFor(pattern: WeekendPattern): Set<DayOfWeek> = when (pattern) {
        WeekendPattern.SAT_SUN -> setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        WeekendPattern.FRI_SAT -> setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
        WeekendPattern.SUN_ONLY -> setOf(DayOfWeek.SUNDAY)
    }

    /**
     * Exact calendar & business-day interval using java.time (no naive 86,400,000 ms division).
     */
    fun calculateInterval(
        start: LocalDate,
        end: LocalDate,
        inclusiveEnd: Boolean = false,
        weekendPattern: WeekendPattern = WeekendPattern.SAT_SUN,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DateIntervalResult {
        val negative = end.isBefore(start)
        val first = if (negative) end else start
        val rawLast = if (negative) start else end
        val effectiveLast = if (inclusiveEnd) rawLast.plusDays(1) else rawLast

        val period = Period.between(first, effectiveLast)
        val totalDays = ChronoUnit.DAYS.between(first, effectiveLast)
        val weekends = weekendDaysFor(weekendPattern)

        var business = 0L
        var weekend = 0L
        if (totalDays <= 40_000L) {
            var cursor = first
            while (cursor.isBefore(effectiveLast)) {
                if (cursor.dayOfWeek in weekends) weekend++ else business++
                cursor = cursor.plusDays(1)
            }
        } else {
            // Fast exact O(1) calculation for century-scale spans
            val fullWeeks = totalDays / 7L
            val rem = (totalDays % 7L).toInt()
            weekend = fullWeeks * weekends.size
            business = fullWeeks * (7 - weekends.size)
            var cursor = first.plusDays(fullWeeks * 7L)
            repeat(rem) {
                if (cursor.dayOfWeek in weekends) weekend++ else business++
                cursor = cursor.plusDays(1)
            }
        }

        // Detect DST shift across the calendar span in the active ZoneId
        val startZdt = first.atStartOfDay(zoneId)
        val endZdt = effectiveLast.atStartOfDay(zoneId)
        val dstShift = startZdt.offset != endZdt.offset

        return DateIntervalResult(
            isNegative = negative,
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            remainingDaysAfterWeeks = totalDays % 7L,
            businessDays = business,
            weekendDays = weekend,
            includesDstTransition = dstShift
        )
    }

    /**
     * Adds or subtracts calendar units (with java.time month-end clamping) or business days.
     */
    fun addOrSubtract(
        baseDate: LocalDate,
        amount: Int,
        unit: DateAddUnit,
        subtract: Boolean,
        weekendPattern: WeekendPattern = WeekendPattern.SAT_SUN
    ): LocalDate {
        val signed = if (subtract) -amount.toLong() else amount.toLong()
        if (signed == 0L) return baseDate
        return when (unit) {
            DateAddUnit.DAYS -> baseDate.plusDays(signed)
            DateAddUnit.WEEKS -> baseDate.plusWeeks(signed)
            DateAddUnit.MONTHS -> baseDate.plusMonths(signed)
            DateAddUnit.YEARS -> baseDate.plusYears(signed)
            DateAddUnit.BUSINESS_DAYS -> {
                val weekends = weekendDaysFor(weekendPattern)
                val step = if (signed > 0) 1L else -1L
                var remaining = abs(signed).coerceAtMost(50_000L)
                var cursor = baseDate
                while (remaining > 0) {
                    cursor = cursor.plusDays(step)
                    if (cursor.dayOfWeek !in weekends) remaining--
                }
                cursor
            }
        }
    }

    /**
     * Builds DST-accurate world clocks relative to [homeZone] shifted by [offsetMinutes].
     */
    fun buildCityClocks(
        referenceInstant: Instant,
        homeZone: ZoneId,
        offsetMinutes: Int,
        cities: List<WorldCity> = worldCities,
        use24Hour: Boolean = false
    ): List<CityClockRow> {
        val shiftedInstant = referenceInstant.plusSeconds(offsetMinutes.toLong() * 60L)
        val homeZdt = shiftedInstant.atZone(homeZone)
        val homeOffsetSec = homeZdt.offset.totalSeconds
        val homeDate = homeZdt.toLocalDate()
        val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a")
        val dateFmt = DateTimeFormatter.ofPattern("EEE, MMM d")

        return cities.map { city ->
            val zId = ZoneId.of(city.zoneId)
            val zdt = shiftedInstant.atZone(zId)
            val offsetSec = zdt.offset.totalSeconds
            val totalOffsetMin = offsetSec / 60
            val sign = if (totalOffsetMin >= 0) "+" else "−"
            val absMin = abs(totalOffsetMin)
            val oh = absMin / 60
            val om = absMin % 60
            val offsetLabel = if (om == 0) "UTC$sign$oh" else "UTC$sign$oh:${om.toString().padStart(2, '0')}"
            val diffMin = (offsetSec - homeOffsetSec) / 60
            val dayDelta = ChronoUnit.DAYS.between(homeDate, zdt.toLocalDate()).toInt()
            val hour = zdt.hour
            val phase = when (hour) {
                in 6..7 -> DayPhase.DAWN
                in 8..17 -> DayPhase.DAY
                in 18..19 -> DayPhase.DUSK
                else -> DayPhase.NIGHT
            }
            CityClockRow(
                city = city,
                zonedDateTime = zdt,
                formattedTime = zdt.format(timeFmt),
                formattedDate = zdt.format(dateFmt),
                utcOffsetLabel = offsetLabel,
                diffFromHomeMinutes = diffMin,
                dayDelta = dayDelta,
                phase = phase,
                minuteOfDay = hour * 60 + zdt.minute
            )
        }
    }

    /** Returns exact duration hours between two zoned date-times (correctly yields 23h/25h on DST days). */
    fun exactHoursBetween(start: ZonedDateTime, end: ZonedDateTime): Double =
        Duration.between(start, end).toMinutes() / 60.0

    fun midnightInstantFor(date: LocalDate, zone: ZoneId): Instant =
        ZonedDateTime.of(date, LocalTime.NOON, zone).toInstant()
}
