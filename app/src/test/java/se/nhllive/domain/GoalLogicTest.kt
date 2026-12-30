package se.nhllive.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GoalLogicTest {
    @Test
    fun evenStrengthGoal() {
        val result = classifyGoal("ev", "none", "REG")
        assertThat(result.kinds).containsExactly(GoalKind.EVEN_STRENGTH)
        assertThat(result.primary.shortLabel()).isEqualTo("ES")
        assertThat(result.primary.swedishLabel()).isEqualTo("Jämnt")
    }

    @Test
    fun powerPlayAndEmptyNet() {
        val result = classifyGoal("pp", "empty-net", "REG")
        assertThat(result.kinds).containsExactly(GoalKind.POWER_PLAY, GoalKind.EMPTY_NET).inOrder()
    }

    @Test
    fun shorthandedGoal() {
        val result = classifyGoal("sh", "none", "REG")
        assertThat(result.primary).isEqualTo(GoalKind.SHORTHANDED)
        assertThat(result.primary.swedishLabel()).isEqualTo("Boxplay")
    }

    @Test
    fun penaltyShotGoal() {
        val result = classifyGoal("ev", "penalty-shot", "REG")
        assertThat(result.kinds).contains(GoalKind.PENALTY_SHOT)
        assertThat(result.kinds).doesNotContain(GoalKind.EVEN_STRENGTH)
    }

    @Test
    fun shootoutOverridesStrength() {
        val result = classifyGoal("ev", "none", "SO")
        assertThat(result.kinds).containsExactly(GoalKind.SHOOTOUT)
    }

    @Test
    fun scoreAfterGoalUsesEnDash() {
        assertThat(scoreAfterGoal(2, 1)).isEqualTo("2–1")
        assertThat(scoreAfterGoal(null, 3)).isEqualTo("0–3")
    }

    @Test
    fun situationCodeDetectsPowerPlay() {
        // away 5, home 4 => home shorthanded, away powerplay if away scores
        assertThat(strengthFromSituation("1541", scoringTeamIsHome = false)).isEqualTo("pp")
        assertThat(strengthFromSituation("1541", scoringTeamIsHome = true)).isEqualTo("sh")
        assertThat(strengthFromSituation("1551", scoringTeamIsHome = true)).isEqualTo("ev")
    }
}
