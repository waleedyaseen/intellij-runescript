package io.runescript.plugin.ide.completion

import com.intellij.codeInsight.completion.CompletionContributor
import com.intellij.codeInsight.completion.CompletionInitializationContext
import com.intellij.codeInsight.completion.CompletionType
import com.intellij.codeInsight.completion.CompletionUtil
import com.intellij.patterns.PlatformPatterns.psiElement
import com.intellij.patterns.PsiElementPattern
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import io.runescript.plugin.lang.RuneScript
import io.runescript.plugin.lang.doc.psi.api.RsDoc
import io.runescript.plugin.lang.psi.RsArgumentList
import io.runescript.plugin.lang.psi.RsElementTypes
import io.runescript.plugin.lang.psi.RsTokenTypesSets

class RsCompletionContributor : CompletionContributor() {
    init {
        extend(
            CompletionType.BASIC,
            base().and(notCommentOrString()),
            RsCompletionProvider(),
        )
        extend(
            CompletionType.BASIC,
            base(),
            RsStringTagCompletionProvider(),
        )
        extend(
            CompletionType.BASIC,
            base(),
            RsDocCompletionProvider(),
        )
    }

    override fun beforeCompletion(context: CompletionInitializationContext) {
        context.dummyIdentifier = computeDummyIdentifier(context)
    }

    private fun computeDummyIdentifier(context: CompletionInitializationContext): String {
        val element = context.file.findElementAt(context.startOffset)
        if (element != null && PsiTreeUtil.getParentOfType(element, RsDoc::class.java, false) != null) {
            return CompletionUtil.DUMMY_IDENTIFIER_TRIMMED
        }
        val text = context.editor.document.charsSequence
        val offset = context.startOffset
        val prefix = currentWordPrefix(text, offset)
        val start = offset - prefix.length
        val opener = if (start > 0 && text[start - 1] == '<') context.file.findElementAt(start - 1) else null
        val tag = opener != null && opener.node.elementType in RsTokenTypesSets.STRING_TAGS
        val closing = element?.node?.elementType
        if (tag || closing == RsElementTypes.STRING_INTERPOLATION_END || insideStringExpression(context)) {
            // A call-shaped dummy keeps <str...> eligible for command completion as well as parameter reads.
            val call = if (tag && !hasArgumentListAfter(context)) "()" else ""
            val end = if (closing == RsElementTypes.STRING_START) ">" else ""
            return CompletionUtil.DUMMY_IDENTIFIER_TRIMMED + call + end
        }
        val parent = element?.parent
        if (parent is RsArgumentList) {
            return CompletionUtil.DUMMY_IDENTIFIER_TRIMMED
        }
        if (prefix.isNotEmpty() && hasArgumentListAfter(context)) {
            return CompletionUtil.DUMMY_IDENTIFIER_TRIMMED
        }
        if (prefix.isNotEmpty()) {
            return ""
        }
        return "${CompletionUtil.DUMMY_IDENTIFIER};"
    }

    // Unfinished calls can lose their enclosing PSI. Check nearby tokens before inserting a statement terminator.
    private fun insideStringExpression(context: CompletionInitializationContext): Boolean {
        val offset = context.startOffset
        if (offset == 0) return false
        val document = context.editor.document
        val lineStart = document.getLineStartOffset(document.getLineNumber(offset))
        var leaf = context.file.findElementAt(offset - 1)
        while (leaf != null && leaf.textRange.startOffset >= lineStart) {
            when (leaf.node.elementType) {
                RsElementTypes.STRING_INTERPOLATION_START, RsElementTypes.STRING_PARAMETER_ASSIGN_START -> return true

                RsElementTypes.STRING_START,
                RsElementTypes.STRING_END,
                RsElementTypes.STRING_INTERPOLATION_END,
                RsElementTypes.SEMICOLON,
                RsElementTypes.LBRACE,
                RsElementTypes.RBRACE,
                -> return false
            }
            leaf = PsiTreeUtil.prevLeaf(leaf)
        }
        return false
    }

    private fun hasArgumentListAfter(context: CompletionInitializationContext): Boolean {
        val text = context.editor.document.charsSequence
        var offset = context.startOffset
        while (offset < text.length && text[offset].isWhitespace()) {
            offset++
        }
        return offset < text.length && text[offset] == '('
    }

    private fun base(): PsiElementPattern.Capture<PsiElement> =
        psiElement()
            .withLanguage(RuneScript)

    private fun notCommentOrString(): PsiElementPattern.Capture<PsiElement> =
        psiElement()
            .andNot(psiElement().inside(psiElement(RsDoc::class.java)))
            .andNot(psiElement().withElementType(RsTokenTypesSets.COMMENTS))
            .andNot(psiElement().withElementType(RsTokenTypesSets.STRING_ELEMENTS))
}
