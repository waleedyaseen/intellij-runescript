package io.runescript.plugin.ide.highlight

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import io.runescript.plugin.lang.doc.lexer.RsDocTokens
import io.runescript.plugin.lang.lexer.RsLexerInfo
import io.runescript.plugin.lang.psi.RsElementTypes.CHAR
import io.runescript.plugin.lang.psi.RsElementTypes.COLON
import io.runescript.plugin.lang.psi.RsElementTypes.COMMA
import io.runescript.plugin.lang.psi.RsElementTypes.IDENTIFIER
import io.runescript.plugin.lang.psi.RsElementTypes.INTEGER
import io.runescript.plugin.lang.psi.RsElementTypes.LONG
import io.runescript.plugin.lang.psi.RsElementTypes.SEMICOLON
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_END
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_CONTROL
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_FORMAT
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_NAME
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_REFERENCE
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_VALUE
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PART
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_START
import io.runescript.plugin.lang.psi.RsElementTypes.TYPE_LITERAL
import io.runescript.plugin.lang.psi.RsTokenTypes.BLOCK_COMMENT
import io.runescript.plugin.lang.psi.RsTokenTypes.LINE_COMMENT
import io.runescript.plugin.lang.psi.RsTokenTypesSets.BRACES
import io.runescript.plugin.lang.psi.RsTokenTypesSets.BRACKETS
import io.runescript.plugin.lang.psi.RsTokenTypesSets.KEYWORDS
import io.runescript.plugin.lang.psi.RsTokenTypesSets.OPERATORS
import io.runescript.plugin.lang.psi.RsTokenTypesSets.PARENS
import io.runescript.plugin.lang.psi.RsTokenTypesSets.STRING_TAGS

class RsSyntaxHighlighter(
    private val lexerInfo: RsLexerInfo,
) : SyntaxHighlighterBase() {
    override fun getHighlightingLexer(): Lexer = RsHighlightingLexer(lexerInfo)

    override fun getTokenHighlights(tokenType: IElementType): Array<TextAttributesKey> = pack(attributes[tokenType], attributes2[tokenType])

    companion object {
        private val attributes = mutableMapOf<IElementType, TextAttributesKey>()
        private val attributes2 = mutableMapOf<IElementType, TextAttributesKey>()

        init {
            attributes[IDENTIFIER] = RsSyntaxHighlighterColors.IDENTIFIER
            attributes[INTEGER] = RsSyntaxHighlighterColors.NUMBER
            attributes[LONG] = RsSyntaxHighlighterColors.NUMBER
            attributes[CHAR] = RsSyntaxHighlighterColors.STRING
            fillMap(attributes, KEYWORDS, RsSyntaxHighlighterColors.KEYWORD)
            attributes[TYPE_LITERAL] = RsSyntaxHighlighterColors.TYPE_LITERAL
            fillMap(
                attributes,
                TokenSet.create(STRING_START, STRING_PART, STRING_END),
                RsSyntaxHighlighterColors.STRING,
            )
            fillMap(attributes, STRING_TAGS, RsSyntaxHighlighterColors.STRING_TAG)
            attributes[STRING_PARAMETER_VALUE] = RsSyntaxHighlighterColors.TAG_VALUE
            attributes[STRING_PARAMETER_CONTROL] = RsSyntaxHighlighterColors.TAG_CONTROL
            attributes[STRING_PARAMETER_NAME] = RsSyntaxHighlighterColors.TAG_PARAMETER
            attributes[STRING_PARAMETER_REFERENCE] = RsSyntaxHighlighterColors.TAG_PARAMETER
            attributes[STRING_PARAMETER_FORMAT] = RsSyntaxHighlighterColors.TAG_FORMAT
            attributes[BLOCK_COMMENT] = RsSyntaxHighlighterColors.BLOCK_COMMENT
            attributes[LINE_COMMENT] = RsSyntaxHighlighterColors.LINE_COMMENT
            fillMap(attributes, OPERATORS, RsSyntaxHighlighterColors.OPERATION_SIGN)
            fillMap(attributes, BRACES, RsSyntaxHighlighterColors.BRACES)
            attributes[SEMICOLON] = RsSyntaxHighlighterColors.SEMICOLON
            attributes[COLON] = RsSyntaxHighlighterColors.COLON
            attributes[COMMA] = RsSyntaxHighlighterColors.COMMA
            fillMap(attributes, PARENS, RsSyntaxHighlighterColors.PARENTHESIS)
            fillMap(attributes, BRACKETS, RsSyntaxHighlighterColors.BRACKETS)

            fillMap(attributes, RsDocTokens.RSDOC_HIGHLIGHT_TOKENS, RsSyntaxHighlighterColors.DOC_COMMENT)
            attributes[RsDocTokens.TAG_NAME] = RsSyntaxHighlighterColors.DOC_COMMENT
            attributes2[RsDocTokens.TAG_NAME] = RsSyntaxHighlighterColors.DOC_COMMENT_TAG
            attributes2[RsDocTokens.MARKDOWN_LINK] = RsSyntaxHighlighterColors.DOC_COMMENT_LINK
        }
    }
}
