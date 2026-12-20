package com.observer.feature.runner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Persian/English resource parity for the modules that gained R01 strings.
 *
 * The unit-test working directory is the module directory, so the sibling modules are reachable
 * with a relative path. This catches a key added to one locale only, an empty translation and a
 * format-argument mismatch before a device ever sees the screen.
 */
class ResourceParityTest {

    private val pairs = listOf(
        "runner" to "src/main/res",
        "home" to "../home/src/main/res",
        "results" to "../results/src/main/res",
    )

    @Test
    fun `both locales declare the same keys with the same arguments`() {
        for ((module, resRoot) in pairs) {
            val fa = readStrings(File("$resRoot/values/strings.xml"))
            val en = readStrings(File("$resRoot/values-en/strings.xml"))
            assertTrue("$module: no Persian strings found", fa.isNotEmpty())
            assertEquals("$module: key sets differ", fa.keys, en.keys)
            for ((key, value) in fa) {
                assertTrue("$module/$key: Persian value is blank", value.isNotBlank())
                assertTrue("$module/$key: English value is blank", en.getValue(key).isNotBlank())
                assertEquals(
                    "$module/$key: format arguments differ between locales",
                    formatArgs(value),
                    formatArgs(en.getValue(key)),
                )
            }
        }
    }

    @Test
    fun `the r01 keys exist in both locales of every touched module`() {
        val required = mapOf(
            "runner" to listOf(
                "runner_reasoning_title",
                "runner_reasoning_body",
                "runner_reasoning_rule",
                "runner_reasoning_prompt",
                "runner_reasoning_option",
                "runner_reasoning_no_feedback",
            ),
            "home" to listOf("home_reasoning_start", "home_reasoning_body"),
            "results" to listOf(
                "results_r01_title",
                "results_r01_accuracy",
                "results_r01_conflicting",
                "results_r01_aligned",
                "results_r01_neglect",
                "results_r01_gap",
                "results_r01_median_rt",
                "results_r01_choice",
                "results_r01_explanations_title",
                "results_r01_flag_hash",
            ),
        )
        for ((module, resRoot) in pairs) {
            val fa = readStrings(File("$resRoot/values/strings.xml"))
            val en = readStrings(File("$resRoot/values-en/strings.xml"))
            for (key in required.getValue(module)) {
                assertTrue("$module/$key missing in values", fa.containsKey(key))
                assertTrue("$module/$key missing in values-en", en.containsKey(key))
            }
        }
    }

    @Test
    fun `r01 percent labels use one integer argument`() {
        val runner = readStrings(File("src/main/res/values/strings.xml"))
        assertEquals("%1\$d%%", runner.getValue("runner_reasoning_option"))
    }

    private fun readStrings(file: File): Map<String, String> {
        assertTrue("missing resource file: ${file.absolutePath}", file.exists())
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val out = linkedMapOf<String, String>()
        for (index in 0 until nodes.length) {
            val node = nodes.item(index)
            val name = node.attributes.getNamedItem("name")?.nodeValue ?: continue
            out[name] = node.textContent ?: ""
        }
        return out
    }

    /** The multiset of printf placeholders, so `%1$d` and `%1$s` are distinguished. */
    private fun formatArgs(value: String): List<String> =
        Regex("""%(\d+\$)?[a-zA-Z]""").findAll(value).map { it.value }.sorted().toList()
}
