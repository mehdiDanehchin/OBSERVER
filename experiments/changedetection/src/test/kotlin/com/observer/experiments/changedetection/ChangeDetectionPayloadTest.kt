package com.observer.experiments.changedetection

import com.observer.core.model.ChangeDetectionItem
import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.ChangeDetectionPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Payload format v2 (palette in the record) and its v1 backward compatibility. */
class ChangeDetectionPayloadTest {

    private fun layout(
        size: Int = 4,
        changed: Boolean = true,
        changeIndex: Int = 0,
        palette: List<Int> = ChangeDetectionPalette.DEFAULT,
    ): ChangeDetectionLayout {
        val sample = List(size) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, i) }
        val test = sample.toMutableList()
        if (changed) test[changeIndex] = ChangeDetectionItem(sample[changeIndex].x, 0.5f, size)
        return ChangeDetectionLayout(size, changed, if (changed) changeIndex else -1, sample, test, palette)
    }

    @Test
    fun v2RoundTripKeepsColoursAndPalette() {
        val original = layout(size = 6)
        val encoded = original.encode()
        assertEquals("v2", encoded.substringBefore('|'))
        val decoded = ChangeDetectionLayout.decode(encoded)
        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals(ChangeDetectionPalette.DEFAULT, decoded!!.palette)
        assertNull(decoded.validate(ChangeDetectionProtocol.SET_SIZES.toSet()))
    }

    @Test
    fun customPaletteSurvivesTheRoundTrip() {
        val custom = listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFFFFFF00.toInt())
        val original = ChangeDetectionLayout(
            setSize = 4,
            changed = false,
            changeIndex = -1,
            sample = List(4) { ChangeDetectionItem(it * 0.1f, 0.2f, it) },
            test = List(4) { ChangeDetectionItem(it * 0.1f, 0.2f, it) },
            palette = custom,
        )
        val decoded = ChangeDetectionLayout.decode(original.encode())!!
        assertEquals(custom, decoded.palette)
        assertEquals(original, decoded)
    }

    @Test
    fun paletteHexConversionIsExact() {
        for (argb in ChangeDetectionPalette.DEFAULT) {
            val hex = ChangeDetectionPalette.toHex(argb)
            assertEquals(6, hex.length)
            assertEquals(argb, ChangeDetectionPalette.parseHex(hex))
        }
        assertNull(ChangeDetectionPalette.parseHex("XYZ123"))
        assertNull(ChangeDetectionPalette.parseHex("12345"))
    }

    @Test
    fun v1PayloadDecodesWithTheDefaultPalette() {
        val v1 = "v1|size=4|changed=1|changeIndex=0|" +
            "sample=0.1000,0.5000,0;0.2000,0.5000,1;0.3000,0.5000,2;0.4000,0.5000,3|" +
            "test=0.1000,0.5000,8;0.2000,0.5000,1;0.3000,0.5000,2;0.4000,0.5000,3"
        val decoded = ChangeDetectionLayout.decode(v1)
        assertNotNull(decoded)
        assertEquals(ChangeDetectionPalette.DEFAULT, decoded!!.palette)
        assertEquals(true, decoded.changed)
        assertEquals(0, decoded.changeIndex)
        assertNull(decoded.validate(ChangeDetectionProtocol.SET_SIZES.toSet()))
        // Re-encoding upgrades the record to v2 without losing the stimulus.
        assertEquals("v2", decoded.encode().substringBefore('|'))
        assertEquals(decoded, ChangeDetectionLayout.decode(decoded.encode()))
    }

    @Test
    fun malformedPayloadsAreRejected() {
        assertNull(ChangeDetectionLayout.decode(""))
        assertNull(ChangeDetectionLayout.decode("v1|size=4"))
        assertNull(ChangeDetectionLayout.decode("v3|size=4|changed=1|changeIndex=0|sample=|test="))
        assertNull(ChangeDetectionLayout.decode("v2|size=4|changed=1|changeIndex=0|palette=XYZ123|sample=0.1,0.5,0|test=0.1,0.5,0"))
        // Colour index outside the declared palette.
        assertNull(
            ChangeDetectionLayout.decode(
                "v1|size=1|changed=0|changeIndex=-1|sample=0.1000,0.5000,9|test=0.1000,0.5000,9",
            ),
        )
    }

    @Test
    fun validateAcceptsConsistentRecords() {
        assertNull(layout(changed = true).validate(ChangeDetectionProtocol.SET_SIZES.toSet()))
        assertNull(layout(changed = false).validate(ChangeDetectionProtocol.SET_SIZES.toSet()))
    }

    @Test
    fun validateDetectsConditionInconsistencies() {
        // changeIndex outside the array.
        val badIndex = ChangeDetectionLayout(
            4, true, 7, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
        )
        assertEquals("change-index", badIndex.validate())

        // No-change payload that nonetheless differs.
        val unexpected = ChangeDetectionLayout(
            4, false, -1, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(4) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, if (i == 2) 8 else i) },
        )
        assertEquals("unexpected-change", unexpected.validate())

        // Two changed colours in one change trial.
        val twoChanges = ChangeDetectionLayout(
            4, true, 0, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(4) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, if (i == 0 || i == 3) 8 else i) },
        )
        assertEquals("change-count", twoChanges.validate())

        // A new colour that already exists elsewhere in the sample.
        val reused = ChangeDetectionLayout(
            4, true, 0, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(4) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, if (i == 0) 1 else i) },
        )
        assertEquals("change-reuses-color", reused.validate())
    }

    @Test
    fun validateDetectsStructuralInconsistencies() {
        val movedPositions = ChangeDetectionLayout(
            4, false, -1, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(4) { ChangeDetectionItem(it * 0.1f, 0.6f, it) },
        )
        assertEquals("positions", movedPositions.validate())

        val wrongCount = ChangeDetectionLayout(
            4, false, -1, List(3) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            List(3) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
        )
        assertEquals("item-count", wrongCount.validate())

        val duplicates = ChangeDetectionLayout(
            4, false, -1, List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, if (it == 3) 2 else it) },
            List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, if (it == 3) 2 else it) },
        )
        assertEquals("duplicate-colors", duplicates.validate())

        // A size the protocol never generates is inconsistent at the protocol level.
        assertEquals(
            "setSize-not-in-protocol",
            layout(size = 5, changed = false).validate(ChangeDetectionProtocol.SET_SIZES.toSet()),
        )
    }
}
