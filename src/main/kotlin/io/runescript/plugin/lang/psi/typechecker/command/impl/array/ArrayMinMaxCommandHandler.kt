package io.runescript.plugin.lang.psi.typechecker.command.impl.array

import io.runescript.plugin.lang.psi.typechecker.TypeCheckingContext
import io.runescript.plugin.lang.psi.typechecker.command.DynamicCommandHandler
import io.runescript.plugin.lang.psi.typechecker.type
import io.runescript.plugin.lang.psi.typechecker.type.MetaType
import io.runescript.plugin.lang.psi.typechecker.type.PrimitiveType
import io.runescript.plugin.lang.psi.typechecker.type.wrapped.ArrayType

/**
 * An implementation of [DynamicCommandHandler] that adds support for type checking
 * the `array_min` and `array_max` commands within scripts.
 *
 * Example:
 * ```
 * def_int $min = array_min($intarray);
 * def_int $max = array_max($intarray);
 * ```
 */
class ArrayMinMaxCommandHandler : DynamicCommandHandler {
    override fun TypeCheckingContext.typeCheck() {
        val array1Expr = checkArgument(0, ArrayType(MetaType.Any))
        val array1ExprType = array1Expr?.type

        // check the base signature matches
        if (!checkArgumentTypes(BASE_EXPECTED_TYPES) || array1ExprType !is ArrayType) {
            expression.type = MetaType.Error
            return
        }

        val longArrays = typeManager.getOptions(PrimitiveType.LONG).allowArray
        val inner = array1ExprType.inner
        if (inner != PrimitiveType.INT && inner != PrimitiveType.STRING && !(longArrays && inner == PrimitiveType.LONG)) {
            val expected = if (longArrays) "'intarray', 'stringarray', or 'longarray'" else "'intarray' or 'stringarray'"
            expression.reportError(diagnostics, INVALID_TYPE_MESSAGE, array1ExprType.representation, expected)
            expression.type = MetaType.Error
            return
        }

        expression.type = array1ExprType.inner
    }

    private companion object {
        const val INVALID_TYPE_MESSAGE = "Type mismatch: '%s' was given but %s was expected."
        val BASE_EXPECTED_TYPES = ArrayType(MetaType.Any)
    }
}
