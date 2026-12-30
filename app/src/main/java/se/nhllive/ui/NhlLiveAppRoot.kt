package se.nhllive.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.nhllive.R
import se.nhllive.data.model.ScoreGame
import se.nhllive.domain.SwedishTime
import se.nhllive.domain.statusForGame
import se.nhllive.ui.theme.Night
import se.nhllive.ui.theme.NightCard
import se.nhllive.ui.theme.NightRaised
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NhlLiveAppRoot(viewModel: NhlLiveViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showDatePicker by remember { mutableStateOf(false) }
    var portraitDetail by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Night,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NHL Live", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${stringResource(R.string.game_day)} · ${SwedishTime.formatGameDay(state.selectedDate)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    if (!landscape && portraitDetail) {
                        IconButton(onClick = { portraitDetail = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.retry))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbSunny, contentDescription = stringResource(R.string.keep_screen_on))
                        Switch(
                            checked = state.keepScreenOn,
                            onCheckedChange = { viewModel.toggleKeepScreenOn() },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Night),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DateBar(
                date = state.selectedDate,
                refreshing = state.refreshing,
                onPrev = { viewModel.shiftDate(-1) },
                onNext = { viewModel.shiftDate(1) },
                onPick = { showDatePicker = true },
                onToday = { viewModel.goToCurrentNhlDay() },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.swedesOnly,
                    onClick = { viewModel.toggleSwedesOnly() },
                    label = { Text(stringResource(R.string.filter_swedes)) },
                )
                FilterChip(
                    selected = state.showSwedishSheet,
                    onClick = { viewModel.setSwedishSheet(true) },
                    label = { Text("🇸🇪 ${stringResource(R.string.swedish_players)}") },
                )
            }

            when {
                state.loading && state.games.isEmpty() -> LoadingPane(stringResource(R.string.loading))
                state.error != null && state.games.isEmpty() -> ErrorPane(state.error ?: "", onRetry = { viewModel.refresh(true) })
                landscape -> LandscapePane(state, viewModel)
                portraitDetail && state.selectedGameId != null -> GameDetailPane(state, viewModel, Modifier.fillMaxSize())
                else -> GameListPane(
                    state = state,
                    viewModel = viewModel,
                    onOpen = { id ->
                        viewModel.selectGame(id)
                        portraitDetail = true
                    },
                )
            }
        }
    }

    if (showDatePicker) {
        val initial = state.selectedDate?.let {
            LocalDate.parse(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        viewModel.selectDate(date)
                    }
                    showDatePicker = false
                }) { Text("Välj") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.close)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (state.showSwedishSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setSwedishSheet(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NightCard,
        ) {
            SwedishPlayersSheet(state, viewModel) { gameId ->
                viewModel.selectGame(gameId)
                viewModel.setSwedishSheet(false)
                portraitDetail = true
            }
        }
    }
}

@Composable
private fun DateBar(
    date: String?,
    refreshing: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    onToday: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.previous_day))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPick)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(SwedishTime.formatGameDay(date), fontWeight = FontWeight.SemiBold)
            Text(
                if (refreshing) stringResource(R.string.refreshing) else stringResource(R.string.swedish_time),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.next_day))
        }
        TextButton(onClick = onToday) { Text(stringResource(R.string.today)) }
    }
}

@Composable
private fun LandscapePane(state: NhlUiState, viewModel: NhlLiveViewModel) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.42f).fillMaxHeight()) {
            GameListPane(state, viewModel, onOpen = { viewModel.selectGame(it) })
        }
        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(NightRaised),
        )
        Box(Modifier.weight(0.58f).fillMaxHeight()) {
            if (state.selectedGameId == null) {
                EmptyState(stringResource(R.string.select_game))
            } else {
                GameDetailPane(state, viewModel, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun GameListPane(
    state: NhlUiState,
    viewModel: NhlLiveViewModel,
    onOpen: (Long) -> Unit,
) {
    val swedishGameIds = state.swedishPlayers.map { it.gameId }.toSet()
    val games = if (state.swedesOnly) state.games.filter { it.id in swedishGameIds } else state.games
    if (games.isEmpty()) {
        EmptyState(if (state.swedesOnly) stringResource(R.string.no_swedish_players) else stringResource(R.string.no_games))
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(games, key = { it.id }) { game ->
            GameCard(
                game = game,
                selected = game.id == state.selectedGameId,
                hasSwede = game.id in swedishGameIds,
                onClick = { onOpen(game.id) },
            )
        }
    }
}

@Composable
private fun GameCard(
    game: ScoreGame,
    selected: Boolean,
    hasSwede: Boolean,
    onClick: () -> Unit,
) {
    val status = statusForGame(
        gameState = game.gameState,
        startTimeUtc = game.startTimeUTC,
        clock = game.clock,
        periodDescriptor = game.periodDescriptor,
        period = game.period,
        outcome = game.gameOutcome,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) NightRaised else NightCard)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(status.badge, status.badgeLabel)
            Spacer(Modifier.width(8.dp))
            Text(status.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            if (hasSwede) Text("🇸🇪")
        }
        Spacer(Modifier.height(10.dp))
        TeamScoreRow(game.awayTeam.abbrev, game.awayTeam.darkLogo ?: game.awayTeam.logo, game.awayTeam.score, game.awayTeam.sog)
        Spacer(Modifier.height(6.dp))
        TeamScoreRow(game.homeTeam.abbrev, game.homeTeam.darkLogo ?: game.homeTeam.logo, game.homeTeam.score, game.homeTeam.sog)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Nedsläpp ${SwedishTime.formatClock(game.startTimeUTC)} · ${game.venue?.text().orEmpty()}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TeamScoreRow(abbrev: String, logo: String?, score: Int?, sog: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TeamLogo(logo, 32.dp)
        Spacer(Modifier.width(10.dp))
        Text(abbrev, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
        if (sog != null) {
            Text("$sog skott", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(end = 10.dp))
        }
        Text(score?.toString() ?: "–", fontWeight = FontWeight.Bold, fontSize = 24.sp)
    }
}

@Composable
private fun SwedishPlayersSheet(
    state: NhlUiState,
    viewModel: NhlLiveViewModel,
    onOpenGame: (Long) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(stringResource(R.string.swedish_players_today), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        if (state.swedishPlayers.isEmpty()) {
            Text(stringResource(R.string.no_swedish_players), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.swedishPlayers.forEach { player ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenGame(player.gameId) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🇸🇪  ${player.name}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("${player.teamAbbrev} · ${player.position ?: ""}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun LoadingPane(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(text)
        }
    }
}

@Composable
fun ErrorPane(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(stringResource(R.string.network_error))
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}
