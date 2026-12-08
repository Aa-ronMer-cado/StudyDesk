package com.studydesk.android.reminders

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

internal val CampusTimeZone: ZoneId = ZoneId.of("Asia/Manila")

internal fun nextClassReminder(now: Instant, weekday: Int, startsAt: Int, lead: Int): Instant {
    val earliestStart = now.plusSeconds(lead * 60L).atZone(CampusTimeZone)
    val date = earliestStart.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.of(weekday)))
    val startTime = LocalTime.ofSecondOfDay(startsAt * 60L)
    val thisWeek = date.atTime(startTime).atZone(CampusTimeZone)
    val nextStart = if (thisWeek.isAfter(earliestStart)) thisWeek else thisWeek.plusWeeks(1)
    return nextStart.toInstant().minusSeconds(lead * 60L)
}

internal fun taskReminder(now: Instant, dueAt: Long?, completed: Boolean, lead: Int): Instant? =
    dueAt?.let(Instant::ofEpochMilli)?.takeIf { !completed && it.isAfter(now) }?.minusSeconds(lead * 60L)
