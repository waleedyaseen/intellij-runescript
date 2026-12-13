package io.runescript.plugin.ide.refactoring

import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.parentOfType
import com.intellij.refactoring.rename.RenameInputValidator
import com.intellij.refactoring.rename.RenamePsiElementProcessor
import com.intellij.refactoring.rename.UnresolvableCollisionUsageInfo
import com.intellij.usageView.UsageInfo
import com.intellij.util.ProcessingContext
import io.runescript.plugin.ide.RsBundle
import io.runescript.plugin.lang.psi.RsStringLiteralContent
import io.runescript.plugin.lang.psi.RsStringParameterDeclaration
import io.runescript.plugin.lang.psi.RsStringParameterRead
import io.runescript.plugin.lang.psi.composedString
import io.runescript.plugin.lang.psi.isValidStringParameterRename
import io.runescript.plugin.lang.psi.parametersBefore

class RsStringParameterRenameValidator : RenameInputValidator {
    override fun getPattern() = PlatformPatterns.psiElement(RsStringParameterDeclaration::class.java)

    override fun isInputValid(
        newName: String,
        element: PsiElement,
        context: ProcessingContext,
    ): Boolean {
        if (newName == element.text) return true
        if (!isValidStringParameterRename(element.text, newName)) return false
        val root = element.parentOfType<RsStringLiteralContent>()?.composedString() ?: return false
        return !root.usesParameterName(newName)
    }
}

// Check callers once IntelliJ has collected the actual usages, not on every keystroke in Rename.
class RsStringParameterRenameProcessor : RenamePsiElementProcessor() {
    override fun canProcessElement(element: PsiElement) = element is RsStringParameterDeclaration

    override fun findCollisions(
        element: PsiElement,
        newName: String,
        allRenames: Map<out PsiElement, String>,
        result: MutableList<UsageInfo>,
    ) {
        if (element.text == newName) return
        val strings =
            result
                .mapNotNull { it.element?.parentOfType<RsStringLiteralContent>()?.composedString() }
                .toSet()
        for (string in strings) {
            if (!string.usesParameterName(newName)) continue
            result.add(
                object : UnresolvableCollisionUsageInfo(string, element) {
                    override fun getDescription() = RsBundle.message("refactoring.error.duplicate.string.parameter", newName)
                },
            )
        }
    }
}

private fun RsStringLiteralContent.usesParameterName(name: String): Boolean =
    name in parametersBefore(Int.MAX_VALUE) ||
        PsiTreeUtil.findChildrenOfType(this, RsStringParameterRead::class.java).any {
            it.text == name && it.parentOfType<RsStringLiteralContent>()?.composedString() == this
        }
