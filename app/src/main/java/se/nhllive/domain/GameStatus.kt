package se.nhllive.domain

import se.nhllive.data.model.GameClock
import se.nhllive.data.model.GameOutcome
import se.nhllive.data.model.PeriodDescriptor

enum class GameBadge { LIVE, UPCOMING, FINAL }

data class GameStatusText(
    val badge: GameBadge,
    val badgeLabel: String,
    val detail: String,
)

fun gameBadge(gameState: String?): GameBadge = when (gameState?.uppercase()) {
    "LIVE", "CRIT" -> GameBadge.LIVE
    "OFF", "FINAL" -> GameBadge.FINAL
    else -> GameBadge.UPCOMING
}

fun periodLabel(descriptor: PeriodDescriptor?, period: Int? = descriptor?.number): String {
    val type = descriptor?.periodType?.uppercase()
    val number = descriptor?.number ?: period
    return when (type) {
        "OT" -> "Övertid"
        "SO" -> "Straffläggning"
        else -> when (number) {
            1 -> "1:a perioden"
            2 -> "2:a perioden"
            3 -> "3:e perioden"
            null -> "Period"
            else -> "Period $number"
        }
    }
}

fun periodShort(descriptor: PeriodDescriptor?, period: Int? = descriptor?.number): String {
    val type = descriptor?.periodType?.uppercase()
    val number = descriptor?.number ?: period
    return when (type) {
        "OT" -> "ÖT"
        "SO" -> "SO"
        else -> number?.let { "P$it" } ?: "–"
    }
}

fun statusForGame(
    gameState: String?,
    startTimeUtc: String?,
    clock: GameClock?,
    periodDescriptor: PeriodDescriptor?,
    period: Int?,
    outcome: GameOutcome?,
): GameStatusText {
    val badge = gameBadge(gameState)
    val lastPeriod = outcome?.lastPeriodType?.uppercase() ?: periodDescriptor?.periodType?.uppercase()
    return when (badge) {
        GameBadge.LIVE -> {
            val intermission = clock?.inIntermission == true
            val remaining = clock?.timeRemaining ?: "–"
            val detail = if (intermission) {
                "Paus · ${periodShort(periodDescriptor, period)}"
            } else {
                "${periodShort(periodDescriptor, period)} · $remaining"
            }
            GameStatusText(badge, "LIVE", detail)
        }
        GameBadge.FINAL -> {
            val suffix = when (lastPeriod) {
                "OT" -> " ÖT"
                "SO" -> " SO"
                else -> ""
            }
            GameStatusText(badge, "SLUT$suffix", "SLUT$suffix")
        }
        GameBadge.UPCOMING -> {
            GameStatusText(badge, "KOMMANDE", SwedishTime.formatClock(startTimeUtc))
        }
    }
}

fun sortGamesLiveFirst(games: List<se.nhllive.data.model.ScoreGame>): List<se.nhllive.data.model.ScoreGame> {
    return games.sortedWith(
        compareBy<se.nhllive.data.model.ScoreGame> {
            when (gameBadge(it.gameState)) {
                GameBadge.LIVE -> 0
                GameBadge.UPCOMING -> 1
                GameBadge.FINAL -> 2
            }
        }.thenBy { it.startTimeUTC.orEmpty() },
    )
}
