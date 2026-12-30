package se.nhllive.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.nhllive.data.api.NhlApi
import se.nhllive.data.model.StatsBiosResponse

class NationalityCache(
    context: Context,
    private val api: NhlApi,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var memory: MutableMap<Long, String> = load().toMutableMap()

    fun nationality(playerId: Long): String? = memory[playerId]

    fun isSwedish(playerId: Long?): Boolean {
        if (playerId == null) return false
        return memory[playerId].equals("SWE", ignoreCase = true)
    }

    fun swedishIds(): Set<Long> = memory.filterValues { it.equals("SWE", true) }.keys

    suspend fun ensureLoaded(season: Int?) {
        val seasonId = seasonId(season)
        val lastSeason = prefs.getString(KEY_SEASON, null)
        val lastFetch = prefs.getLong(KEY_FETCHED, 0L)
        val stale = System.currentTimeMillis() - lastFetch > 12 * 60 * 60 * 1000
        if (memory.isNotEmpty() && lastSeason == seasonId && !stale) return
        val loaded = mutableMapOf<Long, String>()
        runCatching { pageAll(seasonId, loaded) }
            .onFailure {
                val previous = previousSeasonId(seasonId)
                runCatching { pageAll(previous, loaded) }
            }
        if (loaded.isNotEmpty()) {
            memory = loaded
            persist(seasonId, loaded)
        }
    }

    suspend fun resolveMissing(playerIds: Collection<Long>) {
        if (memory.isNotEmpty()) return
        val missing = playerIds.filter { it !in memory }
        for (id in missing) {
            val landing = runCatching { api.playerLanding(id) }.getOrNull() ?: continue
            // Stats nationality is preferred. Landing only has birthCountry, used if bios could not be loaded.
            val code = landing.birthCountry ?: continue
            memory[id] = code
        }
        persist(prefs.getString(KEY_SEASON, null) ?: "", memory)
    }

    private suspend fun pageAll(seasonId: String, target: MutableMap<Long, String>) {
        pageReport({ start, limit -> api.skaterBios(seasonId, start, limit) }, target)
        pageReport({ start, limit -> api.goalieBios(seasonId, start, limit) }, target)
    }

    private suspend fun pageReport(
        fetch: suspend (Int, Int) -> StatsBiosResponse,
        target: MutableMap<Long, String>,
    ) {
        var start = 0
        val limit = 100
        while (true) {
            val page = fetch(start, limit)
            page.data.forEach { bio ->
                val code = bio.nationalityCode ?: return@forEach
                target[bio.playerId] = code
            }
            start += limit
            val total = page.total ?: page.data.size
            if (page.data.isEmpty() || start >= total) break
        }
    }

    private fun persist(seasonId: String, map: Map<Long, String>) {
        prefs.edit()
            .putString(KEY_SEASON, seasonId)
            .putLong(KEY_FETCHED, System.currentTimeMillis())
            .putString(KEY_MAP, json.encodeToString(map.mapKeys { it.key.toString() }))
            .apply()
    }

    private fun load(): Map<Long, String> {
        val raw = prefs.getString(KEY_MAP, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(raw).mapKeys { it.key.toLong() }
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val PREFS = "nhl_live_nationality"
        private const val KEY_MAP = "nationality_map"
        private const val KEY_SEASON = "season"
        private const val KEY_FETCHED = "fetched_at"

        fun seasonId(season: Int?): String {
            if (season != null && season > 0) return season.toString()
            val year = java.time.LocalDate.now(se.nhllive.domain.SwedishTime.ZONE).year
            val month = java.time.LocalDate.now(se.nhllive.domain.SwedishTime.ZONE).monthValue
            val start = if (month >= 8) year else year - 1
            return "$start${start + 1}"
        }

        fun previousSeasonId(seasonId: String): String {
            val start = seasonId.take(4).toInt()
            return "${start - 1}$start"
        }
    }
}
