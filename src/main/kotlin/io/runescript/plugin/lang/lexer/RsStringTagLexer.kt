package io.runescript.plugin.lang.lexer

import com.intellij.lexer.LexerBase
import com.intellij.psi.tree.IElementType
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_ASSIGN_START
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_CONTROL
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_EQUAL
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_FORMAT
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_NAME
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_REFERENCE
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_PARAMETER_VALUE
import io.runescript.plugin.lang.psi.RsElementTypes.STRING_TAG

/**
 * Expose names as individual PSI leaves without changing how the outer lexer balances nested tags.
 */
internal class RsStringTagLexer(
    private val header: IElementType,
) : LexerBase() {
    private lateinit var buffer: CharSequence
    private var headerStart = 0
    private var start = 0
    private var end = 0
    private var limit = 0
    private var type: IElementType? = null

    override fun start(
        buffer: CharSequence,
        startOffset: Int,
        endOffset: Int,
        initialState: Int,
    ) {
        this.buffer = buffer
        headerStart = startOffset
        limit = endOffset
        end = startOffset
        advance()
    }

    override fun advance() {
        start = end
        if (start >= limit) {
            type = null
            return
        }
        val first = buffer[end++]
        type =
            when {
                start == headerStart -> if (header == STRING_PARAMETER_REFERENCE) STRING_TAG else header
                header == STRING_PARAMETER_ASSIGN_START -> assignment(first)
                header == STRING_PARAMETER_REFERENCE -> reference(first)
                first in DELIMITERS -> STRING_TAG
                else -> controlPart(first)
            }
    }

    private fun assignment(first: Char): IElementType {
        if (first == '=') return STRING_PARAMETER_EQUAL
        end = limit - 1
        return STRING_PARAMETER_NAME
    }

    private fun reference(first: Char): IElementType {
        if (first == '>' || first == ':') return STRING_TAG
        if (buffer[start - 1] == ':') {
            end = limit - 1
            return STRING_PARAMETER_FORMAT
        }
        while (end < limit - 1 && buffer[end] != ':') end++
        return STRING_PARAMETER_REFERENCE
    }

    private fun controlPart(first: Char): IElementType {
        while (end < limit && buffer[end] !in DELIMITERS) end++
        return when {
            start == headerStart + 1 -> STRING_PARAMETER_CONTROL
            buffer[start - 1] == ':' -> STRING_PARAMETER_FORMAT
            first.isDigit() || first == '-' -> STRING_PARAMETER_VALUE
            else -> STRING_PARAMETER_REFERENCE
        }
    }

    override fun getState() = 0

    override fun getTokenType() = type

    override fun getTokenStart() = start

    override fun getTokenEnd() = end

    override fun getBufferSequence() = buffer

    override fun getBufferEnd() = limit

    private companion object {
        private const val DELIMITERS = "<>/:=,()!&| "
    }
}
