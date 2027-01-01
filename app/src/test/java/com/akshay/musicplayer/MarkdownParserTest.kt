package com.akshay.musicplayer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.components.MarkdownBlock
import com.akshay.musicplayer.ui.components.MarkdownSpan
import com.akshay.musicplayer.ui.components.MarkdownTableAlignment
import com.akshay.musicplayer.ui.components.buildMarkdownAnnotatedString
import com.akshay.musicplayer.ui.components.parseInlineSpans
import com.akshay.musicplayer.ui.components.parseMarkdownBlocks
import com.akshay.musicplayer.ui.components.sanitizeMarkdownUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parsesHeadingsAndIgnoresIssueNumbers() {
        val md = """
            # Release v1.6.3
            ## What's Changed ##
            ### Bug Fixes
            #### Details
            ###### Deep Heading
            Fixed #123 playback glitch
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(6, blocks.size)
        assertEquals(MarkdownBlock.Heading(1, listOf(MarkdownSpan.Text("Release v1.6.3"))), blocks[0])
        assertEquals(MarkdownBlock.Heading(2, listOf(MarkdownSpan.Text("What's Changed"))), blocks[1])
        assertEquals(MarkdownBlock.Heading(3, listOf(MarkdownSpan.Text("Bug Fixes"))), blocks[2])
        assertEquals(MarkdownBlock.Heading(4, listOf(MarkdownSpan.Text("Details"))), blocks[3])
        assertEquals(MarkdownBlock.Heading(4, listOf(MarkdownSpan.Text("Deep Heading"))), blocks[4])
        assertEquals(MarkdownBlock.Paragraph(listOf(MarkdownSpan.Text("Fixed #123 playback glitch"))), blocks[5])
    }

    @Test
    fun parsesInlineFormattingAndNestedSpans() {
        val spans = parseInlineSpans(
            "**bold** __also bold__ *italic* _also italic_ ***both*** ~~old~~ `code` and **bold with `inner`**"
        )

        assertTrue(spans.any { it == MarkdownSpan.Bold(listOf(MarkdownSpan.Text("bold"))) })
        assertTrue(spans.any { it == MarkdownSpan.Bold(listOf(MarkdownSpan.Text("also bold"))) })
        assertTrue(spans.any { it == MarkdownSpan.Italic(listOf(MarkdownSpan.Text("italic"))) })
        assertTrue(spans.any { it == MarkdownSpan.Italic(listOf(MarkdownSpan.Text("also italic"))) })
        assertTrue(spans.any { it == MarkdownSpan.BoldItalic(listOf(MarkdownSpan.Text("both"))) })
        assertTrue(spans.any { it == MarkdownSpan.Strikethrough(listOf(MarkdownSpan.Text("old"))) })
        assertTrue(spans.any { it == MarkdownSpan.Code("code") })
        assertTrue(
            spans.any {
                it == MarkdownSpan.Bold(
                    listOf(
                        MarkdownSpan.Text("bold with "),
                        MarkdownSpan.Code("inner")
                    )
                )
            }
        )
    }

    @Test
    fun preservesIntraWordUnderscoresAndEscapedChars() {
        val spans = parseInlineSpans("Pre_Builds v1_6_3 \\*escaped\\* and \\`tick\\`")
        assertEquals(
            listOf(MarkdownSpan.Text("Pre_Builds v1_6_3 *escaped* and `tick`")),
            spans
        )
    }

    @Test
    fun sanitizesLinksAndRejectsUnsafeSchemes() {
        assertEquals("https://github.com/Akshay-86/Mueso", sanitizeMarkdownUrl("https://github.com/Akshay-86/Mueso"))
        assertEquals("http://example.com/a", sanitizeMarkdownUrl("HTTP://example.com/a"))
        assertEquals("https://example.com/path", sanitizeMarkdownUrl("<https://example.com/path>"))
        assertNull(sanitizeMarkdownUrl("javascript:alert(1)"))
        assertNull(sanitizeMarkdownUrl("data:text/html,<script>"))
        assertNull(sanitizeMarkdownUrl("file:///etc/passwd"))
        assertNull(sanitizeMarkdownUrl("intent://scan/#Intent"))
        assertNull(sanitizeMarkdownUrl("relative/path.md"))
        assertNull(sanitizeMarkdownUrl("https://"))

        val spans = parseInlineSpans(
            "See [Mueso](https://github.com/Akshay-86/Mueso \"Repo\"), [Wiki](https://en.wikipedia.org/wiki/Foo_(bar)), [Bad](javascript:alert(1)), and https://example.com/changelog."
        )

        val links = spans.filterIsInstance<MarkdownSpan.Link>()
        assertEquals(3, links.size)
        assertEquals("https://github.com/Akshay-86/Mueso", links[0].url)
        assertEquals("https://en.wikipedia.org/wiki/Foo_(bar)", links[1].url)
        assertEquals("https://example.com/changelog", links[2].url)

        val annotated = buildMarkdownAnnotatedString(
            spans = spans,
            linkColor = Color.Blue,
            codeBackground = Color.DarkGray,
            codeColor = Color.White,
            codeFontSize = 11.sp
        )
        val urlAnnotations = annotated.getLinkAnnotations(0, annotated.length)
            .mapNotNull { (it.item as? LinkAnnotation.Url)?.url }
        assertEquals(
            listOf(
                "https://github.com/Akshay-86/Mueso",
                "https://en.wikipedia.org/wiki/Foo_(bar)",
                "https://example.com/changelog"
            ),
            urlAnnotations
        )
        assertTrue(annotated.text.contains("Bad"))
    }

    @Test
    fun parsesListsBlockquotesHorizontalRulesAndFencedCode() {
        val md = """
            - Bullet one
              * Nested bullet
            • Unicode bullet
            1. First item
            2. Second item
               1. Sub-item

            > Quoted **important** note
            > Second line

            ---

            ```kotlin
            val x = **not_bold**
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(9, blocks.size)
        assertEquals(MarkdownBlock.BulletListItem(0, listOf(MarkdownSpan.Text("Bullet one"))), blocks[0])
        assertEquals(MarkdownBlock.BulletListItem(1, listOf(MarkdownSpan.Text("Nested bullet"))), blocks[1])
        assertEquals(MarkdownBlock.BulletListItem(0, listOf(MarkdownSpan.Text("Unicode bullet"))), blocks[2])
        assertEquals(MarkdownBlock.NumberedListItem("1", 0, listOf(MarkdownSpan.Text("First item"))), blocks[3])
        assertEquals(MarkdownBlock.NumberedListItem("2", 0, listOf(MarkdownSpan.Text("Second item"))), blocks[4])
        assertEquals(MarkdownBlock.NumberedListItem("1", 1, listOf(MarkdownSpan.Text("Sub-item"))), blocks[5])
        assertTrue(blocks[6] is MarkdownBlock.Blockquote)
        assertEquals(MarkdownBlock.HorizontalRule, blocks[7])
        assertEquals(MarkdownBlock.CodeBlock("kotlin", "val x = **not_bold**"), blocks[8])
    }

    @Test
    fun handlesMalformedAndUnclosedMarkersWithoutInfiniteLoops() {
        val adversarialInputs = listOf(
            "",
            "   \n\n  ",
            "****",
            "***unclosed bold italic",
            "**unclosed bold",
            "*unclosed italic",
            "__unclosed__",
            "__unclosed",
            "~~unclosed",
            "`unclosed code",
            "``unclosed double",
            "[unclosed link](https://example.com",
            "![unclosed image",
            "\\",
            "```kotlin\nunclosed code block\n*still raw*"
        )

        for (input in adversarialInputs) {
            val blocks = parseMarkdownBlocks(input)
            for (block in blocks) {
                if (block is MarkdownBlock.Paragraph) {
                    val annotated = buildMarkdownAnnotatedString(
                        spans = block.spans,
                        linkColor = Color.Blue,
                        codeBackground = Color.Gray,
                        codeColor = Color.Black,
                        codeFontSize = 11.sp
                    )
                    assertTrue(annotated.text.length >= 0)
                }
            }
        }

        val unclosedFence = parseMarkdownBlocks("```bash\necho hello\n```")
        assertEquals(listOf(MarkdownBlock.CodeBlock("bash", "echo hello")), unclosedFence)

        val unclosedEofFence = parseMarkdownBlocks("```\nline 1\nline 2")
        assertEquals(listOf(MarkdownBlock.CodeBlock(null, "line 1\nline 2")), unclosedEofFence)
    }

    @Test
    fun buildsAnnotatedStringStylesCorrectly() {
        val spans = parseInlineSpans("**Bold** *Italic* ~~Strike~~ `Code`")
        val annotated = buildMarkdownAnnotatedString(
            spans = spans,
            linkColor = Color.Blue,
            codeBackground = Color.LightGray,
            codeColor = Color.Black,
            codeFontSize = 11.sp
        )

        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertTrue(annotated.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough })
        assertTrue(annotated.spanStyles.any { it.item.fontFamily == FontFamily.Monospace })
    }

    @Test
    fun parsesGfmTableWithAlignmentsAndOuterPipes() {
        val md = """
            | Feature | Status | Score | Notes |
            | --- | :--- | :---: | ---: |
            | Tables | Ready | 10 | Full support |
            | Search | Fixed | 9 | Restores filter |
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(1, blocks.size)
        val table = blocks[0] as MarkdownBlock.Table
        assertEquals(
            listOf(
                MarkdownTableAlignment.Start,
                MarkdownTableAlignment.Start,
                MarkdownTableAlignment.Center,
                MarkdownTableAlignment.End
            ),
            table.alignments
        )
        assertEquals(
            listOf(
                listOf(MarkdownSpan.Text("Feature")),
                listOf(MarkdownSpan.Text("Status")),
                listOf(MarkdownSpan.Text("Score")),
                listOf(MarkdownSpan.Text("Notes"))
            ),
            table.headers
        )
        assertEquals(2, table.rows.size)
        assertEquals(
            listOf(
                listOf(MarkdownSpan.Text("Tables")),
                listOf(MarkdownSpan.Text("Ready")),
                listOf(MarkdownSpan.Text("10")),
                listOf(MarkdownSpan.Text("Full support"))
            ),
            table.rows[0]
        )
        assertEquals(
            listOf(
                listOf(MarkdownSpan.Text("Search")),
                listOf(MarkdownSpan.Text("Fixed")),
                listOf(MarkdownSpan.Text("9")),
                listOf(MarkdownSpan.Text("Restores filter"))
            ),
            table.rows[1]
        )
    }

    @Test
    fun parsesTableWithoutOuterPipesAndSingleColumnTable() {
        val md = """
            Key | Value
            --- | ---:
            Version | 1.6.4

            | OnlyCol |
            | :---: |
            | Entry |
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(2, blocks.size)

        val first = blocks[0] as MarkdownBlock.Table
        assertEquals(listOf(MarkdownTableAlignment.Start, MarkdownTableAlignment.End), first.alignments)
        assertEquals(
            listOf(listOf(MarkdownSpan.Text("Key")), listOf(MarkdownSpan.Text("Value"))),
            first.headers
        )
        assertEquals(1, first.rows.size)

        val second = blocks[1] as MarkdownBlock.Table
        assertEquals(listOf(MarkdownTableAlignment.Center), second.alignments)
        assertEquals(listOf(listOf(MarkdownSpan.Text("OnlyCol"))), second.headers)
        assertEquals(listOf(listOf(listOf(MarkdownSpan.Text("Entry")))), second.rows)
    }

    @Test
    fun handlesEscapedPipesInlineCodePipesAndEscapedBackslash() {
        val md = """
            | Expression | Result |
            | --- | --- |
            | a \| b | literal pipe |
            | `x | y` | code pipe |
            | `p \| q` | escaped code pipe |
            | end\\| trailing slash |
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(1, blocks.size)
        val table = blocks[0] as MarkdownBlock.Table
        assertEquals(4, table.rows.size)
        assertEquals(listOf(MarkdownSpan.Text("a | b")), table.rows[0][0])
        assertEquals(listOf(MarkdownSpan.Text("literal pipe")), table.rows[0][1])
        assertEquals(listOf(MarkdownSpan.Code("x | y")), table.rows[1][0])
        assertEquals(listOf(MarkdownSpan.Text("code pipe")), table.rows[1][1])
        assertEquals(listOf(MarkdownSpan.Code("p | q")), table.rows[2][0])
        assertEquals(listOf(MarkdownSpan.Text("escaped code pipe")), table.rows[2][1])
        assertEquals(listOf(MarkdownSpan.Text("end\\")), table.rows[3][0])
        assertEquals(listOf(MarkdownSpan.Text("trailing slash")), table.rows[3][1])
    }

    @Test
    fun padsShortRowsAndTruncatesExtraCellsAndParsesInlineFormatting() {
        val md = """
            | **Item** | `Code` | [Docs](https://example.com) |
            | --- | --- | --- |
            | **Bold** | `fn()` | [Site](https://example.org) | Extra ignored |
            | Only one |
            | Two | *cells* |
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(1, blocks.size)
        val table = blocks[0] as MarkdownBlock.Table
        assertEquals(3, table.headers.size)
        assertEquals(listOf(MarkdownSpan.Bold(listOf(MarkdownSpan.Text("Item")))), table.headers[0])
        assertEquals(listOf(MarkdownSpan.Code("Code")), table.headers[1])
        assertEquals(
            listOf(MarkdownSpan.Link(listOf(MarkdownSpan.Text("Docs")), "https://example.com")),
            table.headers[2]
        )

        // Row 0 truncated to 3 cells with inline formatting preserved
        assertEquals(3, table.rows[0].size)
        assertEquals(listOf(MarkdownSpan.Bold(listOf(MarkdownSpan.Text("Bold")))), table.rows[0][0])
        assertEquals(listOf(MarkdownSpan.Code("fn()")), table.rows[0][1])
        assertEquals(
            listOf(MarkdownSpan.Link(listOf(MarkdownSpan.Text("Site")), "https://example.org")),
            table.rows[0][2]
        )

        // Row 1 padded to 3 cells
        assertEquals(3, table.rows[1].size)
        assertEquals(listOf(MarkdownSpan.Text("Only one")), table.rows[1][0])
        assertEquals(emptyList<MarkdownSpan>(), table.rows[1][1])
        assertEquals(emptyList<MarkdownSpan>(), table.rows[1][2])

        // Row 2 padded to 3 cells with italic preserved
        assertEquals(3, table.rows[2].size)
        assertEquals(listOf(MarkdownSpan.Text("Two")), table.rows[2][0])
        assertEquals(listOf(MarkdownSpan.Italic(listOf(MarkdownSpan.Text("cells")))), table.rows[2][1])
        assertEquals(emptyList<MarkdownSpan>(), table.rows[2][2])
    }

    @Test
    fun keepsMalformedTablesAndLonePipesAsParagraphs() {
        val cases = listOf(
            "A | B",
            "| A | B |\n| invalid | separator |\n| 1 | 2 |",
            "| A | B |\n| --- |\n| 1 | 2 |",
            "| A | B |\n| --- | --- |",
            "| --- |",
            "|",
            "||",
            "a \\| b\n--- | ---\n1 | 2",
            "| `unclosed | b |\n| --- | --- |"
        )

        for (md in cases) {
            val blocks = parseMarkdownBlocks(md)
            assertTrue("Expected no Table block for:\n$md\nGot: $blocks", blocks.none { it is MarkdownBlock.Table })
            assertTrue("Expected non-empty blocks for:\n$md", blocks.isNotEmpty())
        }
    }

    @Test
    fun tableInterruptsParagraphAndStopsAtNextBlockOrBlankLine() {
        val md = """
            Summary line
            | Col1 | Col2 |
            | --- | --- |
            | Val1 | Val2 |
            After blank? No, wait:
            Still no pipe so paragraph!
            - List item
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(4, blocks.size)
        assertEquals(MarkdownBlock.Paragraph(listOf(MarkdownSpan.Text("Summary line"))), blocks[0])
        val table = blocks[1] as MarkdownBlock.Table
        assertEquals(1, table.rows.size)
        assertEquals(
            MarkdownBlock.Paragraph(listOf(MarkdownSpan.Text("After blank? No, wait: Still no pipe so paragraph!"))),
            blocks[2]
        )
        assertEquals(MarkdownBlock.BulletListItem(0, listOf(MarkdownSpan.Text("List item"))), blocks[3])
    }
}
