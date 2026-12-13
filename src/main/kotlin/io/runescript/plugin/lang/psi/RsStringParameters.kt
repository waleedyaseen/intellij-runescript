package io.runescript.plugin.lang.psi

import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.DumbService
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.parentOfType

// A name may be available for completion without having a unique rename target on every return path.
private typealias Bindings = Map<String, RsStringParameterDeclaration?>

internal fun RsStringLiteralContent.parametersBefore(offset: Int): Map<String, RsStringParameterDeclaration?> =
    StringParameters().collect(composedString(), offset)

// Only a string inserted directly into another string shares its surrounding parameter stream.
internal tailrec fun RsStringLiteralContent.composedString(): RsStringLiteralContent {
    val interpolation = container() as? RsStringInterpolationExpression ?: return this
    if (interpolation.stringParameterDeclaration != null) return this
    val outer = interpolation.parent as? RsStringLiteralContent ?: return this
    return outer.composedString()
}

internal fun RsStringLiteralContent.container(): PsiElement {
    var expression = parent
    while (expression.parent is RsParExpression) expression = expression.parent
    return expression.parent
}

private class StringParameters {
    private val returns = mutableMapOf<RsScript, Bindings>()
    private val locals = mutableMapOf<RsLocalVariableDeclarationStatement, Bindings>()

    fun collect(
        content: RsStringLiteralContent,
        before: Int = Int.MAX_VALUE,
    ): Bindings {
        val result = linkedMapOf<String, RsStringParameterDeclaration?>()
        for (part in content.expressionList.filterIsInstance<RsStringInterpolationExpression>()) {
            if (part.textRange.startOffset >= before) break
            val declaration = part.stringParameterDeclaration
            if (declaration != null) {
                if (part.textRange.endOffset <= before) result[declaration.text] = declaration
            } else {
                result.putAll(parameters(part.expression, before))
            }
        }
        return result
    }

    private fun parameters(
        expression: RsExpression?,
        before: Int = Int.MAX_VALUE,
    ): Bindings =
        when {
            expression is RsParExpression -> parameters(expression.expression, before)
            expression is RsStringLiteralExpression -> collect(expression.stringLiteralContent, before)
            expression == null || expression.textRange.endOffset > before -> emptyMap()
            expression is RsLocalVariableExpression -> localParameters(expression)
            expression is RsGosubExpression -> returnedParameters(expression)
            else -> emptyMap()
        }

    private fun localParameters(use: RsLocalVariableExpression): Bindings {
        val target = use.reference?.resolve() ?: return emptyMap()
        val local = target.parent as? RsLocalVariableDeclarationStatement ?: return emptyMap()
        if (local.defineType.text != "def_string" || local.textRange.endOffset > use.textRange.startOffset) return emptyMap()
        return locals.getOrPut(local) {
            // A mutable string needs control-flow analysis. Never guess which write supplies a name.
            val script = local.parentOfType<RsScript>() ?: return emptyMap()
            val reassigned =
                PsiTreeUtil.findChildrenOfType(script.statementList, RsAssignmentStatement::class.java).any { assignment ->
                    assignment.expressionList.any {
                        it is RsLocalVariableExpression && it.textRange.startOffset < assignment.equal.textRange.startOffset &&
                            it.reference?.isReferenceTo(target) == true
                    }
                }
            if (reassigned) emptyMap() else parameters(local.initializer)
        }
    }

    private fun returnedParameters(call: RsGosubExpression): Bindings {
        ProgressManager.checkCanceled()
        if (DumbService.isDumb(call.project)) return emptyMap()
        val script = call.reference?.resolve() as? RsScript ?: return emptyMap()
        returns[script]?.let { return it }
        // Break recursive calls and reuse summaries for repeated calls within this lookup.
        returns[script] = emptyMap()
        val paths =
            PsiTreeUtil
                .findChildrenOfType(script.statementList, RsReturnStatement::class.java)
                .map { parameters(it.expressionList.singleOrNull()) }
        val result =
            paths
                .flatMap { it.keys }
                .distinct()
                .associateWith { name ->
                    paths.first()[name]?.takeIf { declaration -> paths.all { it[name] == declaration } }
                }
        returns[script] = result
        return result
    }
}
