package com.observer.experiments.capture

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.CaptureItem
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec

/**
 * Builds the complete P05 trial list before the first trial.
 *
 * Deterministic: the same protocol and seed always produce the same list, because every random
 * decision comes from one [CapturePrng] stream consumed in a fixed order. The generator owns the
 * run limits, because `ExperimentEngine.validateTrials` checks block counts and cell counts only.
 *
 * Constraints enforced here, and never relaxed:
 *  - 12 practice (3/cell), 8 readiness (2/cell), 120 main (30/cell);
 *  - at most `maxConsecutiveSameCondition` identical cells in a row;
 *  - at most `targetStateMaxRun` / `distractorStateMaxRun` identical states in a row;
 *  - nine unique slots out of the 6 x 4 grid;
 *  - target and distractor at least `positionMinSeparation` slots apart (Chebyshev) when both
 *    are present.
 *
 * If a constraint cannot be satisfied the generator throws; it never relaxes one.
 */
class CaptureTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        val setSize = CaptureProtocol.setSize(protocol)
        require(setSize == CaptureLayout.SET_SIZE) {
            "protocol setSize $setSize does not match the payload contract ${CaptureLayout.SET_SIZE}"
        }
        val minSeparation = CaptureProtocol.positionMinSeparation(protocol)
        require(minSeparation >= 0) { "positionMinSeparation must be >= 0" }

        val design = protocol.design
        val maxCellRun = design.maxConsecutiveSameCondition
        require(maxCellRun >= 1) { "maxConsecutiveSameCondition must be >= 1" }
        val maxTargetRun = CaptureProtocol.targetStateMaxRun(protocol)
        val maxDistractorRun = CaptureProtocol.distractorStateMaxRun(protocol)
        require(maxTargetRun >= 1 && maxDistractorRun >= 1) { "state run limits must be >= 1" }

        val mainPerCell = mainCounts(protocol)
        val practicePerCell = design.practiceTrialCount / CaptureProtocol.CONDITIONS.size
        val readinessPerCell = design.readinessTrialCount / CaptureProtocol.CONDITIONS.size
        require(practicePerCell * CaptureProtocol.CONDITIONS.size == design.practiceTrialCount) {
            "practiceTrialCount ${design.practiceTrialCount} is not divisible by 4 cells"
        }
        require(readinessPerCell * CaptureProtocol.CONDITIONS.size == design.readinessTrialCount) {
            "readinessTrialCount ${design.readinessTrialCount} is not divisible by 4 cells"
        }
        require(practicePerCell > 0 && readinessPerCell > 0) { "practice and readiness need >= 1 trial per cell" }

        val prng = CapturePrng(seed)
        val colours = Colours(
            background = CaptureProtocol.backgroundColor(protocol),
            base = CaptureProtocol.baseColor(protocol),
            distractor = CaptureProtocol.distractorColor(protocol),
        )
        val targetShape = targetShape(protocol)
        val slots = CaptureProtocol.slotCenterFractions(CaptureLayout.GRID_COLUMNS, CaptureLayout.GRID_ROWS)

        val plan = listOf(
            BlockPlan(TrialBlock.PRACTICE, practiceCounts(practicePerCell), practicePerCell),
            BlockPlan(TrialBlock.READINESS, practiceCounts(readinessPerCell), readinessPerCell),
            BlockPlan(TrialBlock.MAIN, mainPerCell, mainPerCell.values.first()),
        )

        val trials = ArrayList<TrialSpec>(design.practiceTrialCount + design.readinessTrialCount + design.mainTrialCount)
        var index = 0
        for (block in plan) {
            val conditions = buildSequence(
                counts = block.counts,
                maxCellRun = maxCellRun,
                maxTargetRun = maxTargetRun,
                maxDistractorRun = maxDistractorRun,
                prng = prng,
            )
            for (condition in conditions) {
                val hasTarget = CaptureProtocol.targetPresent(condition)
                val hasDistractor = CaptureProtocol.distractorPresent(condition)
                val layout = buildLayout(
                    hasTarget = hasTarget,
                    hasDistractor = hasDistractor,
                    colours = colours,
                    targetShape = targetShape,
                    slots = slots,
                    minSeparation = minSeparation,
                    prng = prng,
                )
                val validation = layout.validate()
                check(validation == null) { "generated an invalid layout: $validation" }
                trials += TrialSpec(
                    index = index++,
                    block = block.block,
                    condition = condition,
                    stimulus = Stimulus(
                        word = "",
                        ink = InkColor.RED,
                        capture = layout,
                    ),
                    correctAnswer = if (hasTarget) CaptureProtocol.RESPONSE_PRESENT else CaptureProtocol.RESPONSE_ABSENT,
                )
            }
        }
        return trials
    }

    private data class BlockPlan(
        val block: TrialBlock,
        val counts: Map<String, Int>,
        val perCell: Int,
    )

    private data class Colours(
        val background: Int,
        val base: Int,
        val distractor: Int,
    )

    private fun mainCounts(protocol: ExperimentProtocol): Map<String, Int> {
        val counts = protocol.design.conditionCounts
        val missing = CaptureProtocol.CONDITIONS.filter { counts[it] == null }
        require(missing.isEmpty()) { "protocol is missing condition counts for $missing" }
        val total = CaptureProtocol.CONDITIONS.sumOf { counts.getValue(it) }
        require(total == protocol.design.mainTrialCount) {
            "condition counts sum to $total but mainTrialCount is ${protocol.design.mainTrialCount}"
        }
        require(CaptureProtocol.CONDITIONS.all { counts.getValue(it) > 0 }) { "every cell needs >= 1 trial" }
        return CaptureProtocol.CONDITIONS.associateWith { counts.getValue(it) }
    }

    private fun practiceCounts(perCell: Int): Map<String, Int> =
        CaptureProtocol.CONDITIONS.associateWith { perCell }

    /**
     * Builds a condition sequence satisfying all three run limits.
     *
     * Greedy with a deterministic retry: candidates that would break a run limit are excluded,
     * and one is drawn from the rest. A dead end restarts the construction with the same stream
     * (so the result stays deterministic), and exhausting the retries throws instead of quietly
     * dropping a constraint.
     */
    private fun buildSequence(
        counts: Map<String, Int>,
        maxCellRun: Int,
        maxTargetRun: Int,
        maxDistractorRun: Int,
        prng: CapturePrng,
    ): List<String> {
        val total = counts.values.sum()
        repeat(MAX_SEQUENCE_ATTEMPTS) {
            val remaining = counts.toMutableMap()
            val sequence = ArrayList<String>(total)
            var previous: String? = null
            var cellRun = 0
            var targetRun = 0
            var distractorRun = 0
            var targetState = false
            var distractorState = false

            while (sequence.size < total) {
                val candidates = CaptureProtocol.CONDITIONS.filter { condition ->
                    val left = remaining.getValue(condition)
                    if (left <= 0) return@filter false
                    val sameCell = condition == previous
                    if (sameCell && cellRun + 1 > maxCellRun) return@filter false
                    val cellTarget = CaptureProtocol.targetPresent(condition)
                    if (cellTarget == targetState && targetRun + 1 > maxTargetRun) return@filter false
                    val cellDistractor = CaptureProtocol.distractorPresent(condition)
                    if (cellDistractor == distractorState && distractorRun + 1 > maxDistractorRun) return@filter false
                    true
                }
                if (candidates.isEmpty()) return@repeat
                val chosen = candidates[prng.nextIntBounded(candidates.size)]
                remaining[chosen] = remaining.getValue(chosen) - 1

                val chosenTarget = CaptureProtocol.targetPresent(chosen)
                val chosenDistractor = CaptureProtocol.distractorPresent(chosen)
                cellRun = if (chosen == previous) cellRun + 1 else 1
                targetRun = if (sequence.isNotEmpty() && chosenTarget == targetState) targetRun + 1 else 1
                distractorRun = if (sequence.isNotEmpty() && chosenDistractor == distractorState) distractorRun + 1 else 1
                targetState = chosenTarget
                distractorState = chosenDistractor
                previous = chosen
                sequence += chosen
            }
            if (sequence.size == total) return sequence
        }
        throw IllegalStateException(
            "cannot place ${counts.values.sum()} trials within the approved run limits " +
                "(cell=$maxCellRun, target=$maxTargetRun, distractor=$maxDistractorRun)",
        )
    }

    private fun buildLayout(
        hasTarget: Boolean,
        hasDistractor: Boolean,
        colours: Colours,
        targetShape: CaptureShape,
        slots: List<Pair<Float, Float>>,
        minSeparation: Int,
        prng: CapturePrng,
    ): CaptureLayout {
        val slotIndices = (slots.indices).toMutableList()
        prng.shuffle(slotIndices)

        var targetSlot: Int? = null
        var distractorSlot: Int? = null
        var cursor = 0
        if (hasTarget) targetSlot = slotIndices[cursor++]
        if (hasDistractor) {
            val reference = targetSlot
            distractorSlot = if (reference == null) {
                slotIndices[cursor++]
            } else {
                val found = slotIndices.drop(cursor).firstOrNull { candidate ->
                    chebyshev(reference, candidate) >= minSeparation
                }
                if (found == null) {
                    // The grid always has room, but never relax the constraint silently.
                    throw IllegalStateException("no slot satisfies minSeparation=$minSeparation")
                }
                slotIndices.remove(found)
                found
            }
        }

        val chosen = buildList {
            targetSlot?.let { add(it) }
            distractorSlot?.let { add(it) }
            for (slot in slotIndices) {
                if (size == CaptureLayout.SET_SIZE) break
                if (slot == targetSlot || slot == distractorSlot) continue
                add(slot)
            }
        }.sorted()

        check(chosen.size == CaptureLayout.SET_SIZE) {
            "grid has ${chosen.size} usable slots, need ${CaptureLayout.SET_SIZE}"
        }

        val items = chosen.map { slot ->
            val (x, y) = slots[slot]
            when (slot) {
                targetSlot -> CaptureItem(x, y, targetShape, CaptureRole.TARGET)
                distractorSlot -> CaptureItem(x, y, CaptureShape.CIRCLE, CaptureRole.DISTRACTOR)
                else -> CaptureItem(x, y, CaptureShape.CIRCLE, CaptureRole.BASE)
            }
        }

        return CaptureLayout(
            setSize = CaptureLayout.SET_SIZE,
            targetPresent = hasTarget,
            distractorPresent = hasDistractor,
            backgroundColor = colours.background,
            baseColor = colours.base,
            distractorColor = colours.distractor,
            items = items,
        )
    }

    private fun chebyshev(first: Int, second: Int): Int {
        val firstColumn = first % CaptureLayout.GRID_COLUMNS
        val firstRow = first / CaptureLayout.GRID_COLUMNS
        val secondColumn = second % CaptureLayout.GRID_COLUMNS
        val secondRow = second / CaptureLayout.GRID_COLUMNS
        return maxOf(
            kotlin.math.abs(firstColumn - secondColumn),
            kotlin.math.abs(firstRow - secondRow),
        )
    }

    private fun targetShape(protocol: ExperimentProtocol): CaptureShape {
        val raw = protocol.design.parameters["targetShape"]
            ?: error("protocol ${protocol.protocolVersion.value} has no targetShape parameter")
        return when (raw) {
            "DIAMOND" -> CaptureShape.DIAMOND
            "CIRCLE" -> CaptureShape.CIRCLE
            else -> error("unsupported targetShape '$raw'")
        }
    }

    private companion object {
        const val MAX_SEQUENCE_ATTEMPTS = 64
    }
}
