package io.runescript.plugin.ide.highlight

import com.intellij.openapi.editor.colors.TextAttributesKey
import io.runescript.plugin.lang.parser.RsParserTestCase

class RsStringTagHighlightingTest : RsParserTestCase() {
    fun testNestedStringTagColorsAfterEditing() {
        myFixture.configureByText(
            "tags.cs2",
            """
            [proc,progress](int ${"$"}xp)(string)
            return("<int_xpp=${"$"}xp><switch,int_xpp,<int_xpp:percent_<caret>z>,- <col=ff0000>COMPLETE!</col>,>");
            """.trimIndent(),
        )
        myFixture.type("1_")
        with(RsSyntaxHighlighterColors) {
            assertColor("int_xpp=", TAG_PARAMETER)
            assertColor("switch", TAG_CONTROL)
            assertColor("int_xpp,", TAG_PARAMETER)
            assertColor("int_xpp:", TAG_PARAMETER)
            assertColor("percent_1_z", TAG_FORMAT)
            assertColor("<col=ff0000>", STRING_TAG, wholeToken = true)
            assertColor("COMPLETE!", STRING)
            assertColor("</col>", STRING_TAG, wholeToken = true)
            assertColor(",>", STRING_TAG)
        }
    }

    fun testControlTagsAndEscapedBranchText() {
        myFixture.configureByText(
            "tags.cs2",
            """
            [proc,main](int ${"$"}n)(string)
            return("<int_n=${"$"}n><cond,int_n<5,<switch,int_n,a\,b,c\>d,>,<text_pronoun(sir,madam,"")>>");
            """.trimIndent(),
        )
        with(RsSyntaxHighlighterColors) {
            assertColor("cond", TAG_CONTROL)
            assertColor("int_n<", TAG_PARAMETER)
            assertColor("5", TAG_VALUE)
            assertColor("switch", TAG_CONTROL)
            assertColor(",b", STRING)
            assertColor(">d", STRING)
            assertColor("text_pronoun", TAG_CONTROL)
            assertColor("madam", STRING)
        }
    }

    private fun assertColor(
        fragment: String,
        key: TextAttributesKey,
        wholeToken: Boolean = false,
    ) {
        val editor = myFixture.editor
        val offset = editor.document.charsSequence.indexOf(fragment)
        assertTrue("Missing $fragment", offset >= 0)
        val iterator = editor.highlighter.createIterator(offset)
        assertEquals(fragment, key, iterator.textAttributesKeys.single())
        if (wholeToken) assertEquals(fragment, editor.document.text.substring(iterator.start, iterator.end))
    }
}
