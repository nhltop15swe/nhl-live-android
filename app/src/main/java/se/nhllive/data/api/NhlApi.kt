package se.nhllive.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import se.nhllive.data.NhlJson
import se.nhllive.data.model.BoxscoreResponse
import se.nhllive.data.model.LandingResponse
import se.nhllive.data.model.PlayByPlayResponse
import se.nhllive.data.model.PlayerLandingResponse
import se.nhllive.data.model.RightRailResponse
import se.nhllive.data.model.ScoreboardResponse
import se.nhllive.data.model.StatsBiosResponse
import java.io.IOException
import java.util.concurrent.TimeUnit

class NhlApi(
    private val client: OkHttpClient = defaultClient(),
) {
    suspend fun scoreNow(): ScoreboardResponse = getWeb("score/now")

    suspend fun score(date: String): ScoreboardResponse = getWeb("score/$date")

    suspend fun landing(gameId: Long): LandingResponse = getWeb("gamecenter/$gameId/landing")

    suspend fun boxscore(gameId: Long): BoxscoreResponse = getWeb("gamecenter/$gameId/boxscore")

    suspend fun playByPlay(gameId: Long): PlayByPlayResponse = getWeb("gamecenter/$gameId/play-by-play")

    suspend fun rightRail(gameId: Long): RightRailResponse = getWeb("gamecenter/$gameId/right-rail")

    suspend fun playerLanding(playerId: Long): PlayerLandingResponse = getWeb("player/$playerId/landing")

    suspend fun skaterBios(seasonId: String, start: Int, limit: Int = 100, nationality: String? = null): StatsBiosResponse {
        return getStats("skater/bios", seasonId, start, limit, nationality)
    }

    suspend fun goalieBios(seasonId: String, start: Int, limit: Int = 100, nationality: String? = null): StatsBiosResponse {
        return getStats("goalie/bios", seasonId, start, limit, nationality)
    }

    private suspend inline fun <reified T> getWeb(path: String): T = withContext(Dispatchers.IO) {
        decode(get("https://api-web.nhle.com/v1/$path"))
    }

    private suspend fun getStats(
        report: String,
        seasonId: String,
        start: Int,
        limit: Int,
        nationality: String?,
    ): StatsBiosResponse = withContext(Dispatchers.IO) {
        val cayenne = buildString {
            append("gameTypeId=2")
            if (!nationality.isNullOrBlank()) {
                append(" and nationalityCode=\"$nationality\"")
            }
            append(" and seasonId<=$seasonId and seasonId>=$seasonId")
        }
        val url = "https://api.nhle.com/stats/rest/en/$report".toHttpUrl().newBuilder()
            .addQueryParameter("isAggregate", "false")
            .addQueryParameter("isGame", "false")
            .addQueryParameter("start", start.toString())
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("sort", """[{"property":"playerId","direction":"ASC"}]""")
            .addQueryParameter("cayenneExp", cayenne)
            .build()
        decode(get(url.toString()))
    }

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "NHLLiveAndroid/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} för $url")
            }
            return response.body?.string() ?: throw IOException("Tomt svar från $url")
        }
    }

    private inline fun <reified T> decode(body: String): T = NhlJson.decodeFromString(body)

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
