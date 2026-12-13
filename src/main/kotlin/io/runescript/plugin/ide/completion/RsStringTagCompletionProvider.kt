package io.runescript.plugin.ide.completion

import com.intellij.codeInsight.completion.CompletionParameters
import com.intellij.codeInsight.completion.CompletionResultSet
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.psi.util.parentOfType
import com.intellij.util.ProcessingContext
import io.runescript.plugin.lang.psi.RsElementTypes
import io.runescript.plugin.lang.psi.RsStringLiteralContent
import io.runescript.plugin.lang.psi.RsTokenTypesSets
import io.runescript.plugin.lang.psi.parametersBefore
import io.runescript.plugin.lang.psi.stringParameterTypes

internal class RsStringTagCompletionProvider : RsCompletionProviderBase() {
    override fun addCompletions(
        parameters: CompletionParameters,
        context: ProcessingContext,
        result: CompletionResultSet,
    ) {
        val text = parameters.editor.document.charsSequence
        val prefix = currentWordPrefix(text, parameters.offset)
        val start = parameters.offset - prefix.length - 1
        if (start < 0) return
        val matches = result.withPrefixMatcher(prefix)
        if (text[start] == ',') {
            val separator = parameters.originalFile.findElementAt(start) ?: return
            val control = separator.prevSibling ?: return
            if (control.node.elementType != RsElementTypes.STRING_PARAMETER_CONTROL || control.text == "text_pronoun") return
            val content = separator.parentOfType<RsStringLiteralContent>() ?: return
            for (name in content.parametersBefore(start).keys) {
                matches.addElement(LookupElementBuilder.create(name).withTypeText("string parameter"))
            }
            return
        }
        if (text.getOrNull(start) != '<') return
        val opener = parameters.originalFile.findElementAt(start) ?: return
        if (opener.node.elementType !in RsTokenTypesSets.STRING_TAGS) return

        fun suggest(
            name: String,
            kind: String,
            suffix: String = ">",
            caretInSuffix: Int = 1,
        ) {
            matches.addElement(
                LookupElementBuilder
                    .create(name)
                    .withTypeText(kind)
                    .withTailText(suffix, true)
                    .withInsertHandler { insertion, _ ->
                        val offset = insertion.tailOffset
                        val next = insertion.document.charsSequence.getOrNull(offset)
                        if (next == null || next == '"' || next == '>' || next.isWhitespace()) {
                            val end = if (next == '>') offset + 1 else offset
                            insertion.document.replaceString(offset, end, suffix)
                            insertion.editor.caretModel.moveToOffset(offset + caretInSuffix)
                            if (insertion.completionChar == suffix.first()) insertion.setAddCompletionChar(false)
                        }
                    },
            )
        }

        for (name in listOf("br", "str", "u", "gt", "lt", "at", "n", "shy", "nbh")) {
            suggest(name, "display tag")
        }
        for (name in listOf("col", "shad", "img")) {
            suggest(name, "display tag", "=>")
        }
        suggest("p", "display tag", ",>")

        suggest("switch", "parameter tag", ",>")
        suggest("cond", "parameter tag", ",,>")
        suggest("text_pronoun", "parameter tag", "()>")
        for ((prefixName, type) in stringParameterTypes) {
            suggest("${prefixName}_", "${type.representation} parameter", "=>", caretInSuffix = 0)
        }
        val content = opener.parentOfType<RsStringLiteralContent>() ?: return
        for (name in content.parametersBefore(start).keys) suggest(name, "string parameter")
    }
}
