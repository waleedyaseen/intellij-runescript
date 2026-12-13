package io.runescript.plugin.lang.lexer

import com.intellij.lexer.FlexAdapter
import com.intellij.lexer.LayeredLexer
import com.intellij.lexer.MergingLexerAdapter
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import io.runescript.plugin.lang.psi.RsElementTypes

open class RsLexerAdapter(
    lexerInfo: RsLexerInfo,
) : LayeredLexer(MergingLexerAdapter(FlexAdapter(_RsLexer(null, lexerInfo)), TokenSet.create(RsElementTypes.STRING_PART))) {
    init {
        val headers =
            arrayOf(
                RsElementTypes.STRING_PARAMETER_TAG_START,
                RsElementTypes.STRING_PARAMETER_ASSIGN_START,
                RsElementTypes.STRING_PARAMETER_REFERENCE,
            )
        for (header in headers) {
            registerSelfStoppingLayer(RsStringTagLexer(header), arrayOf(header), IElementType.EMPTY_ARRAY)
        }
    }
}
