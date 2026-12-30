package se.nhllive.domain

import se.nhllive.data.model.LandingGoal
import se.nhllive.data.model.LandingResponse
import se.nhllive.data.model.PlayByPlayResponse
import se.nhllive.data.model.PlayEvent
import se.nhllive.data.model.RosterSpot
import se.nhllive.data.model.playerName

enum class FeedKind { GOAL, PENALTY, SHOOTOUT }

data class FeedAssist(
    val playerId: Long?,
    val name: String,
    val assistsToDate: Int? = null,
)

data class FeedEvent(
    val kind: FeedKind,
    val periodNumber: Int,
    val periodType: String,
    val periodLabel: String,
    val timeInPeriod: String,
    val sortOrder: Int,
    val teamAbbrev: String,
    val playerId: Long?,
    val playerName: String,
    val swedish: Boolean,
    val goalKinds: List<GoalKind> = emptyList(),
    val seasonGoals: Int? = null,
    val assists: List<FeedAssist> = emptyList(),
    val scoreAfter: String? = null,
    val penaltyMinutes: Int? = null,
    val penaltyType: String? = null,
    val penaltyReason: String? = null,
    val drawnBy: String? = null,
    val shootoutResult: String? = null,
)

data class PeriodGroup(
    val periodNumber: Int,
    val periodType: String,
    val label: String,
    val events: List<FeedEvent>,
)

fun buildEventFeed(
    landing: LandingResponse?,
    playByPlay: PlayByPlayResponse?,
    swedishIds: Set<Long>,
    newestFirst: Boolean,
): List<PeriodGroup> {
    val roster = playByPlay?.rosterSpots.orEmpty().associateBy { it.playerId }
    val landingGoals = landing?.summary?.scoring.orEmpty()
        .flatMap { period -> period.goals.map { period.periodDescriptor to it } }
        .associateBy { it.second.eventId }

    val events = mutableListOf<FeedEvent>()

    playByPlay?.plays.orEmpty().forEach { play ->
        when (play.typeDescKey) {
            "goal" -> events += goalFromPlay(play, roster, landingGoals[play.eventId]?.second, landing, swedishIds)
            "penalty" -> events += penaltyFromPlay(play, roster, landing, swedishIds)
        }
    }

    if (events.none { it.kind == FeedKind.GOAL } && landing != null) {
        landing.summary?.scoring.orEmpty().forEach { period ->
            period.goals.forEachIndexed { index, goal ->
                events += goalFromLanding(goal, period.periodDescriptor?.number ?: 0, period.periodDescriptor?.periodType ?: "REG", index, swedishIds)
            }
        }
        landing.summary?.penalties.orEmpty().forEach { period ->
            period.penalties.forEachIndexed { index, penalty ->
                val name = playerName(penalty.committedByPlayer?.firstName, penalty.committedByPlayer?.lastName)
                events += FeedEvent(
                    kind = FeedKind.PENALTY,
                    periodNumber = period.periodDescriptor?.number ?: 0,
                    periodType = period.periodDescriptor?.periodType ?: "REG",
                    periodLabel = periodLabel(period.periodDescriptor),
                    timeInPeriod = penalty.timeInPeriod ?: "–",
                    sortOrder = index,
                    teamAbbrev = penalty.teamAbbrev?.text().orEmpty(),
                    playerId = null,
                    playerName = name,
                    swedish = false,
                    penaltyMinutes = penalty.duration,
                    penaltyType = PenaltyTranslations.typeLabel(penalty.type, penalty.duration),
                    penaltyReason = PenaltyTranslations.translate(penalty.descKey),
                    drawnBy = penalty.drawnBy?.let { playerName(it.firstName, it.lastName) },
                )
            }
        }
    }

    landing?.summary?.shootout?.events.orEmpty().forEach { shot ->
        val name = playerName(shot.firstName, shot.lastName)
        events += FeedEvent(
            kind = FeedKind.SHOOTOUT,
            periodNumber = 5,
            periodType = "SO",
            periodLabel = "Straffläggning",
            timeInPeriod = shot.sequence?.let { "#$it" } ?: "–",
            sortOrder = 10_000 + (shot.sequence ?: 0),
            teamAbbrev = shot.teamAbbrev?.text().orEmpty(),
            playerId = shot.playerId,
            playerName = name,
            swedish = shot.playerId != null && shot.playerId in swedishIds,
            goalKinds = listOf(GoalKind.SHOOTOUT),
            scoreAfter = if (shot.result == "goal") scoreAfterGoal(shot.awayScore, shot.homeScore) else null,
            shootoutResult = when (shot.result) {
                "goal" -> "Mål"
                "save" -> "Räddning"
                "miss" -> "Miss"
                else -> shot.result ?: "Försök"
            },
        )
    }

    val grouped = events.groupBy { it.periodNumber to it.periodType }
        .toList()
        .sortedBy { it.first.first }
        .map { (key, list) ->
            val ordered = if (newestFirst) {
                list.sortedWith(compareByDescending<FeedEvent> { it.timeInPeriod }.thenByDescending { it.sortOrder })
            } else {
                list.sortedWith(compareBy<FeedEvent> { it.timeInPeriod }.thenBy { it.sortOrder })
            }
            PeriodGroup(
                periodNumber = key.first,
                periodType = key.second,
                label = ordered.firstOrNull()?.periodLabel ?: periodLabel(null, key.first),
                events = ordered,
            )
        }

    return if (newestFirst) grouped.reversed() else grouped
}

private fun goalFromPlay(
    play: PlayEvent,
    roster: Map<Long, RosterSpot>,
    landingGoal: LandingGoal?,
    landing: LandingResponse?,
    swedishIds: Set<Long>,
): FeedEvent {
    val details = play.details
    val scorerId = details?.scoringPlayerId ?: landingGoal?.playerId
    val scorer = roster[scorerId]
    val name = landingGoal?.let { playerName(it.firstName, it.lastName, it.name) }
        ?: scorer?.let { playerName(it.firstName, it.lastName) }
        ?: "Okänd målskytt"
    val teamId = details?.eventOwnerTeamId
    val teamAbbrev = landingGoal?.teamAbbrev?.text()
        ?: teamAbbrevFor(teamId, landing, play)
    val homeId = landing?.homeTeam?.id ?: playHomeId(landing)
    val scoringHome = when {
        teamAbbrev.isNotBlank() && landing != null -> teamAbbrev == landing.homeTeam.abbrev
        teamId != null && homeId != null -> teamId == homeId
        else -> null
    }
    val strength = landingGoal?.strength ?: strengthFromSituation(play.situationCode, scoringHome)
    val modifier = landingGoal?.goalModifier
    val periodType = play.periodDescriptor?.periodType ?: "REG"
    val classification = classifyGoal(strength, modifier, periodType)
    val assists = buildList {
        landingGoal?.assists?.forEach { assist ->
            add(
                FeedAssist(
                    playerId = assist.playerId,
                    name = playerName(assist.firstName, assist.lastName, assist.name),
                    assistsToDate = assist.assistsToDate,
                ),
            )
        }
        if (isEmpty()) {
            details?.assist1PlayerId?.let { id ->
                add(FeedAssist(id, roster[id]?.let { playerName(it.firstName, it.lastName) } ?: "Assist", details.assist1PlayerTotal))
            }
            details?.assist2PlayerId?.let { id ->
                add(FeedAssist(id, roster[id]?.let { playerName(it.firstName, it.lastName) } ?: "Assist", details.assist2PlayerTotal))
            }
        }
    }
    val away = details?.awayScore ?: landingGoal?.awayScore
    val home = details?.homeScore ?: landingGoal?.homeScore
    return FeedEvent(
        kind = FeedKind.GOAL,
        periodNumber = play.periodDescriptor?.number ?: 0,
        periodType = periodType,
        periodLabel = periodLabel(play.periodDescriptor),
        timeInPeriod = play.timeInPeriod ?: landingGoal?.timeInPeriod ?: "–",
        sortOrder = play.sortOrder ?: 0,
        teamAbbrev = teamAbbrev,
        playerId = scorerId,
        playerName = name,
        swedish = scorerId != null && scorerId in swedishIds,
        goalKinds = classification.kinds,
        seasonGoals = landingGoal?.goalsToDate ?: details?.scoringPlayerTotal,
        assists = assists,
        scoreAfter = scoreAfterGoal(away, home),
    )
}

private fun penaltyFromPlay(
    play: PlayEvent,
    roster: Map<Long, RosterSpot>,
    landing: LandingResponse?,
    swedishIds: Set<Long>,
): FeedEvent {
    val details = play.details
    val playerId = details?.committedByPlayerId
    val player = roster[playerId]
    val drawn = roster[details?.drawnByPlayerId]
    val teamAbbrev = teamAbbrevFor(details?.eventOwnerTeamId, landing, play)
    return FeedEvent(
        kind = FeedKind.PENALTY,
        periodNumber = play.periodDescriptor?.number ?: 0,
        periodType = play.periodDescriptor?.periodType ?: "REG",
        periodLabel = periodLabel(play.periodDescriptor),
        timeInPeriod = play.timeInPeriod ?: "–",
        sortOrder = play.sortOrder ?: 0,
        teamAbbrev = teamAbbrev,
        playerId = playerId,
        playerName = player?.let { playerName(it.firstName, it.lastName) } ?: "Okänd spelare",
        swedish = playerId != null && playerId in swedishIds,
        penaltyMinutes = details?.duration,
        penaltyType = PenaltyTranslations.typeLabel(details?.typeCode, details?.duration),
        penaltyReason = PenaltyTranslations.translate(details?.descKey),
        drawnBy = drawn?.let { playerName(it.firstName, it.lastName) },
    )
}

private fun goalFromLanding(
    goal: LandingGoal,
    periodNumber: Int,
    periodType: String,
    index: Int,
    swedishIds: Set<Long>,
): FeedEvent {
    val classification = classifyGoal(goal.strength, goal.goalModifier, periodType)
    return FeedEvent(
        kind = FeedKind.GOAL,
        periodNumber = periodNumber,
        periodType = periodType,
        periodLabel = periodLabel(se.nhllive.data.model.PeriodDescriptor(periodNumber, periodType)),
        timeInPeriod = goal.timeInPeriod ?: "–",
        sortOrder = index,
        teamAbbrev = goal.teamAbbrev?.text().orEmpty(),
        playerId = goal.playerId,
        playerName = playerName(goal.firstName, goal.lastName, goal.name),
        swedish = goal.playerId != null && goal.playerId in swedishIds,
        goalKinds = classification.kinds,
        seasonGoals = goal.goalsToDate,
        assists = goal.assists.map {
            FeedAssist(it.playerId, playerName(it.firstName, it.lastName, it.name), it.assistsToDate)
        },
        scoreAfter = scoreAfterGoal(goal.awayScore, goal.homeScore),
    )
}

private fun teamAbbrevFor(teamId: Int?, landing: LandingResponse?, play: PlayEvent): String {
    if (teamId != null && landing != null) {
        if (landing.awayTeam.id == teamId) return landing.awayTeam.abbrev
        if (landing.homeTeam.id == teamId) return landing.homeTeam.abbrev
    }
    return ""
}

private fun playHomeId(landing: LandingResponse?): Int? = landing?.homeTeam?.id
