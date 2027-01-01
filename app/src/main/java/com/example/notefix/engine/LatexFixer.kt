package com.example.notefix.engine

object LatexFixer {

    private const val S_SUP_OPEN = "\u0001SUP\u0002"
    private const val S_SUP_CLOSE = "\u0001/SUP\u0002"
    private const val S_SUB_OPEN = "\u0001SUB\u0002"
    private const val S_SUB_CLOSE = "\u0001/SUB\u0002"
    private const val S_B_OPEN = "\u0001B\u0002"
    private const val S_B_CLOSE = "\u0001/B\u0002"
    private const val S_I_OPEN = "\u0001I\u0002"
    private const val S_I_CLOSE = "\u0001/I\u0002"
    private const val S_BR = "\u0001BR\u0002"

    private val SENTINEL_REGEX = Regex("\u0001(?:(?:/?(?:SUP|SUB|B|I))|BR)\u0002")
    private val HTML_BR_REGEX = Regex("[ \\t]*<br\\s*/?>([ \\t]*)", RegexOption.IGNORE_CASE)
    private val CMD_REGEX = Regex("^([a-zA-Z]+)")
    private val SINGLE_CMD_REGEX = Regex("^\\\\([a-zA-Z]+|[^a-zA-Z])")
    private val GREEK_NEXT_SINGLE_REGEX = Regex("^[A-Za-z](?:\\b|_|\\^|\\s|$|[^a-zA-Z])")
    private val GREEK_NEXT_STOPWORDS_REGEX = Regex("^(and|or|is|in|of|to|at|as|by|for|vs|if|where)\\b", RegexOption.IGNORE_CASE)
    private val CURRENCY_REGEX = Regex("\\s+(and|to|or|for|in|at|per|on|of|the|with)\\s+", RegexOption.IGNORE_CASE)
    private val CITATION_REGEX = Regex(" ?\\[\\d+(?:\\s*[,–-]\\s*\\d+)*\\]")
    private val BARE_CMD_REGEX = Regex("\\\\(alpha|beta|gamma|delta|Delta|epsilon|varepsilon|theta|lambda|mu|pi|rho|sigma|Sigma|tau|phi|varphi|chi|psi|omega|Omega|times|pm|mp|div|leq|geq|neq|approx|rightarrow|rightleftharpoons)\\b")
    private val MD_SEP_REGEX = Regex("^\\|?(\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?$")
    private val BLOCK_BRACKET_COLLAPSE = Regex("\\\\\\[([\\s\\S]*?)\\\\\\]")
    private val BLOCK_DOLLAR_COLLAPSE = Regex("\\$\\$([\\s\\S]*?)\\$\\$")
    private val BLOCK_BRACKET_LINE = Regex("^\\\\\\[([\\s\\S]+)\\\\\\]$")
    private val BLOCK_DOLLAR_LINE = Regex("^\\$\\$([\\s\\S]+)\\$\\$$")
    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.+)$")
    private val HR_REGEX = Regex("^---$")
    private val IMAGE_MD_REGEX = Regex("^!\\[([^\\]]*)\\]\\(([^)\\s]+)\\)(?:\\{([^}]*)\\})?$")
    private val OUTER_BOLD_REGEX = Regex("^\\*\\*([^*][\\s\\S]*?)\\*\\*$")
    private val UL_REGEX = Regex("^[-*•◦▪]\\s+(.+)$")
    private val OL_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
    private val INLINE_CODE_REGEX = Regex("`([^`]+)`")
    private val INLINE_BOLD_ITALIC_REGEX = Regex("\\*\\*\\*(\\S(?:[^\\n]*?\\S)?)\\*\\*\\*")
    private val INLINE_BOLD_REGEX = Regex("\\*\\*(\\S(?:[^\\n]*?\\S)?)\\*\\*")
    private val INLINE_BOLD_UNDERSCORE_REGEX = Regex("(?<!\\w)__(\\S(?:[^\\n]*?\\S)?)__(?!\\w)")
    private val INLINE_ITALIC_REGEX = Regex("(^|[\\s(\\[\u0002])\\*(\\S(?:[^*\\n]*?\\S)?)\\*(?=[\\s).,;:!?\\]—–\u0001\\-]|$)")
    private val LEADING_WS_REGEX = Regex("^(\\s*)")

    private class MutableStats {
        var formulasFixed = 0
        var greekConverted = 0
        var symbolsConverted = 0
        var tablesFormatted = 0
        var citationsRemoved = 0

        fun freeze() = FixStats(
            formulasFixed = formulasFixed,
            greekConverted = greekConverted,
            symbolsConverted = symbolsConverted,
            tablesFormatted = tablesFormatted,
            citationsRemoved = citationsRemoved,
        )
    }

    private data class GroupResult(val content: String, val nextIndex: Int)
    private data class OptionalBracketResult(val content: String?, val nextIndex: Int)
    private data class Segment(val kind: String, val value: String)
    private data class ListFrame(val type: String, val indent: Int, var hasOpenItem: Boolean)

    private fun escapeHtml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun toUnicodeScript(text: String, map: Map<Char, String>): String? {
        val sb = StringBuilder()
        for (ch in text) {
            if (ch == ' ') {
                sb.append(' ')
                continue
            }
            val mapped = map[ch] ?: return null
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun readGroup(input: String, startIndex: Int): GroupResult {
        var i = startIndex
        while (i < input.length && input[i] == ' ') i++
        if (i >= input.length) return GroupResult("", i)

        if (input[i] == '{') {
            var depth = 0
            var j = i
            while (j < input.length) {
                if (input[j] == '\\' && j + 1 < input.length) {
                    j += 2
                    continue
                }
                if (input[j] == '{') {
                    depth++
                } else if (input[j] == '}') {
                    depth--
                    if (depth == 0) {
                        return GroupResult(input.substring(i + 1, j), j + 1)
                    }
                }
                j++
            }
            return GroupResult(input.substring(i + 1), input.length)
        }

        if (input[i] == '\\') {
            val match = SINGLE_CMD_REGEX.find(input.substring(i))
            if (match != null) {
                return GroupResult(match.value, i + match.value.length)
            }
        }
        return GroupResult(input[i].toString(), i + 1)
    }

    private fun readOptionalBracket(input: String, startIndex: Int): OptionalBracketResult {
        var i = startIndex
        while (i < input.length && input[i] == ' ') i++
        if (i >= input.length || input[i] != '[') {
            return OptionalBracketResult(null, startIndex)
        }
        var depth = 0
        var j = i
        while (j < input.length) {
            if (input[j] == '[') {
                depth++
            } else if (input[j] == ']') {
                depth--
                if (depth == 0) {
                    return OptionalBracketResult(input.substring(i + 1, j), j + 1)
                }
            }
            j++
        }
        return OptionalBracketResult(null, startIndex)
    }

    private fun preprocessChem(expr: String): String {
        var out = expr
            .replace(Regex("<=>|<-->"), " ⇌ ")
            .replace("->", " → ")
            .replace("<-", " ← ")

        out = out.replace(Regex("([A-Za-z)\\]])(\\d+)")) { m ->
            "${m.groupValues[1]}_{${m.groupValues[2]}}"
        }
        out = out.replace(Regex("([A-Za-z0-9}\\]])(\\d*[+-])(?=\\s|$|[),])")) { m ->
            "${m.groupValues[1]}^{${m.groupValues[2]}}"
        }
        return out
    }

    private fun convertLatexExpression(
        raw: String,
        options: FixOptions,
        stats: MutableStats,
        useHtmlScripts: Boolean,
        useHtmlStyles: Boolean,
    ): String {
        fun parse(expr: String): String {
            val out = StringBuilder()
            var idx = 0

            while (idx < expr.length) {
                val ch = expr[idx]

                if (ch == '\\') {
                    val next = if (idx + 1 < expr.length) expr[idx + 1] else null

                    when (next) {
                        ',', ';', ':', ' ' -> { out.append(' '); idx += 2; continue }
                        '!' -> { idx += 2; continue }
                        '%' -> { out.append('%'); idx += 2; continue }
                        '$' -> { out.append('$'); idx += 2; continue }
                        '&' -> { out.append('&'); idx += 2; continue }
                        '#' -> { out.append('#'); idx += 2; continue }
                        '_' -> { out.append('_'); idx += 2; continue }
                        '{', '}' -> { out.append(next); idx += 2; continue }
                        '\\' -> { out.append(' '); idx += 2; continue }
                        '|' -> { out.append('‖'); idx += 2; continue }
                    }

                    val cmdMatch = CMD_REGEX.find(expr.substring(idx + 1))
                    if (cmdMatch == null) {
                        idx += 1
                        continue
                    }
                    val cmd = cmdMatch.groupValues[1]
                    idx += 1 + cmd.length

                    if (
                        cmd == "left" || cmd == "right" || cmd == "big" || cmd == "Big" ||
                        cmd == "bigg" || cmd == "Bigg" || cmd == "displaystyle" ||
                        cmd == "textstyle" || cmd == "scriptstyle" ||
                        cmd == "limits" || cmd == "nolimits"
                    ) {
                        continue
                    }

                    if (cmd == "frac" || cmd == "dfrac" || cmd == "tfrac" || cmd == "cfrac") {
                        val numGroup = readGroup(expr, idx)
                        val denGroup = readGroup(expr, numGroup.nextIndex)
                        idx = denGroup.nextIndex
                        val num = parse(numGroup.content).trim()
                        val den = parse(denGroup.content).trim()
                        val key = "$num/$den"
                        val vulgar = SymbolMaps.VULGAR_FRACTIONS[key]
                        if (vulgar != null) {
                            out.append(vulgar)
                            stats.symbolsConverted++
                        } else {
                            val numFormatted = if (Regex("[+\\-\\s]").containsMatchIn(num)) "($num)" else num
                            val denFormatted = if (Regex("[+\\-\\s×·]").containsMatchIn(den)) "($den)" else den
                            out.append("$numFormatted/$denFormatted")
                            stats.symbolsConverted++
                        }
                        continue
                    }

                    if (cmd == "binom" || cmd == "dbinom") {
                        val top = readGroup(expr, idx)
                        val bot = readGroup(expr, top.nextIndex)
                        idx = bot.nextIndex
                        out.append("C(${parse(top.content).trim()}, ${parse(bot.content).trim()})")
                        stats.symbolsConverted++
                        continue
                    }

                    if (cmd == "sqrt") {
                        val opt = readOptionalBracket(expr, idx)
                        val body = readGroup(expr, opt.nextIndex)
                        idx = body.nextIndex
                        val inner = parse(body.content).trim()
                        val optVal = opt.content?.trim()
                        val rootPrefix = when (optVal) {
                            null -> "√"
                            "3" -> "∛"
                            "4" -> "∜"
                            else -> "${toUnicodeScript(optVal, SymbolMaps.SUPERSCRIPT_MAP) ?: optVal}√"
                        }
                        val needsParens = inner.length > 1 && Regex("[+\\-×÷·/\\s]").containsMatchIn(inner)
                        out.append(if (needsParens) "$rootPrefix($inner)" else "$rootPrefix$inner")
                        stats.symbolsConverted++
                        continue
                    }

                    if (cmd == "ce" || cmd == "pu") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        out.append(parse(preprocessChem(group.content)))
                        stats.symbolsConverted++
                        continue
                    }

                    if (
                        cmd == "text" || cmd == "textrm" || cmd == "textup" || cmd == "mathrm" ||
                        cmd == "mathsf" || cmd == "texttt" || cmd == "operatorname" || cmd == "mbox"
                    ) {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        out.append(
                            group.content
                                .replace("\\&", "&")
                                .replace("\\%", "%")
                                .replace("\\_", "_")
                                .replace("\\degree", "°")
                                .replace("\\circ", "°")
                                .replace("\\mu", "μ")
                        )
                        continue
                    }

                    if (cmd == "textbf" || cmd == "mathbf" || cmd == "boldsymbol" || cmd == "bm") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val inner = parse(group.content)
                        if (useHtmlStyles && options.preserveBoldItalic) {
                            out.append(S_B_OPEN).append(inner).append(S_B_CLOSE)
                        } else {
                            out.append(inner)
                        }
                        continue
                    }

                    if (cmd == "textit" || cmd == "mathit" || cmd == "emph") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val inner = parse(group.content)
                        if (useHtmlStyles && options.preserveBoldItalic) {
                            out.append(S_I_OPEN).append(inner).append(S_I_CLOSE)
                        } else {
                            out.append(inner)
                        }
                        continue
                    }

                    if (cmd == "mathbb") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val inner = parse(group.content)
                        for (c in inner) out.append(SymbolMaps.BLACKBOARD_BOLD_MAP[c] ?: c)
                        stats.symbolsConverted++
                        continue
                    }

                    if (cmd == "mathcal" || cmd == "mathscr") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val inner = parse(group.content)
                        for (c in inner) out.append(SymbolMaps.SCRIPT_MAP[c] ?: c)
                        stats.symbolsConverted++
                        continue
                    }

                    val accentMark = SymbolMaps.COMBINING_ACCENTS[cmd]
                    if (accentMark != null) {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val inner = parse(group.content).trim()
                        if (inner.length == 1) {
                            out.append(inner).append(accentMark)
                        } else if (cmd == "overline" || cmd == "bar") {
                            for (c in inner) {
                                if (c == ' ') out.append(' ') else out.append(c).append(accentMark)
                            }
                        } else {
                            out.append(inner).append(accentMark)
                        }
                        stats.symbolsConverted++
                        continue
                    }

                    if (cmd == "not") {
                        val group = readGroup(expr, idx)
                        idx = group.nextIndex
                        val sym = parse(group.content).trim()
                        when (sym) {
                            "=" -> out.append("≠")
                            "∈" -> out.append("∉")
                            "⊂" -> out.append("⊄")
                            else -> out.append(sym).append('\u0338')
                        }
                        stats.symbolsConverted++
                        continue
                    }

                    if (cmd == "color" || cmd == "textcolor") {
                        val colorArg = readGroup(expr, idx)
                        if (cmd == "textcolor") {
                            val textArg = readGroup(expr, colorArg.nextIndex)
                            idx = textArg.nextIndex
                            out.append(parse(textArg.content))
                        } else {
                            idx = colorArg.nextIndex
                        }
                        continue
                    }

                    val greek = SymbolMaps.LATEX_GREEK[cmd]
                    if (greek != null) {
                        out.append(greek)
                        if (idx < expr.length && expr[idx] == ' ' && idx + 1 < expr.length && expr[idx + 1].isLetter()) {
                            val rest = expr.substring(idx + 1)
                            if (GREEK_NEXT_SINGLE_REGEX.containsMatchIn(rest) && !GREEK_NEXT_STOPWORDS_REGEX.containsMatchIn(rest)) {
                                idx++
                            }
                        }
                        stats.greekConverted++
                        continue
                    }

                    val sym = SymbolMaps.LATEX_SYMBOLS[cmd]
                    if (sym != null) {
                        out.append(sym)
                        stats.symbolsConverted++
                        continue
                    }

                    if (SymbolMaps.MATH_FUNCTIONS.contains(cmd)) {
                        out.append(cmd)
                        val lookahead = if (idx < expr.length) expr[idx] else null
                        if (lookahead != null && (lookahead.isLetterOrDigit() || lookahead == '\\')) {
                            out.append(' ')
                        }
                        continue
                    }

                    // Fallback: emit command word cleanly without backslash
                    out.append(cmd)
                    continue
                }

                if (ch == '^' || ch == '_') {
                    val isSup = ch == '^'
                    val group = readGroup(expr, idx + 1)
                    idx = group.nextIndex
                    val inner = parse(group.content).trim()

                    if (isSup && (inner == "°" || (inner == "o" && group.content == "\\circ"))) {
                        out.append('°')
                        stats.symbolsConverted++
                        continue
                    }

                    if (!options.convertScripts) {
                        out.append(if (isSup) "^$inner" else "_$inner")
                        continue
                    }

                    if (useHtmlScripts) {
                        out.append(if (isSup) "$S_SUP_OPEN$inner$S_SUP_CLOSE" else "$S_SUB_OPEN$inner$S_SUB_CLOSE")
                    } else {
                        val map = if (isSup) SymbolMaps.SUPERSCRIPT_MAP else SymbolMaps.SUBSCRIPT_MAP
                        val mapped = toUnicodeScript(inner, map)
                        if (mapped != null) {
                            out.append(mapped)
                        } else {
                            out.append(if (isSup) "^($inner)" else "_$inner")
                        }
                    }
                    continue
                }

                if (ch == '{' || ch == '}') {
                    idx++
                    continue
                }

                if (ch == '~') {
                    out.append(' ')
                    idx++
                    continue
                }

                out.append(ch)
                idx++
            }
            return out.toString()
        }

        var result = parse(raw)
        result = result
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+°"), "°")
            .replace(Regex("\\(\\s+"), "(")
            .replace(Regex("\\s+\\)"), ")")
            .replace(Regex("\\[\\s+"), "[")
            .replace(Regex("\\s+\\]"), "]")
            .replace(Regex("\\s+,"), ",")
            .replace(Regex("\\s+\\."), ".")
            .replace(Regex("(\\d)\\s*-\\s*(\\d)")) { "${it.groupValues[1]}–${it.groupValues[2]}" }
            .replace(Regex("\\(-\\s+(\\d)")) { "(−${it.groupValues[1]}" }
            .trim()
        return result
    }

    private fun materializeSentinelsToHtml(escaped: String): String =
        escaped
            .replace(S_SUP_OPEN, "<sup>")
            .replace(S_SUP_CLOSE, "</sup>")
            .replace(S_SUB_OPEN, "<sub>")
            .replace(S_SUB_CLOSE, "</sub>")
            .replace(S_B_OPEN, "<strong>")
            .replace(S_B_CLOSE, "</strong>")
            .replace(S_I_OPEN, "<em>")
            .replace(S_I_CLOSE, "</em>")
            .replace(S_BR, "<br>")

    private fun stripSentinels(text: String): String = text.replace(SENTINEL_REGEX, "")

    private fun replaceHtmlBreaksOutsideCode(text: String): String {
        val replaceBr: (String) -> String = { segment ->
            HTML_BR_REGEX.replace(segment) { m ->
                val after = m.groupValues[1]
                val colCount = after.replace("\t", "  ").length
                if (colCount >= 2) "$S_BR$after" else S_BR
            }
        }
        val matches = INLINE_CODE_REGEX.findAll(text).toList()
        if (matches.isEmpty()) return replaceBr(text)
        val sb = StringBuilder()
        var cursor = 0
        for (match in matches) {
            val before = text.substring(cursor, match.range.first)
            sb.append(replaceBr(before))
            sb.append(match.value)
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            sb.append(replaceBr(text.substring(cursor)))
        }
        return sb.toString()
    }

    private fun normalizeBrokenDelimiters(input: String): String =
        input
            .replace("\r\n", "\n")
            .replace("\\\\(", "\\(")
            .replace("\\\\)", "\\)")
            .replace("\\\\[", "\\[")
            .replace("\\\\]", "\\]")
            .replace(Regex("\\\\\\s*\\n\\s*\\[")) { "\\[" }
            .replace(Regex("\\\\\\s*\\n\\s*\\]")) { "\\]" }
            .replace(Regex("\\\\\\s*\\n\\s*\\(")) { "\\(" }
            .replace(Regex("\\\\\\s*\\n\\s*\\)")) { "\\)" }

    private fun tokenizeMathSegments(line: String): List<Segment> {
        val segments = mutableListOf<Segment>()
        var i = 0
        val buffer = StringBuilder()

        fun flushBuffer() {
            if (buffer.isNotEmpty()) {
                segments.add(Segment("text", buffer.toString()))
                buffer.setLength(0)
            }
        }

        while (i < line.length) {
            // Block math: \[ ... \]
            if (line[i] == '\\' && i + 1 < line.length && line[i + 1] == '[') {
                val end = line.indexOf("\\]", i + 2)
                if (end != -1) {
                    flushBuffer()
                    segments.add(Segment("block-math", line.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            }

            // Inline math: \( ... \)
            if (line[i] == '\\' && i + 1 < line.length && line[i + 1] == '(') {
                val end = line.indexOf("\\)", i + 2)
                if (end != -1) {
                    flushBuffer()
                    segments.add(Segment("inline-math", line.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            }

            // Block math: $$ ... $$
            if (line[i] == '$' && i + 1 < line.length && line[i + 1] == '$') {
                val end = line.indexOf("$$", i + 2)
                if (end != -1) {
                    flushBuffer()
                    segments.add(Segment("block-math", line.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            }

            // Inline math: $ ... $ with currency guard
            if (line[i] == '$' && (i == 0 || line[i - 1] != '\\')) {
                val nextCh = if (i + 1 < line.length) line[i + 1] else null
                if (nextCh != null && nextCh != ' ' && nextCh != '$') {
                    var end = i + 1
                    while (end < line.length) {
                        if (line[end] == '$' && line[end - 1] != '\\') break
                        end++
                    }
                    if (end < line.length && line[end] == '$') {
                        val inner = line.substring(i + 1, end)
                        val prevChar = line[end - 1]
                        val looksLikeCurrency =
                            inner.isNotEmpty() &&
                                inner[0].isDigit() &&
                                CURRENCY_REGEX.containsMatchIn(inner)
                        if (prevChar != ' ' && !looksLikeCurrency && !inner.contains('\n')) {
                            flushBuffer()
                            segments.add(Segment("inline-math", inner))
                            i = end + 1
                            continue
                        }
                    }
                }
            }

            buffer.append(line[i])
            i++
        }

        flushBuffer()
        return segments
    }

    private fun stripCitationMarkers(text: String, stats: MutableStats): String =
        CITATION_REGEX.replace(text) {
            stats.citationsRemoved++
            ""
        }

    private fun formatInlineMarkdownToHtml(text: String): String {
        var escaped = escapeHtml(text)
        escaped = INLINE_CODE_REGEX.replace(escaped) { "<code>${it.groupValues[1]}</code>" }
        escaped = INLINE_BOLD_ITALIC_REGEX.replace(escaped) { "<strong><em>${it.groupValues[1]}</em></strong>" }
        escaped = INLINE_BOLD_REGEX.replace(escaped) { "<strong>${it.groupValues[1]}</strong>" }
        escaped = INLINE_BOLD_UNDERSCORE_REGEX.replace(escaped) { "<strong>${it.groupValues[1]}</strong>" }
        escaped = INLINE_ITALIC_REGEX.replace(escaped) { "${it.groupValues[1]}<em>${it.groupValues[2]}</em>" }
        return materializeSentinelsToHtml(escaped)
    }

    private fun formatInlineMarkdownToPlain(text: String): String =
        stripSentinels(text.replace(S_BR, "\n"))
            .replace(INLINE_BOLD_ITALIC_REGEX) { it.groupValues[1] }
            .replace(INLINE_BOLD_REGEX) { it.groupValues[1] }
            .replace(INLINE_BOLD_UNDERSCORE_REGEX) { it.groupValues[1] }
            .replace(INLINE_ITALIC_REGEX) { "${it.groupValues[1]}${it.groupValues[2]}" }
            .replace(INLINE_CODE_REGEX) { it.groupValues[1] }

    private fun formatInlineMarkdownToTableMd(text: String): String =
        formatInlineMarkdownToPlain(text).replace("\n", "<br>")

    /**
     * Parses a processed string (with optional sentinels and markdown bold/italic/code)
     * into structured [InlineSpan]s for native Jetpack Compose rendering.
     */
    internal fun parseInlineSpans(text: String, preserveStyles: Boolean): List<InlineSpan> {
        val result = mutableListOf<InlineSpan>()
        var bold = false
        var italic = false
        var sup = false
        var sub = false
        val buf = StringBuilder()

        fun flush(code: Boolean = false) {
            if (buf.isNotEmpty()) {
                result.add(
                    InlineSpan(
                        text = buf.toString(),
                        bold = if (preserveStyles) bold else false,
                        italic = if (preserveStyles) italic else false,
                        code = code,
                        sup = sup,
                        sub = sub,
                    )
                )
                buf.setLength(0)
            }
        }

        // Convert markdown ***, **, __, *, ` to sentinel-friendly pass first
        var s = text
        s = INLINE_CODE_REGEX.replace(s) { "\u0001C\u0002${it.groupValues[1]}\u0001/C\u0002" }
        s = INLINE_BOLD_ITALIC_REGEX.replace(s) { "$S_B_OPEN$S_I_OPEN${it.groupValues[1]}$S_I_CLOSE$S_B_CLOSE" }
        s = INLINE_BOLD_REGEX.replace(s) { "$S_B_OPEN${it.groupValues[1]}$S_B_CLOSE" }
        s = INLINE_BOLD_UNDERSCORE_REGEX.replace(s) { "$S_B_OPEN${it.groupValues[1]}$S_B_CLOSE" }
        s = INLINE_ITALIC_REGEX.replace(s) { "${it.groupValues[1]}$S_I_OPEN${it.groupValues[2]}$S_I_CLOSE" }

        var code = false
        var idx = 0
        while (idx < s.length) {
            when {
                s.startsWith(S_B_OPEN, idx) -> { flush(code); bold = true; idx += S_B_OPEN.length }
                s.startsWith(S_B_CLOSE, idx) -> { flush(code); bold = false; idx += S_B_CLOSE.length }
                s.startsWith(S_I_OPEN, idx) -> { flush(code); italic = true; idx += S_I_OPEN.length }
                s.startsWith(S_I_CLOSE, idx) -> { flush(code); italic = false; idx += S_I_CLOSE.length }
                s.startsWith(S_SUP_OPEN, idx) -> { flush(code); sup = true; idx += S_SUP_OPEN.length }
                s.startsWith(S_SUP_CLOSE, idx) -> { flush(code); sup = false; idx += S_SUP_CLOSE.length }
                s.startsWith(S_SUB_OPEN, idx) -> { flush(code); sub = true; idx += S_SUB_OPEN.length }
                s.startsWith(S_SUB_CLOSE, idx) -> { flush(code); sub = false; idx += S_SUB_CLOSE.length }
                s.startsWith(S_BR, idx) -> { buf.append('\n'); idx += S_BR.length }
                s.startsWith("\u0001C\u0002", idx) -> { flush(code); code = true; idx += 3 }
                s.startsWith("\u0001/C\u0002", idx) -> { flush(code); code = false; idx += 4 }
                else -> { buf.append(s[idx]); idx++ }
            }
        }
        flush(code)
        return result
    }

    private fun isMarkdownSeparatorRow(line: String): Boolean {
        val trimmed = line.trim()
        if (!trimmed.contains('|') && !trimmed.contains('-')) return false
        return MD_SEP_REGEX.matches(trimmed)
    }

    private fun splitMarkdownRow(line: String): List<String> {
        var trimmed = line.trim()
        if (trimmed.startsWith('|')) trimmed = trimmed.substring(1)
        if (trimmed.endsWith('|')) trimmed = trimmed.substring(0, trimmed.length - 1)
        return trimmed.split('|').map { it.trim() }
    }

    private fun convertInlineText(
        raw: String,
        options: FixOptions,
        stats: MutableStats,
        useHtmlScripts: Boolean,
        useHtmlStyles: Boolean,
    ): String {
        var working = raw
        if (options.stripCitations) {
            working = stripCitationMarkers(working, stats)
        }
        val segments = tokenizeMathSegments(working)
        val out = StringBuilder()

        for (seg in segments) {
            if (seg.kind == "text") {
                out.append(replaceHtmlBreaksOutsideCode(seg.value))
            } else {
                stats.formulasFixed++
                out.append(convertLatexExpression(seg.value, options, stats, useHtmlScripts, useHtmlStyles))
            }
        }

        var result = BARE_CMD_REGEX.replace(out.toString()) { m ->
            val cmd = m.groupValues[1]
            val greek = SymbolMaps.LATEX_GREEK[cmd]
            if (greek != null) {
                stats.greekConverted++
                return@replace greek
            }
            val sym = SymbolMaps.LATEX_SYMBOLS[cmd]
            if (sym != null) {
                stats.symbolsConverted++
                return@replace sym
            }
            cmd
        }

        if (options.stripCitations) {
            result = result.replace(Regex(" +([.,;:!?])")) { it.groupValues[1] }
        }
        return result
    }

    private fun getIndentWidth(line: String): Int {
        val match = LEADING_WS_REGEX.find(line) ?: return 0
        return match.groupValues[1].replace("\t", "  ").length
    }

    private fun stripOuterBold(text: String): String {
        val m = OUTER_BOLD_REGEX.find(text.trim())
        return m?.groupValues?.get(1) ?: text
    }

    fun fixNotebookNote(input: String, options: FixOptions = FixOptions()): FixResult {
        val stats = MutableStats()
        if (input.isBlank()) {
            return FixResult("", "", "", emptyList(), stats.freeze())
        }

        val useHtmlScripts = options.outputMode == OutputMode.RICHTEXT
        val useHtmlStyles = options.outputMode == OutputMode.RICHTEXT || options.preserveBoldItalic

        val normalized = normalizeBrokenDelimiters(input)
        val collapsed = normalized
            .replace(BLOCK_BRACKET_COLLAPSE) { m ->
                "\n\\[${m.groupValues[1].replace(Regex("\\s*\\n\\s*"), " ").trim()}\\]\n"
            }
            .replace(BLOCK_DOLLAR_COLLAPSE) { m ->
                "\n$$${m.groupValues[1].replace(Regex("\\s*\\n\\s*"), " ").trim()}$$\n"
            }

        val lines = collapsed.split('\n')
        val htmlParts = mutableListOf<String>()
        val plainParts = mutableListOf<String>()
        val mdParts = mutableListOf<String>()
        val blocks = mutableListOf<NoteBlock>()

        val listStack = mutableListOf<ListFrame>()

        fun closeTopList() {
            if (listStack.isEmpty()) return
            val top = listStack.removeAt(listStack.lastIndex)
            if (top.hasOpenItem) htmlParts.add("</li>")
            htmlParts.add("</${top.type}>")
        }

        fun closeLists() {
            while (listStack.isNotEmpty()) closeTopList()
        }

        var i = 0
        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()

            if (trimmed.isEmpty()) {
                closeLists()
                if (plainParts.isNotEmpty() && plainParts.last().isNotEmpty()) plainParts.add("")
                if (mdParts.isNotEmpty() && mdParts.last().isNotEmpty()) mdParts.add("")
                i++
                continue
            }

            // 1. Standalone block math
            val blockMatch = BLOCK_BRACKET_LINE.find(trimmed) ?: BLOCK_DOLLAR_LINE.find(trimmed)
            if (blockMatch != null) {
                closeLists()
                stats.formulasFixed++
                val converted = convertLatexExpression(blockMatch.groupValues[1], options, stats, useHtmlScripts, useHtmlStyles)
                val htmlExpr = formatInlineMarkdownToHtml(converted)
                val plainExpr = formatInlineMarkdownToPlain(converted)
                htmlParts.add("<div class=\"math-block\">$htmlExpr</div>")
                plainParts.add(plainExpr)
                mdParts.add(plainExpr)
                blocks.add(NoteBlock.MathBlock(parseInlineSpans(converted, options.preserveBoldItalic)))
                i++
                continue
            }

            // 2. Markdown pipe table
            if (
                options.formatTables &&
                trimmed.contains('|') &&
                i + 1 < lines.size &&
                isMarkdownSeparatorRow(lines[i + 1])
            ) {
                closeLists()
                val headerCells = splitMarkdownRow(trimmed)
                i += 2
                val bodyRows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().contains('|') && lines[i].trim().isNotEmpty()) {
                    bodyRows.add(splitMarkdownRow(lines[i]))
                    i++
                }
                stats.tablesFormatted++

                val procHeaders = headerCells.map { convertInlineText(it, options, stats, useHtmlScripts, useHtmlStyles) }
                val procRows = bodyRows.map { row ->
                    row.map { convertInlineText(it, options, stats, useHtmlScripts, useHtmlStyles) }
                }

                val theadHtml = "<thead><tr>${procHeaders.joinToString("") { "<th>${formatInlineMarkdownToHtml(it)}</th>" }}</tr></thead>"
                val tbodyHtml = "<tbody>${
                    procRows.joinToString("") { r ->
                        "<tr>${r.joinToString("") { "<td>${formatInlineMarkdownToHtml(it)}</td>" }}</tr>"
                    }
                }</tbody>"
                htmlParts.add("<div class=\"table-wrap\"><table>$theadHtml$tbodyHtml</table></div>")

                plainParts.add(procHeaders.joinToString("\t", transform = ::formatInlineMarkdownToPlain))
                for (r in procRows) plainParts.add(r.joinToString("\t", transform = ::formatInlineMarkdownToPlain))

                mdParts.add("| ${procHeaders.joinToString(" | ", transform = ::formatInlineMarkdownToTableMd)} |")
                mdParts.add("| ${procHeaders.joinToString(" | ") { "---" }} |")
                for (r in procRows) mdParts.add("| ${r.joinToString(" | ", transform = ::formatInlineMarkdownToTableMd)} |")

                blocks.add(
                    NoteBlock.Table(
                        headers = procHeaders.map { parseInlineSpans(it, options.preserveBoldItalic) },
                        rows = procRows.map { r -> r.map { parseInlineSpans(it, options.preserveBoldItalic) } },
                    )
                )
                continue
            }

            // 3. Tab-separated table
            if (
                options.formatTables &&
                rawLine.contains('\t') &&
                i + 1 < lines.size &&
                lines[i + 1].contains('\t')
            ) {
                closeLists()
                val rawRows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].contains('\t')) {
                    rawRows.add(lines[i].split('\t').map { it.trim() })
                    i++
                }
                stats.tablesFormatted++

                val header = rawRows.first()
                val body = rawRows.drop(1)
                val procHeaders = header.map { convertInlineText(it, options, stats, useHtmlScripts, useHtmlStyles) }
                val procRows = body.map { row ->
                    row.map { convertInlineText(it, options, stats, useHtmlScripts, useHtmlStyles) }
                }

                val theadHtml = "<thead><tr>${procHeaders.joinToString("") { "<th>${formatInlineMarkdownToHtml(it)}</th>" }}</tr></thead>"
                val tbodyHtml = "<tbody>${
                    procRows.joinToString("") { r ->
                        "<tr>${r.joinToString("") { "<td>${formatInlineMarkdownToHtml(it)}</td>" }}</tr>"
                    }
                }</tbody>"
                htmlParts.add("<div class=\"table-wrap\"><table>$theadHtml$tbodyHtml</table></div>")

                plainParts.add(procHeaders.joinToString("\t", transform = ::formatInlineMarkdownToPlain))
                for (r in procRows) plainParts.add(r.joinToString("\t", transform = ::formatInlineMarkdownToPlain))

                mdParts.add("| ${procHeaders.joinToString(" | ", transform = ::formatInlineMarkdownToTableMd)} |")
                mdParts.add("| ${procHeaders.joinToString(" | ") { "---" }} |")
                for (r in procRows) mdParts.add("| ${r.joinToString(" | ", transform = ::formatInlineMarkdownToTableMd)} |")

                blocks.add(
                    NoteBlock.Table(
                        headers = procHeaders.map { parseInlineSpans(it, options.preserveBoldItalic) },
                        rows = procRows.map { r -> r.map { parseInlineSpans(it, options.preserveBoldItalic) } },
                    )
                )
                continue
            }

            // 4. Headings (# through ######)
            val headingMatch = HEADING_REGEX.find(trimmed)
            if (headingMatch != null) {
                closeLists()
                val level = headingMatch.groupValues[1].length
                val cleanHeadingRaw = stripOuterBold(headingMatch.groupValues[2])
                val processed = convertInlineText(cleanHeadingRaw, options, stats, useHtmlScripts, useHtmlStyles)
                htmlParts.add("<h$level>${formatInlineMarkdownToHtml(processed)}</h$level>")
                plainParts.add(formatInlineMarkdownToPlain(processed))
                mdParts.add("${"#".repeat(level)} ${formatInlineMarkdownToPlain(processed)}")
                blocks.add(NoteBlock.Heading(level, parseInlineSpans(processed, options.preserveBoldItalic)))
                i++
                continue
            }

            // 5. Blockquote
            if (trimmed.startsWith("> ")) {
                closeLists()
                val processed = convertInlineText(trimmed.substring(2), options, stats, useHtmlScripts, useHtmlStyles)
                htmlParts.add("<blockquote>${formatInlineMarkdownToHtml(processed)}</blockquote>")
                plainParts.add(formatInlineMarkdownToPlain(processed))
                mdParts.add("> ${formatInlineMarkdownToPlain(processed)}")
                blocks.add(NoteBlock.Quote(parseInlineSpans(processed, options.preserveBoldItalic)))
                i++
                continue
            }

            // 5a. Image block (![caption](notefix-media://file.jpg){width=75,align=center,stretch=1.20})
            val imgMatch = IMAGE_MD_REGEX.matchEntire(trimmed)
            if (imgMatch != null) {
                closeLists()
                val caption = imgMatch.groupValues[1].trim()
                val uri = imgMatch.groupValues[2].trim()
                val attrRaw = imgMatch.groupValues[3].trim()
                var widthPct = 100
                var align = ImageAlign.CENTER
                var stretchY = 1f
                var cropLeft = 0f
                var cropTop = 0f
                var cropRight = 1f
                var cropBottom = 1f
                if (attrRaw.isNotEmpty()) {
                    attrRaw.split(',').forEach { pair ->
                        val kv = pair.split('=', limit = 2)
                        if (kv.size == 2) {
                            val key = kv[0].trim().lowercase()
                            val value = kv[1].trim()
                            when (key) {
                                "width" -> value.toIntOrNull()?.let { widthPct = it.coerceIn(30, 100) }
                                "align" -> align = ImageAlign.fromToken(value)
                                "stretch" -> value.toFloatOrNull()?.let { stretchY = it.coerceIn(0.4f, 2.5f) }
                                "crop" -> {
                                    val parts = value.split(':')
                                    if (parts.size == 4) {
                                        val l = parts[0].toFloatOrNull()
                                        val t = parts[1].toFloatOrNull()
                                        val r = parts[2].toFloatOrNull()
                                        val b = parts[3].toFloatOrNull()
                                        if (l != null && t != null && r != null && b != null) {
                                            val cl = l.coerceIn(0f, 0.85f)
                                            val ct = t.coerceIn(0f, 0.85f)
                                            val cr = r.coerceIn((cl + 0.15f).coerceAtMost(1f), 1f)
                                            val cb = b.coerceIn((ct + 0.15f).coerceAtMost(1f), 1f)
                                            if (cr - cl >= 0.14f && cb - ct >= 0.14f) {
                                                cropLeft = cl
                                                cropTop = ct
                                                cropRight = cr
                                                cropBottom = cb
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val captionHtml = if (caption.isNotEmpty()) "<figcaption>${escapeHtml(caption)}</figcaption>" else ""
                htmlParts.add("<figure><img src=\"${escapeHtml(uri)}\" alt=\"${escapeHtml(caption)}\">$captionHtml</figure>")
                plainParts.add(if (caption.isNotEmpty()) "[Image: $caption]" else "[Image]")
                mdParts.add(trimmed)
                blocks.add(
                    NoteBlock.Image(
                        uri = uri,
                        caption = caption,
                        widthPct = widthPct,
                        align = align,
                        stretchY = stretchY,
                        cropLeft = cropLeft,
                        cropTop = cropTop,
                        cropRight = cropRight,
                        cropBottom = cropBottom,
                    )
                )
                i++
                continue
            }

            // 5b. Horizontal rule (---, ***, ___)
            if (HR_REGEX.matches(trimmed)) {
                closeLists()
                htmlParts.add("<hr>")
                plainParts.add("────────────────────────")
                mdParts.add("---")
                blocks.add(NoteBlock.Divider)
                i++
                continue
            }

            // 6. Nested unordered or ordered list item
            val ulMatch = UL_REGEX.find(trimmed)
            val olMatch = if (ulMatch == null) OL_REGEX.find(trimmed) else null
            if (ulMatch != null || olMatch != null) {
                val listType = if (ulMatch != null) "ul" else "ol"
                val itemContentRaw = ulMatch?.groupValues?.get(1) ?: olMatch!!.groupValues[2]
                val itemNumber = olMatch?.groupValues?.get(1)
                val indent = getIndentWidth(rawLine)

                while (listStack.isNotEmpty() && indent < listStack.last().indent) {
                    closeTopList()
                }

                if (listStack.isEmpty()) {
                    htmlParts.add("<$listType>")
                    listStack.add(ListFrame(listType, indent, false))
                } else {
                    val top = listStack.last()
                    if (indent > top.indent) {
                        if (!top.hasOpenItem) {
                            htmlParts.add("<li>")
                            top.hasOpenItem = true
                        }
                        htmlParts.add("<$listType>")
                        listStack.add(ListFrame(listType, indent, false))
                    } else if (top.type != listType) {
                        closeTopList()
                        htmlParts.add("<$listType>")
                        listStack.add(ListFrame(listType, indent, false))
                    }
                }

                val activeFrame = listStack.last()
                if (activeFrame.hasOpenItem) htmlParts.add("</li>")

                val processed = convertInlineText(itemContentRaw, options, stats, useHtmlScripts, useHtmlStyles)
                htmlParts.add("<li>${formatInlineMarkdownToHtml(processed)}")
                activeFrame.hasOpenItem = true

                val depth = listStack.size - 1
                val plainIndent = "  ".repeat(depth)
                val bulletGlyphs = listOf("•", "◦", "▪")
                val plainMarker = if (listType == "ul") bulletGlyphs[depth.coerceAtMost(bulletGlyphs.lastIndex)] else "$itemNumber."
                val mdMarker = if (listType == "ul") "-" else "$itemNumber."

                plainParts.add("$plainIndent$plainMarker ${formatInlineMarkdownToPlain(processed)}")
                mdParts.add("$plainIndent$mdMarker ${stripSentinels(processed.replace(S_BR, "\n"))}")
                blocks.add(
                    NoteBlock.ListItem(
                        ordered = listType == "ol",
                        marker = plainMarker,
                        depth = depth,
                        spans = parseInlineSpans(processed, options.preserveBoldItalic),
                    )
                )
                i++
                continue
            }

            // 7. Standard paragraph
            closeLists()
            val processed = convertInlineText(trimmed, options, stats, useHtmlScripts, useHtmlStyles)
            htmlParts.add("<p>${formatInlineMarkdownToHtml(processed)}</p>")
            plainParts.add(formatInlineMarkdownToPlain(processed))
            mdParts.add(stripSentinels(processed.replace(S_BR, "\n")))
            blocks.add(NoteBlock.Paragraph(parseInlineSpans(processed, options.preserveBoldItalic)))
            i++
        }

        closeLists()

        while (plainParts.isNotEmpty() && plainParts.last().isEmpty()) plainParts.removeAt(plainParts.lastIndex)
        while (mdParts.isNotEmpty() && mdParts.last().isEmpty()) mdParts.removeAt(mdParts.lastIndex)

        return FixResult(
            html = htmlParts.joinToString("\n"),
            plainText = plainParts.joinToString("\n"),
            markdown = mdParts.joinToString("\n"),
            blocks = blocks,
            stats = stats.freeze(),
        )
    }
}
