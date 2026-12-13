package io.runescript.plugin.lang.psi.mixin

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceBase
import com.intellij.psi.search.LocalSearchScope
import com.intellij.psi.search.SearchScope
import com.intellij.psi.util.parentOfType
import com.intellij.util.IncorrectOperationException
import io.runescript.plugin.lang.psi.RsElementGenerator
import io.runescript.plugin.lang.psi.RsLocalVariableDeclarationStatement
import io.runescript.plugin.lang.psi.RsReturnStatement
import io.runescript.plugin.lang.psi.RsScript
import io.runescript.plugin.lang.psi.RsStringInterpolationExpression
import io.runescript.plugin.lang.psi.RsStringLiteralContent
import io.runescript.plugin.lang.psi.RsStringParameterDeclaration
import io.runescript.plugin.lang.psi.RsStringParameterRead
import io.runescript.plugin.lang.psi.composedString
import io.runescript.plugin.lang.psi.container
import io.runescript.plugin.lang.psi.isValidStringParameterRename
import io.runescript.plugin.lang.psi.parametersBefore

abstract class RsStringParameterDeclarationMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    RsStringParameterDeclaration {
    override fun getName(): String = stringParameterName.text

    override fun getNameIdentifier(): PsiElement = stringParameterName

    override fun getUseScope(): SearchScope {
        val root = parentOfType<RsStringLiteralContent>()?.composedString() ?: return LocalSearchScope.EMPTY
        when (root.container()) {
            is RsReturnStatement, is RsLocalVariableDeclarationStatement -> root.parentOfType<RsScript>()?.let { return it.useScope }
        }
        return LocalSearchScope(root)
    }

    override fun setName(name: String): PsiElement {
        stringParameterName.replace(replacementName(name))
        return this
    }
}

abstract class RsStringParameterReadMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    RsStringParameterRead {
    override fun getReference(): PsiReference =
        object : PsiReferenceBase<RsStringParameterRead>(this, TextRange.from(0, textLength), true) {
            override fun resolve(): RsStringParameterDeclaration? {
                val content = element.parentOfType<RsStringLiteralContent>() ?: return null
                return content.parametersBefore(element.textRange.startOffset)[element.text]
            }

            override fun handleElementRename(newElementName: String): PsiElement {
                element.stringParameterReference.replace(element.replacementName(newElementName))
                return element
            }
        }
}

private fun PsiElement.replacementName(name: String): PsiElement {
    if (!isValidStringParameterRename(text, name)) {
        throw IncorrectOperationException("Invalid string parameter name '$name' for '$text'")
    }
    val content = RsElementGenerator.createStringLiteralContent(project, "<$name=0><$name>")
    if (this is RsStringParameterRead) return content.stringParameterReadList.single().stringParameterReference
    val assignment = content.expressionList.single() as RsStringInterpolationExpression
    return assignment.stringParameterDeclaration!!.stringParameterName
}
