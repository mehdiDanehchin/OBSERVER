package com.observer.experiments.stroop

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.DesignSpec
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion
import java.security.MessageDigest

object StroopProtocol {

    const val EXPERIMENT_ID = "P01"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val CONGRUENT = "CONGRUENT"
    const val INCONGRUENT = "INCONGRUENT"

    const val PRACTICE_TRIALS = 12
    const val READINESS_TRIALS = 8
    const val MAIN_TRIALS = 120
    const val TRIALS_PER_CONDITION = 60

    private const val CANONICAL =
        "P01|1.0.0|4colors|practice=12|readiness=8|main=120|per-condition=60|max-run=3"

    val protocol: ExperimentProtocol by lazy {
        ExperimentProtocol(
            schemaVersion = 1,
            experimentId = ExperimentId(EXPERIMENT_ID),
            protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
            domain = CognitiveDomain.PERCEPTION,
            titleFa = "آزمون استروپ",
            titleEn = "Stroop Task",
            language = "fa-IR",
            design = DesignSpec(
                practiceTrialCount = PRACTICE_TRIALS,
                readinessTrialCount = READINESS_TRIALS,
                mainTrialCount = MAIN_TRIALS,
                conditionCounts = mapOf(CONGRUENT to TRIALS_PER_CONDITION, INCONGRUENT to TRIALS_PER_CONDITION),
                maxConsecutiveSameCondition = 3,
            ),
            scoring = ScoringPolicy(
                version = ScoringVersion(SCORING_VERSION),
                reactionTimeMinMs = 150.0,
                reactionTimeMaxMs = 3_000.0,
                minimumCorrectTrialsPerCondition = 10,
                bootstrapResamples = 10_000,
                confidenceLevel = 0.95,
            ),
            dossier = ScientificDossier(
                construct = "تداخل میان خواندن خودکار واژه و نام‌گذاری رنگ جوهر.",
                operationalDefinition = "تفاضل میانه زمان واکنش کوشش‌های ناهمخوان و همخوان، پس از حذف پاسخ‌های نادرست و زمان‌های واکنش خارج از بازه.",
                theoreticalBasis = "خواندن واژه خودکارتر از نام‌گذاری رنگ است، بنابراین واژه ناهمخوان پاسخ رنگ را کند می‌کند.",
                primaryReference = ScientificSource("Stroop, J. R. (1935). Studies of interference in serial verbal reactions. Journal of Experimental Psychology, 18(6), 643-662."),
                secondaryReferences = listOf(
                    ScientificSource("MacLeod, C. M. (1991). Half a century of research on the Stroop effect: An integrative review. Psychological Bulletin, 109(2), 163-203."),
                ),
                knownReliability = "پایایی آزمون-بازآزمون در ادبیات گزارش شده است؛ برای این پیاده‌سازی فارسی هنوز سنجیده نشده است.",
                knownValidity = "این پیاده‌سازی بر پایه الگوی منتشرشده است (سطح شواهد L0). اعتبارسنجی مستقل انجام نشده است.",
                limitations = listOf(
                    "یک جلسه، سنجه پایدار کنترل شناختی نیست.",
                    "نرخ نوسازی نمایشگر بر زمان واکنش اثر می‌گذارد.",
                    "نسخه فارسی نیازمند اعتبارسنجی است.",
                ),
                targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
            ),
            protocolHash = ProtocolHash(hashOf(CANONICAL)),
        )
    }

    private fun hashOf(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
