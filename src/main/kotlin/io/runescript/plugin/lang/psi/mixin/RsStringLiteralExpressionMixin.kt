package io.runescript.plugin.lang.psi.mixin

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.util.startOffset
import io.runescript.plugin.lang.psi.RsElementGenerator
import io.runescript.plugin.lang.psi.RsStringLiteralExpression
import io.runescript.plugin.lang.psi.isBasicContent
import io.runescript.plugin.lang.psi.isHookExpression
import io.runescript.plugin.lang.psi.refs.RsStringLiteralReference
import io.runescript.plugin.lang.psi.typechecker.type.PrimitiveType
import io.runescript.plugin.lang.psi.typechecker.typeCheckedType

abstract class RsStringLiteralExpressionMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    RsStringLiteralExpression {
    private val cachedReference by lazy { RsStringLiteralReference(this) }

    override fun getReference(): RsStringLiteralReference? {
        if (!stringLiteralContent.isBasicContent() || stringLiteralContent.isHookExpression()) {
            return null
        }
        if (typeCheckedType != PrimitiveType.STRING) {
            return cachedReference
        }
        return null
    }

    override fun getTextOffset(): Int {
        if (stringLiteralContent.isHookExpression()) {
            return -1
        }
        return stringLiteralContent.startOffset
    }

    override fun getNameIdentifier(): PsiElement? {
        if (!stringLiteralContent.isBasicContent() || stringLiteralContent.isHookExpression()) {
            return null
        }
        return stringLiteralContent
    }

    override fun getName(): String? = nameIdentifier?.text

    override fun setName(name: String): PsiElement {
        if (nameIdentifier == null) {
            return this
        }
        val newStringLiteralContent = RsElementGenerator.createStringLiteralContent(project, name)
        return stringLiteralContent.replace(newStringLiteralContent)
    }
}
