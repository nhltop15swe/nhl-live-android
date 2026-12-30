package se.nhllive.domain

object PenaltyTranslations {
    private val swedish = mapOf(
        "boarding" to "boarding",
        "charging" to "charging",
        "clipping" to "clipping",
        "cross-checking" to "crosschecking",
        "delaying-game" to "fördröjning av spelet",
        "delaying-game-puck-over-glass" to "pucken över sargen",
        "delaying-game-puck-over-glass-bench" to "pucken över sargen",
        "elbowing" to "armbågstackling",
        "fighting" to "slagsmål",
        "high-sticking" to "hög klubba",
        "high-sticking-double-minor" to "hög klubba, dubbel utvisning",
        "holding" to "fasthållning",
        "holding-the-stick" to "fasthållning av klubba",
        "hooking" to "hooking",
        "interference" to "interference",
        "interference-goalkeeper" to "målvaktsinterference",
        "kneeing" to "knätackling",
        "roughing" to "roughing",
        "slashing" to "slashning",
        "tripping" to "tripping",
        "too-many-men-on-the-ice" to "för många spelare på isen",
        "unsportsmanlike-conduct" to "olämpligt uppträdande",
        "unsportsmanlike-conduct-bench" to "olämpligt uppträdande, bänken",
        "misconduct" to "misconduct",
        "game-misconduct" to "game misconduct",
        "match-penalty" to "match penalty",
        "closing-hand-on-puck" to "stängd hand om pucken",
        "throwing-stick" to "kastad klubba",
        "spearing" to "spearing",
        "butt-ending" to "butt-ending",
        "head-butting" to "skallning",
        "checking-from-behind" to "tackling bakifrån",
        "illegal-check-to-the-head" to "otillåten tackling mot huvudet",
        "instigator" to "instigator",
        "abuse-of-officials" to "förolämpning av domare",
    )

    fun translate(descKey: String?, fallback: String? = null): String {
        val key = descKey?.trim()?.lowercase().orEmpty()
        if (key.isBlank()) return fallback?.ifBlank { "Utvisning" } ?: "Utvisning"
        return swedish[key] ?: key.replace('-', ' ')
    }

    fun typeLabel(type: String?, duration: Int?): String {
        val minutes = duration ?: 0
        val kind = when (type?.uppercase()) {
            "MIN" -> if (minutes >= 4) "dubbel mindre" else "mindre"
            "MAJ" -> "större"
            "MIS" -> "misconduct"
            "MAT" -> "match penalty"
            "BEN" -> "bänk"
            "PS" -> "straff"
            else -> type?.lowercase().orEmpty()
        }
        return if (minutes > 0) "$minutes min · $kind" else kind.ifBlank { "utvisning" }
    }
}
