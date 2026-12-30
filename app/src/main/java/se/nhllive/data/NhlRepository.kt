package se.nhllive.data

import android.content.Context
import se.nhllive.data.api.NhlApi
import se.nhllive.data.model.BoxscoreResponse
import se.nhllive.data.model.LandingResponse
import se.nhllive.data.model.PlayByPlayResponse
import se.nhllive.data.model.RightRailResponse
import se.nhllive.data.model.ScoreboardResponse

data class GameDetailBundle(
    val landing: LandingResponse,
    val boxscore: BoxscoreResponse,
    val playByPlay: PlayByPlayResponse,
    val rightRail: RightRailResponse?,
)

class NhlRepository(
    context: Context,
    private val api: NhlApi = NhlApi(),
) {
    val nationalityCache = NationalityCache(context, api)
    val preferences = UserPreferences(context)

    suspend fun loadScoreboard(date: String?): ScoreboardResponse {
        val board = if (date.isNullOrBlank()) api.scoreNow() else api.score(date)
        nationalityCache.ensureLoaded(board.games.firstOrNull()?.season)
        return board
    }

    suspend fun loadGame(gameId: Long): GameDetailBundle {
        val landing = api.landing(gameId)
        val boxscore = api.boxscore(gameId)
        val playByPlay = api.playByPlay(gameId)
        val rightRail = runCatching { api.rightRail(gameId) }.getOrNull()
        nationalityCache.ensureLoaded(landing.season)
        val ids = buildSet {
            playByPlay.rosterSpots.forEach { add(it.playerId) }
            boxscore.playerByGameStats?.awayTeam?.let { team ->
                team.forwards.forEach { add(it.playerId) }
                team.defense.forEach { add(it.playerId) }
                team.goalies.forEach { add(it.playerId) }
            }
            boxscore.playerByGameStats?.homeTeam?.let { team ->
                team.forwards.forEach { add(it.playerId) }
                team.defense.forEach { add(it.playerId) }
                team.goalies.forEach { add(it.playerId) }
            }
        }
        nationalityCache.resolveMissing(ids)
        return GameDetailBundle(landing, boxscore, playByPlay, rightRail)
    }
}
