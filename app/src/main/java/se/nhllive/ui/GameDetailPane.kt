package se.nhllive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.nhllive.R
import se.nhllive.data.GameDetailBundle
import se.nhllive.data.model.GoalieGameStats
import se.nhllive.data.model.SkaterGameStats
import se.nhllive.data.model.TeamPlayerStats
import se.nhllive.data.model.jsonText
import se.nhllive.domain.FeedEvent
import se.nhllive.domain.FeedKind
import se.nhllive.domain.SwedishTime
import se.nhllive.domain.buildEventFeed
import se.nhllive.domain.shortLabel
import se.nhllive.domain.statusForGame
import se.nhllive.domain.swedishLabel
import se.nhllive.ui.theme.Ice
import se.nhllive.ui.theme.LiveRed
import se.nhllive.ui.theme.NightCard
import se.nhllive.ui.theme.NightRaised
import se.nhllive.ui.theme.UpcomingAmber

@Composable
fun GameDetailPane(
    state: NhlUiState,
    viewModel: NhlLiveViewModel,
    modifier: Modifier = Modifier,
) {
    when {
        state.detailLoading && state.detail == null -> LoadingPane(stringResource(R.string.game_loading))
        state.detailError != null && state.detail == null -> ErrorPane(state.detailError ?: "", onRetry = viewModel::retryDetail)
        state.detail == null -> EmptyState(stringResource(R.string.select_game))
        else -> GameDetailContent(state, viewModel, state.detail!!, modifier)
    }
}

@Composable
private fun GameDetailContent(
    state: NhlUiState,
    viewModel: NhlLiveViewModel,
    detail: GameDetailBundle,
    modifier: Modifier,
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.events),
        stringResource(R.string.stats),
        stringResource(R.string.goalies),
        stringResource(R.string.players),
    )
    val landing = detail.landing
    val status = statusForGame(
        gameState = landing.gameState,
        startTimeUtc = landing.startTimeUTC,
        clock = landing.clock,
        periodDescriptor = landing.periodDescriptor,
        period = landing.periodDescriptor?.number,
        outcome = null,
    )

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(NightCard)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(status.badge, status.badgeLabel)
                Spacer(Modifier.width(8.dp))
                Text(status.detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(SwedishTime.formatClock(landing.startTimeUTC), fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            ScoreHeader(landing.awayTeam.abbrev, landing.awayTeam.darkLogo ?: landing.awayTeam.logo, landing.awayTeam.score)
            ScoreHeader(landing.homeTeam.abbrev, landing.homeTeam.darkLogo ?: landing.homeTeam.logo, landing.homeTeam.score)
        }
        ScrollableTabRow(selectedTabIndex = tab, containerColor = NightCard, edgePadding = 8.dp) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        when (tab) {
            0 -> EventsTab(state, viewModel, detail)
            1 -> StatsTab(detail)
            2 -> GoaliesTab(detail, viewModel)
            else -> PlayersTab(detail, viewModel)
        }
    }
}

@Composable
private fun ScoreHeader(abbrev: String, logo: String?, score: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        TeamLogo(logo, 28.dp)
        Spacer(Modifier.width(8.dp))
        Text(abbrev, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(score?.toString() ?: "–", fontWeight = FontWeight.Bold, fontSize = 22.sp)
    }
}

@Composable
private fun EventsTab(state: NhlUiState, viewModel: NhlLiveViewModel, detail: GameDetailBundle) {
    val groups = remember(detail, state.newestFirst, viewModel.swedishIds()) {
        buildEventFeed(detail.landing, detail.playByPlay, viewModel.swedishIds(), state.newestFirst)
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.events),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = state.newestFirst,
                onClick = { viewModel.toggleNewestFirst() },
                label = { Text(if (state.newestFirst) stringResource(R.string.newest_first) else stringResource(R.string.oldest_first)) },
            )
        }
        if (groups.isEmpty()) {
            EmptyState(stringResource(R.string.empty_events))
        }
        groups.forEach { group ->
            SectionLabel(group.label)
            group.events.forEach { event ->
                EventCard(event)
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EventCard(event: FeedEvent) {
    val accent = when (event.kind) {
        FeedKind.GOAL -> Ice
        FeedKind.PENALTY -> UpcomingAmber
        FeedKind.SHOOTOUT -> LiveRed
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NightRaised)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(event.timeInPeriod, fontWeight = FontWeight.Bold, color = accent)
            Spacer(Modifier.width(8.dp))
            Text(event.teamAbbrev, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                when (event.kind) {
                    FeedKind.GOAL -> stringResource(R.string.goal)
                    FeedKind.PENALTY -> stringResource(R.string.penalty)
                    FeedKind.SHOOTOUT -> "SO"
                },
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        when (event.kind) {
            FeedKind.GOAL -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${stringResource(R.string.scorer)}: ${event.playerName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    SwedishMark(event.swedish)
                }
                event.seasonGoals?.let {
                    Text("$it ${stringResource(R.string.season_goals)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val assistText = if (event.assists.isEmpty()) {
                    stringResource(R.string.unassisted)
                } else {
                    event.assists.joinToString(", ") { assist ->
                        val extra = assist.assistsToDate?.let { " ($it)" } ?: ""
                        assist.name + extra
                    }
                }
                Text("${stringResource(R.string.assists)}: $assistText")
                Row(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    event.goalKinds.forEach { kind ->
                        Text(
                            "${kind.swedishLabel()} (${kind.shortLabel()})",
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NightCard)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                        )
                    }
                    event.scoreAfter?.let {
                        Text(
                            "${stringResource(R.string.score_after)} $it",
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NightCard)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            FeedKind.PENALTY -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(event.playerName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    SwedishMark(event.swedish)
                }
                Text("${event.penaltyMinutes ?: "–"} ${stringResource(R.string.minutes)} · ${event.penaltyReason}")
                Text(event.penaltyType.orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                event.drawnBy?.let {
                    Text("${stringResource(R.string.drawn_by)} $it", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FeedKind.SHOOTOUT -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(event.playerName, fontWeight = FontWeight.Bold)
                    SwedishMark(event.swedish)
                }
                Text(event.shootoutResult.orEmpty())
                event.scoreAfter?.let { Text("${stringResource(R.string.score_after)} $it") }
            }
        }
    }
}

@Composable
private fun StatsTab(detail: GameDetailBundle) {
    val stats = detail.rightRail?.teamGameStats.orEmpty()
    val labels = mapOf(
        "sog" to stringResource(R.string.shots),
        "pim" to stringResource(R.string.pim),
        "powerPlay" to stringResource(R.string.powerplay),
        "faceoffWinningPctg" to stringResource(R.string.faceoffs),
        "hits" to stringResource(R.string.hits),
        "blockedShots" to stringResource(R.string.blocked),
        "giveaways" to stringResource(R.string.giveaways),
        "takeaways" to stringResource(R.string.takeaways),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(detail.landing.awayTeam.abbrev, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.stats), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(detail.landing.homeTeam.abbrev, fontWeight = FontWeight.Bold)
        }
        if (stats.isEmpty()) {
            FallbackStats(detail)
        } else {
            stats.filter { it.category in labels }.forEach { row ->
                val away = if (row.category == "faceoffWinningPctg") "${row.awayText()} %" else row.awayText()
                val home = if (row.category == "faceoffWinningPctg") "${row.homeText()} %" else row.homeText()
                KeyValueRow(labels.getValue(row.category), away, home)
            }
        }
    }
}

@Composable
private fun FallbackStats(detail: GameDetailBundle) {
    val away = detail.boxscore.playerByGameStats?.awayTeam
    val home = detail.boxscore.playerByGameStats?.homeTeam
    fun sum(team: TeamPlayerStats?, selector: (SkaterGameStats) -> Int?): Int {
        val skaters = (team?.forwards.orEmpty() + team?.defense.orEmpty())
        return skaters.sumOf { selector(it) ?: 0 }
    }
    KeyValueRow(stringResource(R.string.shots), detail.landing.awayTeam.sog?.toString() ?: "–", detail.landing.homeTeam.sog?.toString() ?: "–")
    KeyValueRow(stringResource(R.string.pim), sum(away) { it.pim }.toString(), sum(home) { it.pim }.toString())
    KeyValueRow(stringResource(R.string.hits), sum(away) { it.hits }.toString(), sum(home) { it.hits }.toString())
    KeyValueRow(stringResource(R.string.blocked), sum(away) { it.blockedShots }.toString(), sum(home) { it.blockedShots }.toString())
    KeyValueRow(stringResource(R.string.giveaways), sum(away) { it.giveaways }.toString(), sum(home) { it.giveaways }.toString())
    KeyValueRow(stringResource(R.string.takeaways), sum(away) { it.takeaways }.toString(), sum(home) { it.takeaways }.toString())
}

@Composable
private fun GoaliesTab(detail: GameDetailBundle, viewModel: NhlLiveViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        GoalieTeam(detail.landing.awayTeam.abbrev, detail.boxscore.playerByGameStats?.awayTeam?.goalies.orEmpty(), viewModel)
        Spacer(Modifier.height(12.dp))
        GoalieTeam(detail.landing.homeTeam.abbrev, detail.boxscore.playerByGameStats?.homeTeam?.goalies.orEmpty(), viewModel)
    }
}

@Composable
private fun GoalieTeam(abbrev: String, goalies: List<GoalieGameStats>, viewModel: NhlLiveViewModel) {
    SectionLabel(abbrev)
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Text("Målvakt", modifier = Modifier.weight(1.6f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Räddn.", modifier = Modifier.weight(0.8f), fontSize = 12.sp)
        Text("%", modifier = Modifier.weight(0.7f), fontSize = 12.sp)
        Text("Insl.", modifier = Modifier.weight(0.6f), fontSize = 12.sp)
        Text("Istid", modifier = Modifier.weight(0.7f), fontSize = 12.sp)
    }
    goalies.filter { (it.toi ?: "00:00") != "00:00" || it.starter == true }.ifEmpty { goalies }.forEach { goalie ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1.6f), verticalAlignment = Alignment.CenterVertically) {
                Text(goalie.name?.text().orEmpty(), fontWeight = FontWeight.SemiBold)
                SwedishMark(viewModel.isSwedish(goalie.playerId))
            }
            Text("${goalie.saves ?: 0}/${goalie.shotsAgainst ?: 0}", modifier = Modifier.weight(0.8f), fontSize = 13.sp)
            Text(goalie.savePctg?.let { String.format("%.1f", it * 100) } ?: "–", modifier = Modifier.weight(0.7f), fontSize = 13.sp)
            Text((goalie.goalsAgainst ?: 0).toString(), modifier = Modifier.weight(0.6f), fontSize = 13.sp)
            Text(goalie.toi ?: "–", modifier = Modifier.weight(0.7f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun PlayersTab(detail: GameDetailBundle, viewModel: NhlLiveViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        SkaterTeam(detail.landing.awayTeam.abbrev, detail.boxscore.playerByGameStats?.awayTeam, viewModel)
        Spacer(Modifier.height(16.dp))
        SkaterTeam(detail.landing.homeTeam.abbrev, detail.boxscore.playerByGameStats?.homeTeam, viewModel)
    }
}

@Composable
private fun SkaterTeam(abbrev: String, team: TeamPlayerStats?, viewModel: NhlLiveViewModel) {
    SectionLabel(abbrev)
    val skaters = (team?.forwards.orEmpty() + team?.defense.orEmpty())
        .sortedWith(compareByDescending<SkaterGameStats> { it.points ?: 0 }.thenByDescending { it.toi ?: "" })
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        Column {
            Row(Modifier.padding(bottom = 4.dp)) {
                HeaderCell("Spelare", 140)
                HeaderCell("G", 28)
                HeaderCell("A", 28)
                HeaderCell("P", 28)
                HeaderCell("+/-", 36)
                HeaderCell("S", 28)
                HeaderCell("Istid", 52)
                HeaderCell("UTV", 36)
                HeaderCell("Tekn%", 44)
            }
            skaters.forEach { player ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(Modifier.width(140.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(player.name?.text().orEmpty(), fontSize = 13.sp, maxLines = 1)
                        SwedishMark(viewModel.isSwedish(player.playerId))
                    }
                    BodyCell((player.goals ?: 0).toString(), 28)
                    BodyCell((player.assists ?: 0).toString(), 28)
                    BodyCell((player.points ?: 0).toString(), 28)
                    BodyCell((player.plusMinus ?: 0).toString(), 36)
                    BodyCell((player.sog ?: 0).toString(), 28)
                    BodyCell(player.toi ?: "–", 52)
                    BodyCell((player.pim ?: 0).toString(), 36)
                    BodyCell(player.faceoffWinningPctg?.let { String.format("%.0f", it * 100) } ?: "–", 44)
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Int) {
    Text(text, modifier = Modifier.width(width.dp), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BodyCell(text: String, width: Int) {
    Text(text, modifier = Modifier.width(width.dp), fontSize = 13.sp)
}
