package se.nhllive.data

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import se.nhllive.data.model.LandingResponse
import se.nhllive.data.model.PlayByPlayResponse
import se.nhllive.data.model.ScoreboardResponse
import se.nhllive.domain.FeedKind
import se.nhllive.domain.GoalKind
import se.nhllive.domain.buildEventFeed
import se.nhllive.domain.classifyGoal
import se.nhllive.domain.scoreAfterGoal

class ApiParsingTest {
    @Test
    fun parsesScoreboardGoalsAndScoreAfter() {
        val json = read("score_sample.json")
        val board = NhlJson.decodeFromString<ScoreboardResponse>(json)
        assertThat(board.currentDate).isEqualTo("2026-12-29")
        val game = board.games.first()
        assertThat(game.awayTeam.abbrev).isEqualTo("CBJ")
        assertThat(game.goals).isNotEmpty()
        val first = game.goals.first()
        assertThat(first.strength).isEqualTo("ev")
        assertThat(scoreAfterGoal(first.awayScore, first.homeScore)).isEqualTo("1–0")
        val pp = game.goals.first { it.strength == "pp" }
        assertThat(classifyGoal(pp.strength, pp.goalModifier, pp.periodDescriptor?.periodType).primary)
            .isEqualTo(GoalKind.POWER_PLAY)
        assertThat(scoreAfterGoal(pp.awayScore, pp.homeScore)).isEqualTo("4–3")
    }

    @Test
    fun buildsEventFeedFromLandingAndPlayByPlay() {
        val landing = NhlJson.decodeFromString<LandingResponse>(read("landing_sample.json"))
        val pbp = NhlJson.decodeFromString<PlayByPlayResponse>(read("pbp_sample.json"))
        val groups = buildEventFeed(landing, pbp, swedishIds = setOf(8482660L), newestFirst = false)
        assertThat(groups).isNotEmpty()
        val goals = groups.flatMap { it.events }.filter { it.kind == FeedKind.GOAL }
        assertThat(goals).isNotEmpty()
        val first = goals.first()
        assertThat(first.playerName).contains("Johnson")
        assertThat(first.swedish).isTrue()
        assertThat(first.scoreAfter).isEqualTo("1–0")
        assertThat(first.assists).isNotEmpty()
        assertThat(first.seasonGoals).isEqualTo(14)
        val penalties = groups.flatMap { it.events }.filter { it.kind == FeedKind.PENALTY }
        assertThat(penalties).isNotEmpty()
        assertThat(penalties.first().penaltyReason).isNotEmpty()
        assertThat(penalties.first().penaltyMinutes).isGreaterThan(0)
    }

    @Test
    fun newestFirstReversesPeriods() {
        val landing = NhlJson.decodeFromString<LandingResponse>(read("landing_sample.json"))
        val pbp = NhlJson.decodeFromString<PlayByPlayResponse>(read("pbp_sample.json"))
        val newest = buildEventFeed(landing, pbp, emptySet(), newestFirst = true)
        val oldest = buildEventFeed(landing, pbp, emptySet(), newestFirst = false)
        assertThat(newest.first().periodNumber).isAtLeast(oldest.first().periodNumber)
    }

    private fun read(name: String): String {
        return checkNotNull(javaClass.classLoader?.getResource(name)) { "Saknar fixtur $name" }.readText()
    }
}
