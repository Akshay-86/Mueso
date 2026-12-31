package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.tabularTextStyle

private const val MAX_INLINE_DEPTH = 8

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val spans: List<MarkdownSpan>) : MarkdownBlock
    data class BulletListItem(val indent: Int, val spans: List<MarkdownSpan>) : MarkdownBlock
    data class NumberedListItem(val number: String, val indent: Int, val spans: List<MarkdownSpan>) : MarkdownBlock
    data class Blockquote(val spans: List<MarkdownSpan>) : MarkdownBlock
    data class CodeBlock(val language: String?, val code: String) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
    data class Paragraph(val spans: List<MarkdownSpan>) : MarkdownBlock
}

sealed interface MarkdownSpan {
    data class Text(val text: String) : MarkdownSpan
    data class Bold(val children: List<MarkdownSpan>) : MarkdownSpan
    data class Italic(val children: List<MarkdownSpan>) : MarkdownSpan
    data class BoldItalic(val children: List<MarkdownSpan>) : MarkdownSpan
    data class Strikethrough(val children: List<MarkdownSpan>) : MarkdownSpan
    data class Code(val code: String) : MarkdownSpan
    data class Link(val label: List<MarkdownSpan>, val url: String) : MarkdownSpan
}

fun sanitizeMarkdownUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim().let { candidate ->
        if (candidate.startsWith("<") && candidate.endsWith(">") && candidate.length >= 2) {
            candidate.substring(1, candidate.length - 1).trim()
        } else {
            candidate
        }
    }
    if (trimmed.isEmpty()) return null
    for (ch in trimmed) {
        if (ch.isWhitespace() || ch.code < 0x20 || ch.code == 0x7F) return null
    }
    val lower = trimmed.lowercase()
    val schemeLen = when {
        lower.startsWith("https://") -> 8
        lower.startsWith("http://") -> 7
        else -> return null
    }
    val afterScheme = trimmed.substring(schemeLen)
    if (afterScheme.isEmpty() || afterScheme.startsWith("/")) return null
    val normalizedScheme = if (schemeLen == 8) "https://" else "http://"
    return normalizedScheme + afterScheme
}

fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    if (markdown.isBlank()) return emptyList()
    val normalized = markdown.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val blocks = ArrayList<MarkdownBlock>(lines.size.coerceAtMost(64))
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        if (line.isBlank()) {
            i++
            continue
        }

        // 1. Fenced code block (``` or ~~~)
        val fenceMatch = parseFenceOpen(line)
        if (fenceMatch != null) {
            val (fenceChar, fenceLen, language) = fenceMatch
            val codeLines = ArrayList<String>()
            i++
            while (i < lines.size) {
                if (isFenceClose(lines[i], fenceChar, fenceLen)) {
                    i++
                    break
                }
                codeLines.add(lines[i])
                i++
            }
            blocks.add(MarkdownBlock.CodeBlock(language = language, code = codeLines.joinToString("\n")))
            continue
        }

        // 2. Horizontal rule (---, ***, ___)
        if (isHorizontalRule(line)) {
            blocks.add(MarkdownBlock.HorizontalRule)
            i++
            continue
        }

        // 3. ATX Heading (#, ##, ###, ####...)
        val heading = parseHeadingLine(line)
        if (heading != null) {
            blocks.add(heading)
            i++
            continue
        }

        // 4. Blockquote (>)
        if (isBlockquoteLine(line)) {
            val quoteParts = ArrayList<String>()
            while (i < lines.size && isBlockquoteLine(lines[i])) {
                quoteParts.add(stripBlockquotePrefix(lines[i]))
                i++
            }
            val joined = joinQuoteLines(quoteParts)
            if (joined.isNotBlank()) {
                blocks.add(MarkdownBlock.Blockquote(parseInlineSpans(joined)))
            }
            continue
        }

        // 5. Bullet list item (-, *, +, •)
        val bullet = parseBulletLine(line)
        if (bullet != null) {
            val (indent, firstContent) = bullet
            val itemText = StringBuilder(firstContent)
            i++
            while (i < lines.size && isListContinuation(lines[i])) {
                itemText.append(' ').append(lines[i].trim())
                i++
            }
            blocks.add(MarkdownBlock.BulletListItem(indent, parseInlineSpans(itemText.toString())))
            continue
        }

        // 6. Numbered list item (1., 2., ...)
        val numbered = parseNumberedLine(line)
        if (numbered != null) {
            val (indent, number, firstContent) = numbered
            val itemText = StringBuilder(firstContent)
            i++
            while (i < lines.size && isListContinuation(lines[i])) {
                itemText.append(' ').append(lines[i].trim())
                i++
            }
            blocks.add(MarkdownBlock.NumberedListItem(number, indent, parseInlineSpans(itemText.toString())))
            continue
        }

        // 7. Paragraph (consume consecutive non-block lines)
        val paraBuilder = StringBuilder()
        while (i < lines.size) {
            val cur = lines[i]
            if (cur.isBlank() || (paraBuilder.isNotEmpty() && isBlockStart(cur))) {
                break
            }
            val hasHardBreak = cur.endsWith("  ") || cur.endsWith("\\")
            val cleaned = if (cur.endsWith("\\")) {
                cur.dropLast(1).trimEnd()
            } else {
                cur.trim()
            }
            if (paraBuilder.isNotEmpty()) {
                paraBuilder.append(if (paraBuilder.last() == '\n') "" else " ")
            }
            paraBuilder.append(cleaned)
            if (hasHardBreak) {
                paraBuilder.append('\n')
            }
            i++
        }
        val paraText = paraBuilder.toString().trimEnd('\n')
        if (paraText.isNotBlank()) {
            blocks.add(MarkdownBlock.Paragraph(parseInlineSpans(paraText)))
        } else if (i < lines.size) {
            // Safety fallback to ensure forward progress
            i++
        }
    }

    return blocks
}

private data class FenceOpen(val char: Char, val length: Int, val language: String?)

private fun parseFenceOpen(line: String): FenceOpen? {
    val leading = countLeadingSpaces(line, max = 3)
    if (leading < 0) return null
    val rest = line.substring(leading)
    if (rest.length < 3) return null
    val ch = rest[0]
    if (ch != '`' && ch != '~') return null
    var len = 0
    while (len < rest.length && rest[len] == ch) len++
    if (len < 3) return null
    val info = rest.substring(len).trim()
    // Backtick info strings cannot contain backticks in CommonMark
    if (ch == '`' && info.contains('`')) return null
    val lang = info.split(' ', '\t').firstOrNull()?.takeIf { it.isNotBlank() }
    return FenceOpen(ch, len, lang)
}

private fun isFenceClose(line: String, fenceChar: Char, minLength: Int): Boolean {
    val leading = countLeadingSpaces(line, max = 3)
    if (leading < 0) return false
    val rest = line.substring(leading)
    var len = 0
    while (len < rest.length && rest[len] == fenceChar) len++
    if (len < minLength) return false
    return rest.substring(len).isBlank()
}

private fun isHorizontalRule(line: String): Boolean {
    val trimmed = line.trim()
    if (trimmed.length < 3) return false
    val marker = trimmed[0]
    if (marker != '-' && marker != '*' && marker != '_') return false
    var count = 0
    for (ch in trimmed) {
        when (ch) {
            marker -> count++
            ' ', '\t' -> Unit
            else -> return false
        }
    }
    return count >= 3
}

private fun parseHeadingLine(line: String): MarkdownBlock.Heading? {
    val leading = countLeadingSpaces(line, max = 3)
    if (leading < 0) return null
    val rest = line.substring(leading)
    var hashes = 0
    while (hashes < rest.length && rest[hashes] == '#') hashes++
    if (hashes !in 1..6) return null
    if (hashes < rest.length && rest[hashes] != ' ' && rest[hashes] != '\t') return null
    val rawTitle = rest.substring(hashes).trim()
    val cleanedTitle = stripTrailingHeadingHashes(rawTitle)
    return MarkdownBlock.Heading(
        level = hashes.coerceIn(1, 4),
        spans = parseInlineSpans(cleanedTitle)
    )
}

private fun stripTrailingHeadingHashes(title: String): String {
    if (title.isEmpty() || !title.endsWith('#')) return title
    var end = title.length
    while (end > 0 && title[end - 1] == '#') end--
    return if (end == 0 || title[end - 1].isWhitespace()) {
        title.substring(0, end).trimEnd()
    } else {
        title
    }
}

private fun isBlockquoteLine(line: String): Boolean {
    val leading = countLeadingSpaces(line, max = 3)
    if (leading < 0) return false
    return leading < line.length && line[leading] == '>'
}

private fun stripBlockquotePrefix(line: String): String {
    val leading = countLeadingSpaces(line, max = 3).coerceAtLeast(0)
    val afterGt = leading + 1
    if (afterGt >= line.length) return ""
    return if (line[afterGt] == ' ' || line[afterGt] == '\t') {
        line.substring(afterGt + 1)
    } else {
        line.substring(afterGt)
    }
}

private fun joinQuoteLines(parts: List<String>): String {
    val sb = StringBuilder()
    for (part in parts) {
        val trimmed = part.trim()
        if (trimmed.isEmpty()) {
            if (sb.isNotEmpty() && !sb.endsWith("\n\n")) {
                sb.append("\n")
            }
        } else {
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(trimmed)
        }
    }
    return sb.toString().trim()
}

private fun parseBulletLine(line: String): Pair<Int, String>? {
    val spaces = countLeadingIndentSpaces(line)
    if (spaces >= line.length) return null
    val marker = line[spaces]
    val indent = (spaces / 2).coerceIn(0, 4)
    return when (marker) {
        '-', '*', '+' -> {
            if (spaces + 1 < line.length && (line[spaces + 1] == ' ' || line[spaces + 1] == '\t')) {
                indent to line.substring(spaces + 2).trimStart()
            } else {
                null
            }
        }
        '•' -> {
            val contentStart = if (spaces + 1 < line.length && (line[spaces + 1] == ' ' || line[spaces + 1] == '\t')) {
                spaces + 2
            } else {
                spaces + 1
            }
            indent to line.substring(contentStart).trimStart()
        }
        else -> null
    }
}

private fun parseNumberedLine(line: String): Triple<Int, String, String>? {
    val spaces = countLeadingIndentSpaces(line)
    if (spaces >= line.length) return null
    var j = spaces
    while (j < line.length && line[j].isDigit() && j - spaces < 9) j++
    if (j == spaces || j >= line.length) return null
    val delim = line[j]
    if (delim != '.' && delim != ')') return null
    if (j + 1 >= line.length || (line[j + 1] != ' ' && line[j + 1] != '\t')) return null
    val number = line.substring(spaces, j)
    val indent = (spaces / 2).coerceIn(0, 4)
    val content = line.substring(j + 2).trimStart()
    return Triple(indent, number, content)
}

private fun isListContinuation(line: String): Boolean {
    if (line.isBlank()) return false
    val spaces = countLeadingIndentSpaces(line)
    return spaces >= 2 && !isBlockStart(line)
}

private fun isBlockStart(line: String): Boolean {
    return parseFenceOpen(line) != null ||
        isHorizontalRule(line) ||
        parseHeadingLine(line) != null ||
        isBlockquoteLine(line) ||
        parseBulletLine(line) != null ||
        parseNumberedLine(line) != null
}

private fun countLeadingSpaces(line: String, max: Int): Int {
    var i = 0
    while (i < line.length && line[i] == ' ') {
        i++
        if (i > max) return -1
    }
    return i
}

private fun countLeadingIndentSpaces(line: String): Int {
    var count = 0
    for (ch in line) {
        when (ch) {
            ' ' -> count++
            '\t' -> count += 2
            else -> return count
        }
    }
    return count
}

fun parseInlineSpans(text: String, depth: Int = 0): List<MarkdownSpan> {
    if (text.isEmpty()) return emptyList()
    if (depth >= MAX_INLINE_DEPTH) return listOf(MarkdownSpan.Text(text))

    val spans = ArrayList<MarkdownSpan>()
    val plain = StringBuilder()
    var i = 0
    val len = text.length

    fun flushPlain() {
        if (plain.isNotEmpty()) {
            appendTextSpan(spans, plain.toString())
            plain.setLength(0)
        }
    }

    while (i < len) {
        val ch = text[i]

        // 1. Escaped character
        if (ch == '\\') {
            if (i + 1 < len && isEscapablePunctuation(text[i + 1])) {
                plain.append(text[i + 1])
                i += 2
            } else {
                plain.append('\\')
                i++
            }
            continue
        }

        // 2. Inline code (`...` or ``...``)
        if (ch == '`') {
            var tickCount = 0
            while (i + tickCount < len && text[i + tickCount] == '`') tickCount++
            val closeIdx = findClosingBackticks(text, i + tickCount, tickCount)
            if (closeIdx != -1) {
                flushPlain()
                var code = text.substring(i + tickCount, closeIdx)
                if (code.length >= 2 && code.startsWith(' ') && code.endsWith(' ') && code.any { it != ' ' }) {
                    code = code.substring(1, code.length - 1)
                }
                spans.add(MarkdownSpan.Code(code))
                i = closeIdx + tickCount
            } else {
                plain.append(text, i, i + tickCount)
                i += tickCount
            }
            continue
        }

        // 3. Image link ![alt](url) -> render alt as link (or text if invalid url)
        if (ch == '!' && i + 1 < len && text[i + 1] == '[') {
            val linkResult = tryParseLink(text, i + 1, depth)
            if (linkResult != null) {
                flushPlain()
                val altSpans = linkResult.first
                val url = linkResult.second
                val nextIdx = linkResult.third
                if (url != null) {
                    val effectiveLabel = altSpans.ifEmpty { listOf(MarkdownSpan.Text("Link")) }
                    spans.add(MarkdownSpan.Link(effectiveLabel, url))
                } else {
                    altSpans.forEach { appendSpanMerged(spans, it) }
                }
                i = nextIdx
                continue
            }
        }

        // 4. Markdown link [label](url)
        if (ch == '[') {
            val linkResult = tryParseLink(text, i, depth)
            if (linkResult != null) {
                flushPlain()
                val labelSpans = linkResult.first
                val url = linkResult.second
                val nextIdx = linkResult.third
                if (url != null) {
                    spans.add(MarkdownSpan.Link(labelSpans, url))
                } else {
                    labelSpans.forEach { appendSpanMerged(spans, it) }
                }
                i = nextIdx
                continue
            }
            plain.append('[')
            i++
            continue
        }

        // 5. Bare http:// or https:// URL
        if ((ch == 'h' || ch == 'H') && isUrlStartBoundary(text, i)) {
            val urlMatch = tryMatchBareUrl(text, i)
            if (urlMatch != null) {
                flushPlain()
                spans.add(MarkdownSpan.Link(listOf(MarkdownSpan.Text(urlMatch.first)), urlMatch.first))
                i = urlMatch.second
                continue
            }
        }

        // 6. Emphasis & Strikethrough delimiters
        if (ch == '*' || ch == '_' || ch == '~') {
            val delimiterResult = tryParseDelimitedSpan(text, i, depth)
            if (delimiterResult != null) {
                flushPlain()
                spans.add(delimiterResult.first)
                i = delimiterResult.second
                continue
            }
            // No closing match: consume the full run of identical marker chars safely to prevent re-checking partials
            val markerChar = ch
            var run = 0
            while (i + run < len && text[i + run] == markerChar) run++
            plain.append(text, i, i + run)
            i += run
            continue
        }

        plain.append(ch)
        i++
    }

    flushPlain()
    return spans
}

private fun appendTextSpan(spans: MutableList<MarkdownSpan>, value: String) {
    if (value.isEmpty()) return
    val last = spans.lastOrNull()
    if (last is MarkdownSpan.Text) {
        spans[spans.lastIndex] = MarkdownSpan.Text(last.text + value)
    } else {
        spans.add(MarkdownSpan.Text(value))
    }
}

private fun appendSpanMerged(spans: MutableList<MarkdownSpan>, span: MarkdownSpan) {
    if (span is MarkdownSpan.Text) {
        appendTextSpan(spans, span.text)
    } else {
        spans.add(span)
    }
}

private fun isEscapablePunctuation(ch: Char): Boolean {
    return ch in "\\`*_{}[]()#+-.!~>|"
}

private fun findClosingBackticks(text: String, start: Int, count: Int): Int {
    var i = start
    val len = text.length
    while (i < len) {
        if (text[i] == '`') {
            var run = 0
            while (i + run < len && text[i + run] == '`') run++
            if (run == count) return i
            i += run
        } else {
            i++
        }
    }
    return -1
}

private fun tryParseLink(
    text: String,
    openBracketIdx: Int,
    depth: Int
): Triple<List<MarkdownSpan>, String?, Int>? {
    val len = text.length
    var i = openBracketIdx + 1
    var bracketDepth = 1
    while (i < len && bracketDepth > 0) {
        when (text[i]) {
            '\\' -> i += if (i + 1 < len) 2 else 1
            '`' -> {
                var tickCount = 0
                while (i + tickCount < len && text[i + tickCount] == '`') tickCount++
                val closeTick = findClosingBackticks(text, i + tickCount, tickCount)
                i = if (closeTick != -1) closeTick + tickCount else i + tickCount
            }
            '[' -> {
                bracketDepth++
                i++
            }
            ']' -> {
                bracketDepth--
                if (bracketDepth == 0) break
                i++
            }
            else -> i++
        }
    }
    if (bracketDepth != 0 || i >= len) return null
    val closeBracketIdx = i
    if (closeBracketIdx + 1 >= len || text[closeBracketIdx + 1] != '(') return null

    // Find matching ')' allowing balanced parentheses inside URLs
    var j = closeBracketIdx + 2
    var parenDepth = 1
    while (j < len && parenDepth > 0) {
        when (text[j]) {
            '\\' -> j += if (j + 1 < len) 2 else 1
            '(' -> {
                parenDepth++
                j++
            }
            ')' -> {
                parenDepth--
                if (parenDepth == 0) break
                j++
            }
            else -> j++
        }
    }
    if (parenDepth != 0 || j >= len) return null

    val labelRaw = text.substring(openBracketIdx + 1, closeBracketIdx)
    val destRaw = text.substring(closeBracketIdx + 2, j).trim()
    val urlToken = extractUrlToken(destRaw)
    val sanitized = sanitizeMarkdownUrl(urlToken)
    val labelSpans = parseInlineSpans(labelRaw, depth + 1)
    return Triple(labelSpans, sanitized, j + 1)
}

private fun extractUrlToken(destRaw: String): String {
    if (destRaw.isEmpty()) return ""
    if (destRaw.startsWith('<')) {
        val close = destRaw.indexOf('>')
        if (close > 1) return destRaw.substring(1, close)
    }
    val wsIdx = destRaw.indexOfFirst { it.isWhitespace() }
    return if (wsIdx == -1) destRaw else destRaw.substring(0, wsIdx)
}

private fun isUrlStartBoundary(text: String, index: Int): Boolean {
    if (index > 0) {
        val prev = text[index - 1]
        if (prev.isLetterOrDigit() || prev == '/' || prev == '.') return false
    }
    return text.regionMatches(index, "https://", 0, 8, ignoreCase = true) ||
        text.regionMatches(index, "http://", 0, 7, ignoreCase = true)
}

private fun tryMatchBareUrl(text: String, start: Int): Pair<String, Int>? {
    var end = start
    val len = text.length
    while (end < len) {
        val c = text[end]
        if (c.isWhitespace() || c == '<' || c == '>' || c == '"' || c == '\'') break
        end++
    }
    var trimmedEnd = end
    while (trimmedEnd > start) {
        val last = text[trimmedEnd - 1]
        if (last in ".,;:!?") {
            trimmedEnd--
        } else if (last == ')') {
            val candidate = text.substring(start, trimmedEnd)
            val opens = candidate.count { it == '(' }
            val closes = candidate.count { it == ')' }
            if (closes > opens) trimmedEnd-- else break
        } else {
            break
        }
    }
    val sanitized = sanitizeMarkdownUrl(text.substring(start, trimmedEnd)) ?: return null
    return sanitized to trimmedEnd
}

private fun tryParseDelimitedSpan(
    text: String,
    start: Int,
    depth: Int
): Pair<MarkdownSpan, Int>? {
    val ch = text[start]
    var run = 0
    while (start + run < text.length && text[start + run] == ch) run++

    val candidates: List<String> = when (ch) {
        '*' -> when {
            run >= 3 -> listOf("***", "**", "*")
            run == 2 -> listOf("**", "*")
            else -> listOf("*")
        }
        '_' -> when {
            run >= 3 -> listOf("___", "__", "_")
            run == 2 -> listOf("__", "_")
            else -> listOf("_")
        }
        '~' -> if (run >= 2) listOf("~~") else emptyList()
        else -> emptyList()
    }

    for (marker in candidates) {
        val mLen = marker.length
        val contentStart = start + mLen
        if (contentStart >= text.length) continue
        if (text[contentStart].isWhitespace()) continue
        if (ch == '_' && start > 0 && isWordChar(text[start - 1])) continue

        val closeIdx = findClosingDelimiter(text, contentStart, marker)
        if (closeIdx > contentStart) {
            val inner = text.substring(contentStart, closeIdx)
            val children = parseInlineSpans(inner, depth + 1)
            val span = when (marker) {
                "***", "___" -> MarkdownSpan.BoldItalic(children)
                "**", "__" -> MarkdownSpan.Bold(children)
                "~~" -> MarkdownSpan.Strikethrough(children)
                "*", "_" -> MarkdownSpan.Italic(children)
                else -> continue
            }
            return span to (closeIdx + mLen)
        }
    }
    return null
}

private fun findClosingDelimiter(text: String, start: Int, marker: String): Int {
    val mLen = marker.length
    val markerChar = marker[0]
    val len = text.length
    var i = start

    while (i <= len - mLen) {
        val c = text[i]
        if (c == '\\') {
            i += if (i + 1 < len) 2 else 1
            continue
        }
        if (c == '`') {
            var tickCount = 0
            while (i + tickCount < len && text[i + tickCount] == '`') tickCount++
            val closeTick = findClosingBackticks(text, i + tickCount, tickCount)
            i = if (closeTick != -1) closeTick + tickCount else i + tickCount
            continue
        }
        if (c == markerChar && text.startsWith(marker, i)) {
            if (i > start && !text[i - 1].isWhitespace()) {
                val afterIdx = i + mLen
                val rightBoundaryOk = markerChar != '_' || afterIdx >= len || !isWordChar(text[afterIdx])
                // Ensure single-char * or _ does not steal the start of a ** or __ run
                val exactRunOk = mLen != 1 || afterIdx >= len || text[afterIdx] != markerChar
                if (rightBoundaryOk && exactRunOk) {
                    return i
                }
            }
            var run = 0
            while (i + run < len && text[i + run] == markerChar) run++
            i += run
            continue
        }
        i++
    }
    return -1
}

private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit()

fun buildMarkdownAnnotatedString(
    spans: List<MarkdownSpan>,
    linkColor: Color,
    codeBackground: Color,
    codeColor: Color,
    codeFontSize: TextUnit
): AnnotatedString = buildAnnotatedString {
    appendMarkdownSpans(
        spans = spans,
        linkColor = linkColor,
        codeBackground = codeBackground,
        codeColor = codeColor,
        codeFontSize = codeFontSize
    )
}

private fun AnnotatedString.Builder.appendMarkdownSpans(
    spans: List<MarkdownSpan>,
    linkColor: Color,
    codeBackground: Color,
    codeColor: Color,
    codeFontSize: TextUnit
) {
    for (span in spans) {
        when (span) {
            is MarkdownSpan.Text -> append(span.text)
            is MarkdownSpan.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendMarkdownSpans(span.children, linkColor, codeBackground, codeColor, codeFontSize)
            }
            is MarkdownSpan.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                appendMarkdownSpans(span.children, linkColor, codeBackground, codeColor, codeFontSize)
            }
            is MarkdownSpan.BoldItalic -> withStyle(
                SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
            ) {
                appendMarkdownSpans(span.children, linkColor, codeBackground, codeColor, codeFontSize)
            }
            is MarkdownSpan.Strikethrough -> withStyle(
                SpanStyle(textDecoration = TextDecoration.LineThrough)
            ) {
                appendMarkdownSpans(span.children, linkColor, codeBackground, codeColor, codeFontSize)
            }
            is MarkdownSpan.Code -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = codeFontSize,
                    background = codeBackground,
                    color = codeColor
                )
            ) {
                append('\u00A0')
                append(span.code)
                append('\u00A0')
            }
            is MarkdownSpan.Link -> withLink(
                LinkAnnotation.Url(
                    url = span.url,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                )
            ) {
                appendMarkdownSpans(span.label, linkColor, codeBackground, codeColor, codeFontSize)
            }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    headingColor: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    style: TextStyle? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val fontFamily = ActiveAppFontFamily
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    if (blocks.isEmpty()) return

    val baseTextStyle = style ?: if (compact) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = color
        )
    } else {
        MaterialTheme.typography.bodyMedium.copy(
            fontFamily = fontFamily,
            color = color
        )
    }

    val codeFontSize = if (compact) 10.5.sp else 12.5.sp
    val codeBackground = colorScheme.surfaceContainerHighest
    val codeColor = colorScheme.onSurface
    val blockSpacing = if (compact) 5.dp else 8.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(blockSpacing)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val headingStyle = when (block.level) {
                        1 -> TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compact) 15.sp else 20.sp,
                            lineHeight = if (compact) 20.sp else 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = headingColor
                        )
                        2 -> TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compact) 13.5.sp else 17.sp,
                            lineHeight = if (compact) 18.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor
                        )
                        3 -> TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compact) 12.5.sp else 15.sp,
                            lineHeight = if (compact) 17.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor
                        )
                        else -> TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compact) 12.sp else 14.sp,
                            lineHeight = if (compact) 16.sp else 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = headingColor
                        )
                    }
                    val annotated = remember(block.spans, linkColor, codeBackground, codeColor, codeFontSize) {
                        buildMarkdownAnnotatedString(block.spans, linkColor, codeBackground, codeColor, codeFontSize)
                    }
                    Text(
                        text = annotated,
                        style = headingStyle,
                        modifier = Modifier.padding(top = if (compact) 2.dp else 4.dp)
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    val annotated = remember(block.spans, linkColor, codeBackground, codeColor, codeFontSize) {
                        buildMarkdownAnnotatedString(block.spans, linkColor, codeBackground, codeColor, codeFontSize)
                    }
                    Text(text = annotated, style = baseTextStyle)
                }

                is MarkdownBlock.BulletListItem -> {
                    val bulletGlyph = when (block.indent) {
                        0 -> "•"
                        1 -> "◦"
                        else -> "▪"
                    }
                    val annotated = remember(block.spans, linkColor, codeBackground, codeColor, codeFontSize) {
                        buildMarkdownAnnotatedString(block.spans, linkColor, codeBackground, codeColor, codeFontSize)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 12 + 2).dp)
                    ) {
                        Text(
                            text = bulletGlyph,
                            style = baseTextStyle.copy(
                                color = linkColor,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = annotated,
                            style = baseTextStyle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.NumberedListItem -> {
                    val annotated = remember(block.spans, linkColor, codeBackground, codeColor, codeFontSize) {
                        buildMarkdownAnnotatedString(block.spans, linkColor, codeBackground, codeColor, codeFontSize)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 12 + 2).dp)
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = tabularTextStyle(
                                baseTextStyle.copy(
                                    color = linkColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ),
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = annotated,
                            style = baseTextStyle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Blockquote -> {
                    val annotated = remember(block.spans, linkColor, codeBackground, codeColor, codeFontSize) {
                        buildMarkdownAnnotatedString(block.spans, linkColor, codeBackground, codeColor, codeFontSize)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.45f))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(linkColor.copy(alpha = 0.75f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = annotated,
                            style = baseTextStyle.copy(fontStyle = FontStyle.Italic),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceContainerHighest)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!block.language.isNullOrBlank()) {
                            Text(
                                text = block.language.uppercase(),
                                color = colorScheme.primary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = block.code,
                            color = colorScheme.onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = codeFontSize,
                            lineHeight = if (compact) 15.sp else 17.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                }

                MarkdownBlock.HorizontalRule -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        thickness = 1.dp,
                        color = colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}
