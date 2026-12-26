package com.example.notefix.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LatexFixerTest {

    @Test
    fun fixesCapsuleManufacturingGuideIncludingLineBrokenBracket() {
        val preset = NotePresets.ALL[0]
        val result = LatexFixer.fixNotebookNote(preset.content, FixOptions())

        assertFalse(result.plainText.contains("\\("))
        assertFalse(result.plainText.contains("\\["))
        assertFalse(result.plainText.contains("\\text{"))
        assertFalse(result.plainText.contains("\\times"))
        assertFalse(result.plainText.contains("\\pm"))

        assertTrue(result.plainText.contains("g/mL"))
        assertTrue(result.plainText.contains("Fill Capacity (mg) = Tapped Density (g/mL) × Capsule Volume (mL) × 1000"))
        assertTrue(result.plainText.contains("96 ± 6"))
        assertTrue(result.plainText.contains("0.6 g/mL"))
        assertTrue(result.plainText.contains("20°C - 25°C"))
        assertEquals(1, result.stats.tablesFormatted)
        assertEquals(2, result.stats.citationsRemoved)
        assertTrue(result.stats.formulasFixed >= 10)
    }

    @Test
    fun preservesCitationMarkersWhenDisabled() {
        val preset = NotePresets.ALL[0]
        val result = LatexFixer.fixNotebookNote(preset.content, FixOptions(stripCitations = false))

        assertTrue(result.plainText.contains("[19]"))
        assertTrue(result.plainText.contains("[20]"))
        assertEquals(0, result.stats.citationsRemoved)
    }

    @Test
    fun convertsGreekBoldBlackboardAndEquilibriumArrows() {
        val input = """\(\alpha + \beta = \Delta G\), \(\mu\text{g/mL}\), \(\mathbf{C}_{max}\), \(x \in \mathbb{R}\), \(\text{D} + \text{P} \rightleftharpoons \text{DP}\)"""
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertTrue(result.plainText.contains("α + β = ΔG"))
        assertTrue(result.plainText.contains("μg/mL"))
        assertTrue(result.plainText.contains("Cₘₐₓ"))
        assertTrue(result.plainText.contains("x ∈ ℝ"))
        assertTrue(result.plainText.contains("D + P ⇌ DP"))
        assertTrue(result.html.contains("<strong>C</strong>"))
        assertTrue(result.stats.greekConverted >= 4)
    }

    @Test
    fun convertsFractionsRootsAccentsAndDegreeSymbols() {
        val input = """\[\sigma = \sqrt{\frac{\sum_{i=1}^{n}(x_i - \bar{x})^2}{n - 1}}, \quad p = \frac{1}{2}, \quad 37^\circ\text{C}\]"""
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertTrue(result.plainText.contains("σ = √"))
        assertTrue(result.plainText.contains("∑ᵢ₌₁ⁿ"))
        assertTrue(result.plainText.contains("x̄"))
        assertTrue(result.plainText.contains("½"))
        assertTrue(result.plainText.contains("37°C"))
    }

    @Test
    fun usesHtmlSupAndSubTagsInRichTextMode() {
        val input = """Water is \(H_2O\) and concentration is \(10^{-3}\text{ mol}\cdot\text{L}^{-1}\)."""
        val result = LatexFixer.fixNotebookNote(input, FixOptions(outputMode = OutputMode.RICHTEXT))

        assertTrue(result.html.contains("H<sub>2</sub>O"))
        assertTrue(result.html.contains("10<sup>-3</sup>"))
        assertTrue(result.html.contains("mol·L<sup>-1</sup>"))
    }

    @Test
    fun handlesCurrencyDollarAmountsSafely() {
        val input = """The capsule filling machine costs between $50 and $60 per batch, with tolerance $\pm 2\%$."""
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertTrue(result.plainText.contains("\$50 and \$60"))
        assertTrue(result.plainText.contains("± 2%"))
    }

    @Test
    fun parsesTabSeparatedTables() {
        val input = "Size\tEmpty Weight\tFill at \\(0.8\\text{ g/mL}\\)\n0\t\\(96 \\pm 6\\)\t544 mg\n1\t\\(76 \\pm 5\\)\t400 mg"
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertEquals(1, result.stats.tablesFormatted)
        assertTrue(result.html.contains("<table>"))
        assertTrue(result.html.contains("<th>Fill at 0.8 g/mL</th>"))
        assertTrue(result.html.contains("<td>96 ± 6</td>"))
        assertTrue(result.markdown.contains("| Size | Empty Weight | Fill at 0.8 g/mL |"))
    }

    @Test
    fun convertsChemNotation() {
        val input = """\(\ce{CO2 + H2O} \rightleftharpoons \ce{H2CO3}\)"""
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertTrue(result.plainText.contains("CO₂ + H₂O ⇌ H₂CO₃"))
    }

    @Test
    fun escapesUntrustedHtmlSafely() {
        val input = """Check <script>alert(1)</script> and \(a < b\)."""
        val result = LatexFixer.fixNotebookNote(input, FixOptions())

        assertFalse(result.html.contains("<script>"))
        assertTrue(result.html.contains("&lt;script&gt;"))
        assertTrue(result.html.contains("a &lt; b"))
    }

    @Test
    fun returnsEmptyForBlankInput() {
        val result = LatexFixer.fixNotebookNote("   \n  ", FixOptions())
        assertEquals("", result.html)
        assertEquals("", result.plainText)
        assertEquals(0, result.stats.formulasFixed)
    }

    @Test
    fun formatsGelatinShellsPreset() {
        val preset = NotePresets.ALL.first { it.id == "gelatin-shells" }
        val result = LatexFixer.fixNotebookNote(preset.content, FixOptions())

        assertTrue(result.html.contains("<h3>2. Production of Hard Gelatin Capsule Shells</h3>"))
        assertTrue(result.html.contains("<h4>A. Raw Materials &amp; Shell Composition</h4>"))
        assertFalse(result.plainText.contains("####"))

        assertTrue(result.html.contains("<ul>\n<li><strong>Gelatin</strong>"))
        assertTrue(result.html.contains("<ul>\n<li><strong>Type A Gelatin</strong>"))
        assertTrue(result.plainText.contains("• Gelatin:"))
        assertTrue(result.plainText.contains("  ◦ Type A Gelatin:"))
        assertFalse(Regex("^\\s*\\* ", RegexOption.MULTILINE).containsMatchIn(result.markdown))
        assertTrue(result.markdown.contains("- **Gelatin**:"))
        assertTrue(result.markdown.contains("  - **Type A Gelatin**:"))

        assertFalse(result.plainText.contains("\\\\("))
        assertFalse(result.plainText.contains("\\("))
        assertFalse(result.plainText.contains("\\frac"))
        assertFalse(result.plainText.contains("\\text"))
        assertTrue(result.plainText.contains("6⅔%"))
        assertTrue(result.plainText.contains("38 ± 2 millipoise"))
        assertTrue(result.plainText.contains("0.2% to 1.2%"))
        assertTrue(result.plainText.contains("(0.2%, 4:1 ratio)"))
        assertTrue(result.plainText.contains("(0.1%)"))
        assertTrue(result.plainText.contains("(up to 2%)"))
    }

    @Test
    fun supportsThreeLevelNestedLists() {
        val input = listOf(
            "1. Top step",
            "  * Sub bullet A",
            "    * Detail A1",
            "  * Sub bullet B",
            "2. Second step",
        ).joinToString("\n")

        val result = LatexFixer.fixNotebookNote(input, FixOptions())
        assertTrue(result.html.contains("<ol>"))
        assertTrue(result.html.contains("<ul>"))
        assertTrue(result.plainText.contains("1. Top step"))
        assertTrue(result.plainText.contains("  ◦ Sub bullet A"))
        assertTrue(result.plainText.contains("    ▪ Detail A1"))
        assertTrue(result.plainText.contains("  ◦ Sub bullet B"))
        assertTrue(result.plainText.contains("2. Second step"))
        assertTrue(result.markdown.contains("    - Detail A1"))
    }

    @Test
    fun supportsMarkdownBoldAndNestedStyles() {
        val input = "Regular **words to be made bold** and ***both*** and **start *mid* end** and __under__."
        val result = LatexFixer.fixNotebookNote(input, FixOptions(preserveBoldItalic = true))

        assertTrue(result.html.contains("<strong>words to be made bold</strong>"))
        assertTrue(result.html.contains("<strong><em>both</em></strong>"))
        assertTrue(result.html.contains("<strong>under</strong>"))
        assertFalse(result.plainText.contains("**"))
        assertFalse(result.plainText.contains("__"))

        val para = result.blocks.single() as NoteBlock.Paragraph
        assertTrue(para.spans.any { it.text == "words to be made bold" && it.bold })
        assertTrue(para.spans.any { it.text == "both" && it.bold && it.italic })
        assertTrue(para.spans.any { it.text == "mid" && it.bold && it.italic })
        assertTrue(para.spans.any { it.text == "under" && it.bold })
    }

    @Test
    fun convertsHtmlBreakTagsInTablesAndPreservesCodeSpans() {
        val input = """
            | Class | Conditions |
            | :--- | :--- |
            | **1.** Leaflets<br>**2.** Journals | *first*<br>*second* |
            | Code | Literal `<br>` tag |
        """.trimIndent()

        val result = LatexFixer.fixNotebookNote(input, FixOptions(preserveBoldItalic = true))
        assertTrue(result.html.contains("<strong>1.</strong> Leaflets<br><strong>2.</strong> Journals"))
        assertTrue(result.html.contains("<em>first</em><br><em>second</em>"))
        assertTrue(result.html.contains("<code>&lt;br&gt;</code>"))
        assertTrue(result.plainText.contains("1. Leaflets\n2. Journals"))
        assertTrue(result.plainText.contains("first\nsecond"))
        assertTrue(result.markdown.contains("<br>"))

        val table = result.blocks.single() as NoteBlock.Table
        val firstCell = table.rows[0][0].joinToString("") { it.text }
        assertTrue(firstCell.contains("Leaflets\n2."))
        val italicCell = table.rows[0][1]
        assertTrue(italicCell.any { it.text == "first" && it.italic })
        assertTrue(italicCell.any { it.text == "second" && it.italic })
    }

    @Test
    fun parsesHorizontalRules() {
        val input = "First\n---\nSecond\n***\nThird\n___\nFourth"
        val result = LatexFixer.fixNotebookNote(input)
        assertEquals(1, result.blocks.count { it is NoteBlock.Divider })
        assertTrue(result.html.contains("<hr>"))
        assertTrue(result.markdown.contains("\n---\n"))
        assertFalse(result.blocks.any { it is NoteBlock.Paragraph && it.spans.joinToString("") { s -> s.text } == "---" })
    }
}
