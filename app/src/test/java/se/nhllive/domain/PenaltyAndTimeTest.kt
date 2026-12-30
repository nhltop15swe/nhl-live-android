package se.nhllive.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PenaltyAndTimeTest {
    @Test
    fun translatesKnownPenalties() {
        assertThat(PenaltyTranslations.translate("hooking")).isEqualTo("hooking")
        assertThat(PenaltyTranslations.translate("high-sticking")).isEqualTo("hög klubba")
        assertThat(PenaltyTranslations.translate("too-many-men-on-the-ice")).isEqualTo("för många spelare på isen")
    }

    @Test
    fun unknownPenaltyFallsBackToApiText() {
        assertThat(PenaltyTranslations.translate("mystery-infraction")).isEqualTo("mystery infraction")
    }

    @Test
    fun convertsUtcStartToSwedishTime() {
        // 21:00 UTC on 30 Dec 2026 is 22:00 in Stockholm (CET, UTC+1)
        assertThat(SwedishTime.formatClock("2026-12-30T21:00:00Z")).isEqualTo("22:00")
        // 02:30 UTC on 31 Dec is 03:30 Swedish time
        assertThat(SwedishTime.formatClock("2026-12-31T02:30:00Z")).isEqualTo("03:30")
    }

    @Test
    fun liveGamesSortAheadOfUpcomingAndFinal() {
        val live = sampleGame(1, "LIVE", "2026-12-30T23:00:00Z")
        val upcoming = sampleGame(2, "FUT", "2026-12-30T21:00:00Z")
        val done = sampleGame(3, "OFF", "2026-12-30T20:00:00Z")
        val sorted = sortGamesLiveFirst(listOf(upcoming, done, live))
        assertThat(sorted.map { it.id }).containsExactly(1L, 2L, 3L).inOrder()
    }

    @Test
    fun finalOvertimeBadge() {
        val status = statusForGame(
            gameState = "OFF",
            startTimeUtc = "2026-12-30T00:00:00Z",
            clock = null,
            periodDescriptor = se.nhllive.data.model.PeriodDescriptor(4, "OT"),
            period = 4,
            outcome = se.nhllive.data.model.GameOutcome("OT"),
        )
        assertThat(status.badgeLabel).isEqualTo("SLUT ÖT")
    }

    private fun sampleGame(id: Long, state: String, start: String) = se.nhllive.data.model.ScoreGame(
        id = id,
        startTimeUTC = start,
        gameState = state,
        awayTeam = se.nhllive.data.model.ScoreTeam(abbrev = "AAA"),
        homeTeam = se.nhllive.data.model.ScoreTeam(abbrev = "BBB"),
    )
}
