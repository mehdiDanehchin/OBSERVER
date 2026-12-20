package com.observer.experiments.capture

import com.observer.core.model.CaptureItem
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * P-14 / P-15 / P-16 — the v1 capture payload contract.
 *
 * The payload is the only evidence that survives a session, so it must round-trip exactly and
 * must reject every shape of corruption instead of guessing. Validation returns stable reason
 * codes; the analysis maps them onto `inconsistentPayload`.
 */
class CapturePayloadTest {

    private val bg = 0xFF0B0F14.toInt()
    private val base = 0xFF3B82F6.toInt()
    private val dist = 0xFFE5484D.toInt()

    /** Slot centres for a 6 x 4 grid: x = (col + 0.5) / 6, y = (row + 0.5) / 4. */
    private fun at(column: Int, row: Int) = (column + 0.5f) / 6f to (row + 0.5f) / 4f

    /**
     * Structural equality with quantised coordinates. The payload stores four decimals, so a
     * decoded position can differ from the generated float by up to 5e-5; everything else
     * (counts, flags, colours, shapes, roles) must match exactly.
     */
    private fun assertLayoutEquals(expected: CaptureLayout, actual: CaptureLayout?) {
        assertNotNull(actual)
        assertEquals(expected.setSize, actual!!.setSize)
        assertEquals(expected.targetPresent, actual.targetPresent)
        assertEquals(expected.distractorPresent, actual.distractorPresent)
        assertEquals(expected.backgroundColor, actual.backgroundColor)
        assertEquals(expected.baseColor, actual.baseColor)
        assertEquals(expected.distractorColor, actual.distractorColor)
        assertEquals(expected.items.size, actual.items.size)
        expected.items.zip(actual.items).forEach { (want, got) ->
            assertEquals(want.x, got.x, 1e-3f)
            assertEquals(want.y, got.y, 1e-3f)
            assertEquals(want.shape, got.shape)
            assertEquals(want.role, got.role)
        }
    }

    private fun item(column: Int, row: Int, shape: CaptureShape, role: CaptureRole): CaptureItem {
        val (x, y) = at(column, row)
        return CaptureItem(x, y, shape, role)
    }

    /** Target at (0,0), distractor at (3,1): Chebyshev distance 3, inside the >= 2 rule. */
    private fun bothPresentLayout(): CaptureLayout = CaptureLayout(
        setSize = 9,
        targetPresent = true,
        distractorPresent = true,
        backgroundColor = bg,
        baseColor = base,
        distractorColor = dist,
        items = listOf(
            item(0, 0, CaptureShape.DIAMOND, CaptureRole.TARGET),
            item(3, 1, CaptureShape.CIRCLE, CaptureRole.DISTRACTOR),
            item(1, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(2, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(4, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(5, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(0, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(1, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(2, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
        ),
    )

    @Test
    fun payloadRoundTripsExactly() {
        val layout = bothPresentLayout()
        assertNull(layout.validate())

        val encoded = layout.encode()
        assertEquals(
            "v1|size=9|target=1|distractor=1|bg=0B0F14|base=3B82F6|dist=E5484D|" +
                "items=0.0833,0.1250,D,T;0.5833,0.3750,C,X;0.2500,0.1250,C,B;" +
                "0.4167,0.1250,C,B;0.7500,0.1250,C,B;0.9167,0.1250,C,B;" +
                "0.0833,0.3750,C,B;0.2500,0.3750,C,B;0.4167,0.3750,C,B",
            encoded,
        )

        val decoded = CaptureLayout.decode(encoded)
        assertLayoutEquals(layout, decoded)
        assertEquals(decoded, CaptureLayout.decode(decoded!!.encode()))
        assertEquals(9, decoded.setSize)
        assertEquals(true, decoded.targetPresent)
        assertEquals(true, decoded.distractorPresent)
        assertEquals(bg, decoded.backgroundColor)
        assertEquals(base, decoded.baseColor)
        assertEquals(dist, decoded.distractorColor)
        assertEquals(9, decoded.items.size)
        assertEquals(1, decoded.items.count { it.shape == CaptureShape.DIAMOND })
        assertEquals(CaptureRole.TARGET, decoded.items.single { it.shape == CaptureShape.DIAMOND }.role)
        assertEquals(1, decoded.items.count { it.role == CaptureRole.DISTRACTOR })
        assertNull(decoded.validate())
    }

    @Test
    fun allBaseTrialDecodesAndValidates() {
        val layout = CaptureLayout(
            setSize = 9,
            targetPresent = false,
            distractorPresent = false,
            backgroundColor = bg,
            baseColor = base,
            distractorColor = dist,
            items = listOf(
                item(0, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(1, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(2, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(3, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(4, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(5, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(0, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(1, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(2, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            ),
        )
        assertNull(layout.validate())
        val decoded = CaptureLayout.decode(layout.encode())
        assertLayoutEquals(layout, decoded)
        assertNull(decoded!!.validate())
    }

    @Test
    fun malformedPayloadsAreRejected() {
        val valid = bothPresentLayout().encode()

        val cases = mapOf(
            "empty" to "",
            "wrong version" to valid.replaceFirst("v1|", "v2|"),
            "missing part" to valid.substringBeforeLast("|items="),
            "wrong key order" to valid.replace("|target=1", "|targets=1"),
            "size not a number" to valid.replace("size=9", "size=nine"),
            "zero size" to valid.replace("size=9", "size=0"),
            "item count mismatch" to valid.replace(";0.4167,0.3750,C,B", ""),
            "bad x" to valid.replace("0.0833,0.1250,D,T", "x,0.1250,D,T"),
            "unknown shape" to valid.replace(",D,T", ",Q,T"),
            "unknown role" to valid.replace(",C,X", ",C,Y"),
            "bad hex colour" to valid.replace("bg=0B0F14", "bg=0B0F1"),
            "flag not boolean" to valid.replace("|target=1", "|target=2"),
            "empty item list" to valid.replace(valid.substringAfter("|items="), ""),
            "too many fields" to valid.replace("0.0833,0.1250,D,T", "0.0833,0.1250,D,T,1"),
        )
        for ((name, text) in cases) {
            assertNull("case: $name", CaptureLayout.decode(text))
        }
    }

    @Test
    fun validationRejectsInconsistentLayouts() {
        val valid = bothPresentLayout()

        fun reason(mutated: CaptureLayout): String? = mutated.validate()

        assertEquals(
            "item-count",
            reason(valid.copy(items = valid.items.drop(1))),
        )
        assertEquals(
            "target-count",
            reason(valid.copy(targetPresent = false)),
        )
        assertEquals(
            "distractor-count",
            reason(valid.copy(distractorPresent = false)),
        )
        assertEquals(
            "target-shape",
            reason(
                valid.copy(
                    items = valid.items.map {
                        if (it.role == CaptureRole.TARGET) it.copy(shape = CaptureShape.CIRCLE) else it
                    },
                ),
            ),
        )
        assertEquals(
            "distractor-shape",
            reason(
                valid.copy(
                    items = valid.items.map {
                        if (it.role == CaptureRole.DISTRACTOR) it.copy(shape = CaptureShape.DIAMOND) else it
                    },
                ),
            ),
        )
        assertEquals(
            "base-shape",
            reason(
                valid.copy(
                    items = valid.items.map {
                        if (it.role == CaptureRole.BASE && it.x == at(1, 0).first) {
                            it.copy(shape = CaptureShape.DIAMOND)
                        } else {
                            it
                        }
                    },
                ),
            ),
        )
        assertEquals(
            "position-duplicate",
            reason(
                valid.copy(
                    items = valid.items.mapIndexed { index, it ->
                        if (index == 2) it.copy(x = valid.items[0].x, y = valid.items[0].y) else it
                    },
                ),
            ),
        )
        assertEquals(
            "position-range",
            reason(
                valid.copy(
                    items = valid.items.mapIndexed { index, it ->
                        if (index == 2) it.copy(x = 1.2f) else it
                    },
                ),
            ),
        )
        assertEquals("color-equal", reason(valid.copy(distractorColor = base)))
        assertEquals("background-color", reason(valid.copy(backgroundColor = base)))

        // Target at (0,0) and distractor at (1,0): Chebyshev distance 1, below the >= 2 rule.
        // The fixture keeps every slot unique so the separation rule is the one that fires.
        val tooClose = CaptureLayout(
            setSize = 9,
            targetPresent = true,
            distractorPresent = true,
            backgroundColor = bg,
            baseColor = base,
            distractorColor = dist,
            items = listOf(
                item(0, 0, CaptureShape.DIAMOND, CaptureRole.TARGET),
                item(1, 0, CaptureShape.CIRCLE, CaptureRole.DISTRACTOR),
                item(2, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(3, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(4, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(5, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(0, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(1, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
                item(2, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            ),
        )
        assertEquals("separation", reason(tooClose))

        val offGrid = valid.copy(
            items = valid.items.map {
                if (it.role == CaptureRole.DISTRACTOR) it.copy(x = 0.31f) else it
            },
        )
        assertEquals("position-off-grid", reason(offGrid))

        assertEquals("setSize", reason(valid.copy(setSize = 8)))
    }

    @Test
    fun payloadIsStableAcrossRepeatedEncoding() {
        val layout = bothPresentLayout()
        assertEquals(layout.encode(), layout.encode())
        assertEquals(layout.encode(), CaptureLayout.decode(layout.encode())!!.encode())
    }
}
