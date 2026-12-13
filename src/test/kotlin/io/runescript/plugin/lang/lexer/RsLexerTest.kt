package io.runescript.plugin.lang.lexer

import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import io.runescript.plugin.ide.highlight.RsSyntaxHighlighter
import io.runescript.plugin.ide.highlight.RsSyntaxHighlighterColors
import io.runescript.plugin.ide.neptune.DEFAULT_RESOLVED_DATA
import io.runescript.plugin.lang.psi.RsElementTypes
import io.runescript.plugin.lang.psi.RsTokenTypes

class RsLexerTest : BasePlatformTestCase() {
    fun testCommentsAndBadCharactersLex() {
        assertTokenTypes(
            """
            // line
            /** doc */
            /* block */
            /**/
            /* eof
            """,
            RsTokenTypes.LINE_COMMENT,
            RsTokenTypes.DOC_COMMENT,
            RsTokenTypes.BLOCK_COMMENT,
            RsTokenTypes.BLOCK_COMMENT,
            RsTokenTypes.BLOCK_COMMENT,
        )
    }

    fun testDocCommentAtEofLex() {
        assertTokenTypes("/** eof", RsTokenTypes.DOC_COMMENT)
    }

    fun testBadCharactersLex() {
        assertTokenTypes("`", TokenType.BAD_CHARACTER)
    }

    fun testFixedKeywordsLex() {
        assertTokenTypes(
            "if else while true false null case default calc return",
            RsElementTypes.IF,
            RsElementTypes.ELSE,
            RsElementTypes.WHILE,
            RsElementTypes.TRUE,
            RsElementTypes.FALSE,
            RsElementTypes.NULL,
            RsElementTypes.CASE,
            RsElementTypes.DEFAULT,
            RsElementTypes.CALC,
            RsElementTypes.RETURN,
        )
    }

    fun testStringTagsEscapesAndInterpolationLex() {
        assertTokenTypes(
            """"a\n<col=ff00ff><br></col><img=1><shad=<calc(1 + 2)>z"""",
            RsElementTypes.STRING_START,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_INTERPOLATION_START,
            RsElementTypes.CALC,
            RsElementTypes.LPAREN,
            RsElementTypes.INTEGER,
            RsElementTypes.PLUS,
            RsElementTypes.INTEGER,
            RsElementTypes.RPAREN,
            RsElementTypes.STRING_INTERPOLATION_END,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_END,
        )
    }

    fun testCharacterLiteralsLex() {
        assertTokenTypes(
            "'a' '\\\\' '\\''",
            RsElementTypes.CHAR,
            RsElementTypes.CHAR,
            RsElementTypes.CHAR,
        )
    }

    fun testParameterizedStringsLex() {
        assertTokenTypes(
            """"<str0><switch,int5,"green","red",none><int_value=calc(1 + 2)><at><n><shy><nbh><p,1>"""",
            RsElementTypes.STRING_START,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PARAMETER_REFERENCE,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PARAMETER_TAG_START,
            RsElementTypes.STRING_PARAMETER_CONTROL,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PARAMETER_REFERENCE,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_PARAMETER_TAG_END,
            RsElementTypes.STRING_PARAMETER_ASSIGN_START,
            RsElementTypes.STRING_PARAMETER_NAME,
            RsElementTypes.STRING_PARAMETER_EQUAL,
            RsElementTypes.CALC,
            RsElementTypes.LPAREN,
            RsElementTypes.INTEGER,
            RsElementTypes.PLUS,
            RsElementTypes.INTEGER,
            RsElementTypes.RPAREN,
            RsElementTypes.STRING_INTERPOLATION_END,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_TAG,
            RsElementTypes.STRING_END,
        )
    }

    fun testLegacyBareNameRemainsAnOrdinaryInterpolation() {
        val lexer = RsLexerAdapter(RsLexerInfo(DEFAULT_RESOLVED_DATA.types, parameterizedStrings = false))
        lexer.start(""""<str_name>"""")
        assertEquals(RsElementTypes.STRING_START, lexer.tokenType)
        lexer.advance()
        assertEquals(RsElementTypes.STRING_INTERPOLATION_START, lexer.tokenType)
        lexer.advance()
        assertEquals("str_name", lexer.tokenText)
        assertEquals(RsElementTypes.IDENTIFIER, lexer.tokenType)
    }

    fun testParameterHighlightingIsLocalToOneLegacyString() {
        val highlighter = RsSyntaxHighlighter(RsLexerInfo(DEFAULT_RESOLVED_DATA.types, parameterizedStrings = false))
        val lexer = highlighter.highlightingLexer
        lexer.start(""""<int_xpp=1><int_xpp><switch,int_xpp,<int_xpp:percent_1_z>,<col=ff0000>COMPLETE!</col>,>" "<str_name>"""")
        val tagKeys = with(RsSyntaxHighlighterColors) { setOf(TAG_VALUE, TAG_CONTROL, TAG_PARAMETER, TAG_FORMAT) }
        val tags = mutableListOf<Pair<String, TextAttributesKey>>()
        val identifiers = mutableListOf<String>()
        while (lexer.tokenType != null) {
            val key = highlighter.getTokenHighlights(lexer.tokenType!!).singleOrNull()
            if (key != null && key in tagKeys) tags.add(lexer.tokenText to key)
            if (lexer.tokenType == RsElementTypes.IDENTIFIER) identifiers.add(lexer.tokenText)
            lexer.advance()
        }
        assertEquals(
            listOf(
                "int_xpp" to RsSyntaxHighlighterColors.TAG_PARAMETER,
                "int_xpp" to RsSyntaxHighlighterColors.TAG_PARAMETER,
                "switch" to RsSyntaxHighlighterColors.TAG_CONTROL,
                "int_xpp" to RsSyntaxHighlighterColors.TAG_PARAMETER,
                "int_xpp" to RsSyntaxHighlighterColors.TAG_PARAMETER,
                "percent_1_z" to RsSyntaxHighlighterColors.TAG_FORMAT,
            ),
            tags,
        )
        assertEquals(listOf("str_name"), identifiers)
    }

    fun testParameterHighlightingAndGreaterThanOrEqual() {
        val highlighter = RsSyntaxHighlighter(RsLexerInfo(DEFAULT_RESOLVED_DATA))
        val lexer = highlighter.highlightingLexer
        lexer.start(""""<int0=42>=<int0><str><switch,int0,x,y>" >=""")
        val highlights = mutableListOf<String>()
        while (lexer.tokenType != null) {
            val keys = highlighter.getTokenHighlights(lexer.tokenType!!)
            if (RsSyntaxHighlighterColors.STRING_TAG in keys) highlights.add(lexer.tokenText)
            if (lexer.tokenText == "42") assertTrue(RsSyntaxHighlighterColors.NUMBER in keys)
            if (lexer.tokenText == ">=") assertEquals(RsElementTypes.GTE, lexer.tokenType)
            lexer.advance()
        }
        assertEquals(listOf("<", "=", ">", "<", ">", "<str>", "<", ",", ",", ",", ">"), highlights)
    }

    fun testJumpAndAdvancedNamesLex() {
        assertTokenTypes(
            "@target ${'$'}return ${'$'}123",
            RsElementTypes.AT,
            RsElementTypes.IDENTIFIER,
            RsElementTypes.DOLLAR,
            RsElementTypes.RETURN,
            RsElementTypes.DOLLAR,
            RsElementTypes.INTEGER,
        )
    }

    fun testBadCharacterInsideStringLex() {
        assertTokenTypes(
            """"bad\q"""",
            RsElementTypes.STRING_START,
            RsElementTypes.STRING_PART,
            TokenType.BAD_CHARACTER,
            RsElementTypes.STRING_PART,
            RsElementTypes.STRING_END,
        )
    }

    fun testNumericAndOperatorTokensLex() {
        assertTokenTypes(
            """
            -1 +2 0x2a -0x2a 123L -0x7bL ++ --
            ! > >= < <= = & | + - * / % ~ ^ $ , : ; ( ) { } [ ]
            """,
            RsElementTypes.INTEGER,
            RsElementTypes.INTEGER,
            RsElementTypes.INTEGER,
            RsElementTypes.INTEGER,
            RsElementTypes.LONG,
            RsElementTypes.LONG,
            RsElementTypes.PLUS,
            RsElementTypes.PLUS,
            RsElementTypes.MINUS,
            RsElementTypes.MINUS,
            RsElementTypes.EXCEL,
            RsElementTypes.GT,
            RsElementTypes.GTE,
            RsElementTypes.LT,
            RsElementTypes.LTE,
            RsElementTypes.EQUAL,
            RsElementTypes.AMPERSAND,
            RsElementTypes.BAR,
            RsElementTypes.PLUS,
            RsElementTypes.MINUS,
            RsElementTypes.STAR,
            RsElementTypes.SLASH,
            RsElementTypes.PERCENT,
            RsElementTypes.TILDE,
            RsElementTypes.CARET,
            RsElementTypes.DOLLAR,
            RsElementTypes.COMMA,
            RsElementTypes.COLON,
            RsElementTypes.SEMICOLON,
            RsElementTypes.LPAREN,
            RsElementTypes.RPAREN,
            RsElementTypes.LBRACE,
            RsElementTypes.RBRACE,
            RsElementTypes.LBRACKET,
            RsElementTypes.RBRACKET,
        )
    }

    fun testDynamicTypeKeywordsLexFromTypeManager() {
        assertTokenTypes(
            "int def_int switch_int proc",
            RsElementTypes.TYPE_LITERAL,
            RsElementTypes.DEFINE_TYPE,
            RsElementTypes.SWITCH,
            RsElementTypes.IDENTIFIER,
        )
    }

    private fun assertTokenTypes(
        text: String,
        vararg expected: IElementType,
    ) {
        assertEquals(expected.toList(), tokenTypes(text.trimIndent()))
    }

    private fun tokenTypes(text: String): List<IElementType> {
        val lexer = RsLexerAdapter(RsLexerInfo(DEFAULT_RESOLVED_DATA.types))
        lexer.start(text)
        val tokens = mutableListOf<IElementType>()
        while (true) {
            val tokenType = lexer.tokenType ?: break
            if (tokenType != TokenType.WHITE_SPACE) {
                tokens.add(tokenType)
            }
            lexer.advance()
        }
        return tokens
    }
}
