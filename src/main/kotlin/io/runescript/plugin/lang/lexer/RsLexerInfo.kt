package io.runescript.plugin.lang.lexer

import io.runescript.plugin.ide.neptune.NeptuneResolvedData
import io.runescript.plugin.lang.psi.typechecker.type.TypeManager

class RsLexerInfo(
    val typeManager: TypeManager,
    val parameterizedStrings: Boolean = true,
) {
    constructor(data: NeptuneResolvedData) : this(data.types, data.parameterizedStrings)
}
