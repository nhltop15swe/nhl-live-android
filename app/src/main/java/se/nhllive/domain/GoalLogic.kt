package se.nhllive.domain

enum class GoalKind {
    EVEN_STRENGTH,
    POWER_PLAY,
    SHORTHANDED,
    EMPTY_NET,
    PENALTY_SHOT,
    SHOOTOUT,
}

data class GoalClassification(
    val kinds: List<GoalKind>,
) {
    val primary: GoalKind get() = kinds.first()

    fun swedishLabels(): List<String> = kinds.map { it.swedishLabel() }

    fun shortLabels(): List<String> = kinds.map { it.shortLabel() }
}

fun GoalKind.swedishLabel(): String = when (this) {
    GoalKind.EVEN_STRENGTH -> "Jämnt"
    GoalKind.POWER_PLAY -> "Powerplay"
    GoalKind.SHORTHANDED -> "Boxplay"
    GoalKind.EMPTY_NET -> "Tom kasse"
    GoalKind.PENALTY_SHOT -> "Straff"
    GoalKind.SHOOTOUT -> "Straffläggning"
}

fun GoalKind.shortLabel(): String = when (this) {
    GoalKind.EVEN_STRENGTH -> "ES"
    GoalKind.POWER_PLAY -> "PP"
    GoalKind.SHORTHANDED -> "SH"
    GoalKind.EMPTY_NET -> "EN"
    GoalKind.PENALTY_SHOT -> "PS"
    GoalKind.SHOOTOUT -> "SO"
}

fun classifyGoal(
    strength: String?,
    goalModifier: String?,
    periodType: String?,
): GoalClassification {
    val kinds = mutableListOf<GoalKind>()
    val period = periodType?.uppercase()
    val modifier = goalModifier?.lowercase().orEmpty()
    val str = strength?.lowercase().orEmpty()

    if (period == "SO") {
        kinds += GoalKind.SHOOTOUT
        return GoalClassification(kinds)
    }

    when (str) {
        "pp" -> kinds += GoalKind.POWER_PLAY
        "sh" -> kinds += GoalKind.SHORTHANDED
        else -> kinds += GoalKind.EVEN_STRENGTH
    }

    if (modifier.contains("empty")) {
        kinds += GoalKind.EMPTY_NET
    }
    if (modifier.contains("penalty") || modifier == "ps" || modifier.contains("penalty-shot")) {
        kinds.remove(GoalKind.EVEN_STRENGTH)
        kinds += GoalKind.PENALTY_SHOT
    }
    return GoalClassification(kinds.distinct())
}

fun scoreAfterGoal(awayScore: Int?, homeScore: Int?): String {
    val away = awayScore ?: 0
    val home = homeScore ?: 0
    return "$away–$home"
}

fun strengthFromSituation(situationCode: String?, scoringTeamIsHome: Boolean?): String? {
    if (situationCode.isNullOrBlank() || situationCode.length < 4 || scoringTeamIsHome == null) return null
    val awaySkaters = situationCode.getOrNull(1)?.digitToIntOrNull() ?: return null
    val homeSkaters = situationCode.getOrNull(2)?.digitToIntOrNull() ?: return null
    val scoring = if (scoringTeamIsHome) homeSkaters else awaySkaters
    val defending = if (scoringTeamIsHome) awaySkaters else homeSkaters
    return when {
        scoring > defending -> "pp"
        scoring < defending -> "sh"
        else -> "ev"
    }
}
