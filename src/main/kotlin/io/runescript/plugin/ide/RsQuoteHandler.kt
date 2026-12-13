package io.runescript.plugin.ide

import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler
import io.runescript.plugin.lang.psi.RsElementTypes
import io.runescript.plugin.lang.psi.RsTokenTypesSets

class RsQuoteHandler :
    SimpleTokenSetQuoteHandler(
        RsElementTypes.STRING_START,
        RsElementTypes.STRING_PART,
        *RsTokenTypesSets.STRING_TAGS.types,
        RsElementTypes.STRING_END,
    )
