package com.observer.feature.home

import androidx.annotation.StringRes
import com.observer.core.designsystem.DomainGlyph
import com.observer.core.model.CognitiveDomain

/** One registry-backed experiment as the home hierarchy needs to present it. */
data class ExperimentDescriptor(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val domain: CognitiveDomain,
) {
    fun title(language: String): String = if (language == "en") titleEn else titleFa
}

val homeDomainOrder: List<CognitiveDomain> = listOf(
    CognitiveDomain.PERCEPTION,
    CognitiveDomain.REASONING,
    CognitiveDomain.MEMORY,
    CognitiveDomain.DECISION,
)

fun CognitiveDomain.glyph(): DomainGlyph = when (this) {
    CognitiveDomain.PERCEPTION -> DomainGlyph.PERCEPTION
    CognitiveDomain.REASONING -> DomainGlyph.REASONING
    CognitiveDomain.DECISION -> DomainGlyph.DECISION
    CognitiveDomain.MEMORY -> DomainGlyph.MEMORY
}

@StringRes
fun CognitiveDomain.titleRes(): Int = when (this) {
    CognitiveDomain.PERCEPTION -> R.string.home_perception_title
    CognitiveDomain.REASONING -> R.string.home_reasoning_title
    CognitiveDomain.DECISION -> R.string.home_decision_title
    CognitiveDomain.MEMORY -> R.string.home_memory_title
}

@StringRes
fun CognitiveDomain.descriptionRes(): Int = when (this) {
    CognitiveDomain.PERCEPTION -> R.string.home_perception_body
    CognitiveDomain.REASONING -> R.string.home_reasoning_body
    CognitiveDomain.DECISION -> R.string.home_decision_body
    CognitiveDomain.MEMORY -> R.string.home_memory_body
}

@StringRes
fun experimentDescriptionRes(id: String): Int = when (id) {
    "P01" -> R.string.home_stroop_desc
    "P02" -> R.string.home_search_desc
    "P03" -> R.string.home_detection_desc
    "P04" -> R.string.home_change_desc
    "P05" -> R.string.home_capture_desc
    "R01" -> R.string.home_baserate_desc
    "R02" -> R.string.home_bayes_desc
    "R03" -> R.string.home_confirmation_desc
    else -> R.string.home_experiment_unknown_desc
}
