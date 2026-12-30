package se.nhllive.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object SwedishTime {
    val ZONE: ZoneId = ZoneId.of("Europe/Stockholm")
    private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale("sv", "SE"))
    private val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale("sv", "SE"))
    private val DATE_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale("sv", "SE"))

    fun formatClock(utcIso: String?): String {
        if (utcIso.isNullOrBlank()) return "–"
        return try {
            Instant.parse(utcIso).atZone(ZONE).format(TIME)
        } catch (_: Exception) {
            "–"
        }
    }

    fun formatGameDay(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "–"
        return try {
            LocalDate.parse(isoDate).format(DATE).replaceFirstChar { it.titlecase(Locale("sv", "SE")) }
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "–"
        return try {
            LocalDate.parse(isoDate).format(DATE_SHORT)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun plusDays(isoDate: String, days: Long): String {
        return LocalDate.parse(isoDate).plusDays(days).toString()
    }

    fun todayInSweden(): String = LocalDate.now(ZONE).toString()
}
