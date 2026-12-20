package com.observer.core.model

/**
 * One evidence option in an R03 confirmation-bias scenario.
 *
 * The option is offered to the participant as a neutral source to inspect ([labelFa] /
 * [labelEn]); the finding is what is learned after selecting it. [direction] and [strength]
 * are properties of the authored scenario and are never shown on the option itself: the four
 * options of a scenario are equally accessible and worded so that the direction cannot be read
 * from the interface. [direction] is relative to the scenario's hypothesis, and [strength] is
 * the independently authored diagnostic value (strong or weak), balanced within each direction.
 */
data class ConfirmationEvidenceOption(
    val id: String,
    val direction: String,
    val strength: String,
    val labelFa: String,
    val labelEn: String,
    val findingFa: String,
    val findingEn: String,
) {
    init {
        require(id.matches(Regex("^[a-z][a-z0-9]*$"))) { "option id must be a short slug" }
        require(direction == DIRECTION_CONFIRMING || direction == DIRECTION_DISCONFIRMING) {
            "unknown evidence direction $direction"
        }
        require(strength == STRENGTH_STRONG || strength == STRENGTH_WEAK) {
            "unknown evidence strength $strength"
        }
        require(labelFa.isNotBlank() && labelEn.isNotBlank()) { "option label must not be blank" }
        require(findingFa.isNotBlank() && findingEn.isNotBlank()) { "finding must not be blank" }
    }

    fun label(language: String): String = if (language == "en") labelEn else labelFa

    fun finding(language: String): String = if (language == "en") findingEn else findingFa

    val isConfirming: Boolean get() = direction == DIRECTION_CONFIRMING

    val isStrong: Boolean get() = strength == STRENGTH_STRONG

    /** Signed diagnostic weight: +2 strong confirming, +1 weak confirming, and negative for disconfirming. */
    val signedStrength: Int
        get() {
            val magnitude = if (isStrong) 2 else 1
            return if (isConfirming) magnitude else -magnitude
        }

    companion object {
        const val DIRECTION_CONFIRMING = "CONFIRMING"
        const val DIRECTION_DISCONFIRMING = "DISCONFIRMING"
        const val STRENGTH_STRONG = "STRONG"
        const val STRENGTH_WEAK = "WEAK"
    }
}

/**
 * One trial of an R03 scenario.
 *
 * A scenario is presented as a fixed sequence of phases: `INITIAL` confidence, then for each
 * selection round a `SELECT` trial followed by an `EVAL` trial, then `FINAL` confidence.
 * Every trial of the scenario carries the full option set so the runner can show the
 * hypothesis, the remaining neutral options, the finding of the option just chosen, and the
 * final summary without any hidden state. Nothing in the trial says which option is
 * confirming or how strong it is: the participant only sees neutral labels and findings.
 */
data class ConfirmationTrial(
    val scenarioId: String,
    val scenarioVersion: Int,
    val phase: String,
    /** 0 for [PHASE_INITIAL] and [PHASE_FINAL]; 1..budget for [PHASE_SELECT] and [PHASE_EVAL]. */
    val round: Int,
    val budget: Int,
    val hypothesisFa: String,
    val hypothesisEn: String,
    val alternativeFa: String,
    val alternativeEn: String,
    val contextFa: String,
    val contextEn: String,
    val options: List<ConfirmationEvidenceOption>,
) {
    init {
        require(scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) { "scenario id must be a slug" }
        require(scenarioVersion >= 1) { "scenario version must be >= 1" }
        require(
            phase == PHASE_INITIAL || phase == PHASE_SELECT || phase == PHASE_EVAL || phase == PHASE_FINAL,
        ) { "unknown phase $phase" }
        require(budget in 1..4) { "selection budget must be 1..4" }
        require(round in 0..budget) { "round must be within the budget" }
        require((phase == PHASE_SELECT || phase == PHASE_EVAL) == (round in 1..budget)) {
            "select/evaluate rounds are 1..budget; confidence rounds are 0"
        }
        require(hypothesisFa.isNotBlank() && hypothesisEn.isNotBlank()) { "hypothesis must not be blank" }
        require(alternativeFa.isNotBlank() && alternativeEn.isNotBlank()) { "alternative must not be blank" }
        require(contextFa.isNotBlank() && contextEn.isNotBlank()) { "context must not be blank" }
        require(options.size in 2..6) { "a scenario needs 2..6 evidence options" }
        require(options.map { it.id }.distinct().size == options.size) { "option ids must be unique" }
        require(options.any { it.isConfirming } && options.any { !it.isConfirming }) {
            "a scenario needs both confirming and disconfirming options"
        }
    }

    fun hypothesis(language: String): String = if (language == "en") hypothesisEn else hypothesisFa

    fun alternative(language: String): String = if (language == "en") alternativeEn else alternativeFa

    fun context(language: String): String = if (language == "en") contextEn else contextFa

    fun option(id: String): ConfirmationEvidenceOption? = options.firstOrNull { it.id == id }

    /** The compact, ASCII-only persisted form. Contains no display text. */
    fun payload(): ConfirmationPayload = ConfirmationPayload(
        scenarioId = scenarioId,
        scenarioVersion = scenarioVersion,
        phase = phase,
        round = round,
        budget = budget,
        options = options.map {
            ConfirmationPayloadOption(id = it.id, direction = it.direction, strength = it.strength)
        },
    )

    companion object {
        const val PHASE_INITIAL = "INITIAL"
        const val PHASE_SELECT = "SELECT"
        const val PHASE_EVAL = "EVAL"
        const val PHASE_FINAL = "FINAL"
    }
}

/** The persisted identity of one option: no wording, only what the analysis needs. */
data class ConfirmationPayloadOption(
    val id: String,
    val direction: String,
    val strength: String,
)

/**
 * The persisted form of one R03 trial (`v1`).
 *
 * Format:
 * `v1|scenario=<slug>|ver=<n>|phase=<P>|round=<r>|budget=<b>|opts=<id:CS,id:DW,...>`
 *
 * The two-character option code is direction (`C`/`D`) followed by strength (`S`/`W`). The
 * payload is self-contained: the analysis can rebuild the available confirming and
 * disconfirming opportunities, the strength of each selected option and the phase of the
 * trial from this record alone. Which option was selected is the response's own answer, and
 * the evaluation of that option is the answer to the following `EVAL` trial of the same
 * scenario, so an exported session can be audited without the app.
 */
data class ConfirmationPayload(
    val scenarioId: String,
    val scenarioVersion: Int,
    val phase: String,
    val round: Int,
    val budget: Int,
    val options: List<ConfirmationPayloadOption>,
) {
    fun encode(): String = "v1" +
        "|scenario=$scenarioId" +
        "|ver=$scenarioVersion" +
        "|phase=$phase" +
        "|round=$round" +
        "|budget=$budget" +
        "|opts=${options.joinToString(",") { "${it.id}:${code(it.direction, it.strength)}" }}"

    companion object {
        fun decode(text: String): ConfirmationPayload? {
            if (!text.startsWith("v1|")) return null
            val parts = text.split('|')
            if (parts.size != 7) return null
            if (!parts[1].startsWith("scenario=")) return null
            if (!parts[2].startsWith("ver=")) return null
            if (!parts[3].startsWith("phase=")) return null
            if (!parts[4].startsWith("round=")) return null
            if (!parts[5].startsWith("budget=")) return null
            if (!parts[6].startsWith("opts=")) return null

            val scenarioId = parts[1].removePrefix("scenario=")
            if (!scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) return null
            val version = parts[2].removePrefix("ver=").toIntOrNull() ?: return null
            if (version < 1) return null
            val phase = parts[3].removePrefix("phase=")
            if (phase != ConfirmationTrial.PHASE_INITIAL &&
                phase != ConfirmationTrial.PHASE_SELECT &&
                phase != ConfirmationTrial.PHASE_EVAL &&
                phase != ConfirmationTrial.PHASE_FINAL
            ) {
                return null
            }
            val round = parts[4].removePrefix("round=").toIntOrNull() ?: return null
            val budget = parts[5].removePrefix("budget=").toIntOrNull() ?: return null
            if (budget !in 1..4) return null
            if (round !in 0..budget) return null
            if ((phase == ConfirmationTrial.PHASE_SELECT || phase == ConfirmationTrial.PHASE_EVAL) !=
                (round in 1..budget)
            ) {
                return null
            }

            val raw = parts[6].removePrefix("opts=")
            if (raw.isBlank()) return null
            val options = mutableListOf<ConfirmationPayloadOption>()
            for (item in raw.split(',')) {
                val fields = item.split(':')
                if (fields.size != 2) return null
                val id = fields[0]
                if (!id.matches(Regex("^[a-z][a-z0-9]*$"))) return null
                val code = fields[1]
                if (code.length != 2) return null
                val direction = when (code[0]) {
                    'C' -> ConfirmationEvidenceOption.DIRECTION_CONFIRMING
                    'D' -> ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING
                    else -> return null
                }
                val strength = when (code[1]) {
                    'S' -> ConfirmationEvidenceOption.STRENGTH_STRONG
                    'W' -> ConfirmationEvidenceOption.STRENGTH_WEAK
                    else -> return null
                }
                options += ConfirmationPayloadOption(id = id, direction = direction, strength = strength)
            }
            if (options.map { it.id }.distinct().size != options.size) return null
            if (options.size != 4) return null
            val confirming = options.filter { it.direction == ConfirmationEvidenceOption.DIRECTION_CONFIRMING }
            val disconfirming = options.filter { it.direction == ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING }
            if (confirming.size != 2 || disconfirming.size != 2) return null
            for (side in listOf(confirming, disconfirming)) {
                if (side.count { it.strength == ConfirmationEvidenceOption.STRENGTH_STRONG } != 1) return null
                if (side.count { it.strength == ConfirmationEvidenceOption.STRENGTH_WEAK } != 1) return null
            }

            return ConfirmationPayload(
                scenarioId = scenarioId,
                scenarioVersion = version,
                phase = phase,
                round = round,
                budget = budget,
                options = options,
            )
        }

        private fun code(direction: String, strength: String): String =
            (if (direction == ConfirmationEvidenceOption.DIRECTION_CONFIRMING) "C" else "D") +
                (if (strength == ConfirmationEvidenceOption.STRENGTH_STRONG) "S" else "W")
    }
}
