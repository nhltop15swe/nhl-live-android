package se.nhllive.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import se.nhllive.data.GameDetailBundle
import se.nhllive.data.NhlRepository
import se.nhllive.data.model.ScoreGame
import se.nhllive.data.model.ScoreboardResponse
import se.nhllive.domain.GameBadge
import se.nhllive.domain.gameBadge
import se.nhllive.domain.sortGamesLiveFirst

data class SwedishAppearance(
    val playerId: Long,
    val name: String,
    val teamAbbrev: String,
    val gameId: Long,
    val opponent: String,
    val position: String?,
)

data class NhlUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val selectedDate: String? = null,
    val board: ScoreboardResponse? = null,
    val games: List<ScoreGame> = emptyList(),
    val selectedGameId: Long? = null,
    val detail: GameDetailBundle? = null,
    val detailLoading: Boolean = false,
    val detailError: String? = null,
    val newestFirst: Boolean = true,
    val swedesOnly: Boolean = false,
    val swedishPlayers: List<SwedishAppearance> = emptyList(),
    val keepScreenOn: Boolean = false,
    val showSwedishSheet: Boolean = false,
)

class NhlLiveViewModel(
    private val repository: NhlRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(NhlUiState(keepScreenOn = repository.preferences.keepScreenOn.value))
    val state: StateFlow<NhlUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var inForeground = true

    init {
        viewModelScope.launch {
            repository.preferences.keepScreenOn.collect { enabled ->
                _state.update { it.copy(keepScreenOn = enabled) }
            }
        }
        refresh(initial = true)
        startPolling()
    }

    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        if (foreground) {
            refresh(initial = false)
            startPolling()
        } else {
            pollJob?.cancel()
            pollJob = null
        }
    }

    fun refresh(initial: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = initial && it.board == null,
                    refreshing = !initial || it.board != null,
                    error = if (initial && it.board == null) null else it.error,
                )
            }
            val date = _state.value.selectedDate
            runCatching { repository.loadScoreboard(date) }
                .onSuccess { board ->
                    val games = sortGamesLiveFirst(board.games)
                    val selected = _state.value.selectedGameId ?: games.firstOrNull()?.id
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = null,
                            board = board,
                            games = games,
                            selectedDate = board.currentDate ?: date,
                            selectedGameId = selected,
                        )
                    }
                    selected?.let { loadDetail(it, silent = _state.value.detail != null) }
                    loadSwedishPlayers(games)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = error.message ?: "Nätverksfel",
                        )
                    }
                }
        }
    }

    fun selectDate(date: String) {
        _state.update { it.copy(selectedDate = date, selectedGameId = null, detail = null, loading = true) }
        refresh(initial = true)
    }

    fun shiftDate(days: Long) {
        val current = _state.value.selectedDate ?: _state.value.board?.currentDate ?: return
        selectDate(se.nhllive.domain.SwedishTime.plusDays(current, days))
    }

    fun goToCurrentNhlDay() {
        _state.update { it.copy(selectedDate = null, selectedGameId = null, detail = null) }
        refresh(initial = true)
    }

    fun selectGame(gameId: Long) {
        _state.update { it.copy(selectedGameId = gameId) }
        loadDetail(gameId, silent = false)
    }

    fun toggleNewestFirst() {
        _state.update { it.copy(newestFirst = !it.newestFirst) }
    }

    fun toggleSwedesOnly() {
        _state.update { it.copy(swedesOnly = !it.swedesOnly) }
    }

    fun toggleKeepScreenOn() {
        repository.preferences.setKeepScreenOn(!_state.value.keepScreenOn)
    }

    fun setSwedishSheet(visible: Boolean) {
        _state.update { it.copy(showSwedishSheet = visible) }
    }

    fun retryDetail() {
        _state.value.selectedGameId?.let { loadDetail(it, silent = false) }
    }

    fun swedishIds(): Set<Long> = repository.nationalityCache.swedishIds()

    fun isSwedish(playerId: Long?): Boolean = repository.nationalityCache.isSwedish(playerId)

    private fun loadDetail(gameId: Long, silent: Boolean) {
        viewModelScope.launch {
            if (!silent) {
                _state.update { it.copy(detailLoading = true, detailError = null) }
            }
            runCatching { repository.loadGame(gameId) }
                .onSuccess { bundle ->
                    _state.update {
                        if (it.selectedGameId == gameId) {
                            it.copy(detail = bundle, detailLoading = false, detailError = null)
                        } else {
                            it
                        }
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            detailLoading = false,
                            detailError = error.message ?: "Kunde inte hämta matchen",
                        )
                    }
                }
        }
    }

    private fun loadSwedishPlayers(games: List<ScoreGame>) {
        viewModelScope.launch {
            val appearances = mutableListOf<SwedishAppearance>()
            games.forEach { game ->
                val bundle = runCatching { repository.loadGame(game.id) }.getOrNull() ?: return@forEach
                val stats = bundle.boxscore.playerByGameStats
                fun collect(teamAbbrev: String, opponent: String, ids: List<Triple<Long, String, String?>>) {
                    ids.forEach { (id, name, pos) ->
                        if (repository.nationalityCache.isSwedish(id)) {
                            appearances += SwedishAppearance(id, name, teamAbbrev, game.id, opponent, pos)
                        }
                    }
                }
                stats?.awayTeam?.let { team ->
                    collect(
                        game.awayTeam.abbrev,
                        game.homeTeam.abbrev,
                        (team.forwards + team.defense).map { Triple(it.playerId, it.name?.text().orEmpty(), it.position) } +
                            team.goalies.map { Triple(it.playerId, it.name?.text().orEmpty(), "G") },
                    )
                }
                stats?.homeTeam?.let { team ->
                    collect(
                        game.homeTeam.abbrev,
                        game.awayTeam.abbrev,
                        (team.forwards + team.defense).map { Triple(it.playerId, it.name?.text().orEmpty(), it.position) } +
                            team.goalies.map { Triple(it.playerId, it.name?.text().orEmpty(), "G") },
                    )
                }
            }
            _state.update { it.copy(swedishPlayers = appearances.distinctBy { player -> player.playerId to player.gameId }) }
        }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                val live = _state.value.games.any { gameBadge(it.gameState) == GameBadge.LIVE } ||
                    gameBadge(_state.value.detail?.landing?.gameState) == GameBadge.LIVE
                delay(if (live) 12_000 else 60_000)
                if (inForeground) refresh(initial = false)
            }
        }
    }

    companion object {
        fun factory(repository: NhlRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NhlLiveViewModel(repository) as T
                }
            }
    }
}
