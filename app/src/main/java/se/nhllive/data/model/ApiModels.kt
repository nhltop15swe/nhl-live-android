package se.nhllive.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

@Serializable
data class LocalizedText(
    val default: String? = null,
    val sv: String? = null,
) {
    fun text(): String = sv ?: default.orEmpty()
}

@Serializable
data class ScoreboardResponse(
    val prevDate: String? = null,
    val currentDate: String? = null,
    val nextDate: String? = null,
    val games: List<ScoreGame> = emptyList(),
)

@Serializable
data class ScoreGame(
    val id: Long,
    val season: Int? = null,
    val gameType: Int? = null,
    val gameDate: String? = null,
    val startTimeUTC: String? = null,
    val gameState: String? = null,
    val gameScheduleState: String? = null,
    val venue: LocalizedText? = null,
    val awayTeam: ScoreTeam,
    val homeTeam: ScoreTeam,
    val clock: GameClock? = null,
    val period: Int? = null,
    val periodDescriptor: PeriodDescriptor? = null,
    val gameOutcome: GameOutcome? = null,
    val goals: List<ScoreGoal> = emptyList(),
)

@Serializable
data class ScoreTeam(
    val id: Int? = null,
    val name: LocalizedText? = null,
    val commonName: LocalizedText? = null,
    val abbrev: String = "",
    val score: Int? = null,
    val sog: Int? = null,
    val logo: String? = null,
    val darkLogo: String? = null,
    val record: String? = null,
)

@Serializable
data class GameClock(
    val timeRemaining: String? = null,
    val secondsRemaining: Int? = null,
    val running: Boolean? = null,
    val inIntermission: Boolean? = null,
)

@Serializable
data class PeriodDescriptor(
    val number: Int? = null,
    val periodType: String? = null,
    val maxRegulationPeriods: Int? = null,
)

@Serializable
data class GameOutcome(
    val lastPeriodType: String? = null,
)

@Serializable
data class ScoreGoal(
    val period: Int? = null,
    val periodDescriptor: PeriodDescriptor? = null,
    val timeInPeriod: String? = null,
    val playerId: Long? = null,
    val name: LocalizedText? = null,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val goalModifier: String? = null,
    val assists: List<ScoreAssist> = emptyList(),
    val teamAbbrev: String? = null,
    val goalsToDate: Int? = null,
    val awayScore: Int? = null,
    val homeScore: Int? = null,
    val strength: String? = null,
)

@Serializable
data class ScoreAssist(
    val playerId: Long? = null,
    val name: LocalizedText? = null,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val assistsToDate: Int? = null,
)

@Serializable
data class LandingResponse(
    val id: Long,
    val season: Int? = null,
    val gameType: Int? = null,
    val gameDate: String? = null,
    val startTimeUTC: String? = null,
    val gameState: String? = null,
    val awayTeam: ScoreTeam,
    val homeTeam: ScoreTeam,
    val clock: GameClock? = null,
    val periodDescriptor: PeriodDescriptor? = null,
    val summary: LandingSummary? = null,
)

@Serializable
data class LandingSummary(
    val scoring: List<ScoringPeriod> = emptyList(),
    val penalties: List<PenaltyPeriod> = emptyList(),
    val shootout: ShootoutSummary? = null,
    val threeStars: List<ThreeStar> = emptyList(),
)

@Serializable
data class ScoringPeriod(
    val periodDescriptor: PeriodDescriptor? = null,
    val goals: List<LandingGoal> = emptyList(),
)

@Serializable
data class LandingGoal(
    val eventId: Int? = null,
    val strength: String? = null,
    val playerId: Long? = null,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val name: LocalizedText? = null,
    val teamAbbrev: LocalizedText? = null,
    val goalsToDate: Int? = null,
    val awayScore: Int? = null,
    val homeScore: Int? = null,
    val timeInPeriod: String? = null,
    val shotType: String? = null,
    val goalModifier: String? = null,
    val assists: List<LandingAssist> = emptyList(),
    val situationCode: String? = null,
)

@Serializable
data class LandingAssist(
    val playerId: Long? = null,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val name: LocalizedText? = null,
    val assistsToDate: Int? = null,
)

@Serializable
data class PenaltyPeriod(
    val periodDescriptor: PeriodDescriptor? = null,
    val penalties: List<LandingPenalty> = emptyList(),
)

@Serializable
data class LandingPenalty(
    val timeInPeriod: String? = null,
    val type: String? = null,
    val duration: Int? = null,
    val committedByPlayer: PenaltyPlayer? = null,
    val teamAbbrev: LocalizedText? = null,
    val drawnBy: PenaltyPlayer? = null,
    val descKey: String? = null,
)

@Serializable
data class PenaltyPlayer(
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val sweaterNumber: Int? = null,
)

@Serializable
data class ShootoutSummary(
    val liveScore: ShootoutScore? = null,
    val events: List<ShootoutEvent> = emptyList(),
)

@Serializable
data class ShootoutScore(
    val home: Int? = null,
    val away: Int? = null,
)

@Serializable
data class ShootoutEvent(
    val sequence: Int? = null,
    val playerId: Long? = null,
    val teamAbbrev: LocalizedText? = null,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val result: String? = null,
    val gameWinner: Boolean? = null,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
)

@Serializable
data class ThreeStar(
    val star: Int? = null,
    val playerId: Long? = null,
    val teamAbbrev: String? = null,
    val name: LocalizedText? = null,
)

@Serializable
data class BoxscoreResponse(
    val id: Long,
    val gameState: String? = null,
    val awayTeam: ScoreTeam,
    val homeTeam: ScoreTeam,
    val playerByGameStats: PlayerByGameStats? = null,
    val clock: GameClock? = null,
    val periodDescriptor: PeriodDescriptor? = null,
)

@Serializable
data class PlayerByGameStats(
    val awayTeam: TeamPlayerStats? = null,
    val homeTeam: TeamPlayerStats? = null,
)

@Serializable
data class TeamPlayerStats(
    val forwards: List<SkaterGameStats> = emptyList(),
    val defense: List<SkaterGameStats> = emptyList(),
    val goalies: List<GoalieGameStats> = emptyList(),
)

@Serializable
data class SkaterGameStats(
    val playerId: Long,
    val sweaterNumber: Int? = null,
    val name: LocalizedText? = null,
    val position: String? = null,
    val goals: Int? = null,
    val assists: Int? = null,
    val points: Int? = null,
    val plusMinus: Int? = null,
    val pim: Int? = null,
    val hits: Int? = null,
    val sog: Int? = null,
    val faceoffWinningPctg: Double? = null,
    val toi: String? = null,
    val blockedShots: Int? = null,
    val giveaways: Int? = null,
    val takeaways: Int? = null,
)

@Serializable
data class GoalieGameStats(
    val playerId: Long,
    val sweaterNumber: Int? = null,
    val name: LocalizedText? = null,
    val position: String? = null,
    val goalsAgainst: Int? = null,
    val toi: String? = null,
    val starter: Boolean? = null,
    val shotsAgainst: Int? = null,
    val saves: Int? = null,
    val savePctg: Double? = null,
    val saveShotsAgainst: String? = null,
    val decision: String? = null,
)

@Serializable
data class PlayByPlayResponse(
    val id: Long,
    val gameState: String? = null,
    val awayTeam: ScoreTeam? = null,
    val homeTeam: ScoreTeam? = null,
    val rosterSpots: List<RosterSpot> = emptyList(),
    val plays: List<PlayEvent> = emptyList(),
    val clock: GameClock? = null,
    val periodDescriptor: PeriodDescriptor? = null,
)

@Serializable
data class RosterSpot(
    val teamId: Int? = null,
    val playerId: Long,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val sweaterNumber: Int? = null,
    val positionCode: String? = null,
)

@Serializable
data class PlayEvent(
    val eventId: Int? = null,
    val periodDescriptor: PeriodDescriptor? = null,
    val timeInPeriod: String? = null,
    val timeRemaining: String? = null,
    val situationCode: String? = null,
    val typeDescKey: String? = null,
    val sortOrder: Int? = null,
    val details: PlayDetails? = null,
)

@Serializable
data class PlayDetails(
    val scoringPlayerId: Long? = null,
    val scoringPlayerTotal: Int? = null,
    val assist1PlayerId: Long? = null,
    val assist1PlayerTotal: Int? = null,
    val assist2PlayerId: Long? = null,
    val assist2PlayerTotal: Int? = null,
    val eventOwnerTeamId: Int? = null,
    val awayScore: Int? = null,
    val homeScore: Int? = null,
    val shotType: String? = null,
    val committedByPlayerId: Long? = null,
    val drawnByPlayerId: Long? = null,
    val servedByPlayerId: Long? = null,
    val duration: Int? = null,
    val descKey: String? = null,
    val typeCode: String? = null,
)

@Serializable
data class RightRailResponse(
    val teamGameStats: List<TeamGameStat> = emptyList(),
    val shotsByPeriod: List<ShotsByPeriod> = emptyList(),
)

@Serializable
data class TeamGameStat(
    val category: String,
    val awayValue: JsonElement? = null,
    val homeValue: JsonElement? = null,
) {
    fun awayText(): String = jsonText(awayValue)
    fun homeText(): String = jsonText(homeValue)
}

@Serializable
data class ShotsByPeriod(
    val periodDescriptor: PeriodDescriptor? = null,
    val away: Int? = null,
    val home: Int? = null,
)

@Serializable
data class PlayerLandingResponse(
    val playerId: Long,
    val firstName: LocalizedText? = null,
    val lastName: LocalizedText? = null,
    val birthCountry: String? = null,
    val currentTeamAbbrev: String? = null,
    val position: String? = null,
)

@Serializable
data class StatsBiosResponse(
    val data: List<StatsBio> = emptyList(),
    val total: Int? = null,
)

@Serializable
data class StatsBio(
    val playerId: Long,
    val nationalityCode: String? = null,
    val birthCountryCode: String? = null,
    val skaterFullName: String? = null,
    val goalieFullName: String? = null,
    val currentTeamAbbrev: String? = null,
    val positionCode: String? = null,
)

fun jsonText(element: JsonElement?): String {
    if (element == null) return "–"
    val primitive = element as? JsonPrimitive ?: return element.toString()
    primitive.intOrNull?.let { return it.toString() }
    primitive.doubleOrNull?.let { value ->
        return if (value <= 1.0) {
            String.format(java.util.Locale.US, "%.1f", value * 100.0)
        } else {
            String.format(java.util.Locale.US, "%.1f", value)
        }
    }
    return primitive.contentOrNull ?: "–"
}

fun LocalizedText?.orDash(): String = this?.text()?.ifBlank { "–" } ?: "–"

fun playerName(first: LocalizedText?, last: LocalizedText?, fallback: LocalizedText? = null): String {
    val full = listOfNotNull(first?.text()?.ifBlank { null }, last?.text()?.ifBlank { null }).joinToString(" ")
    return full.ifBlank { fallback.orDash() }
}
