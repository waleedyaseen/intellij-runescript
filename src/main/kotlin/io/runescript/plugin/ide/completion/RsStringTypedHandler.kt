package io.runescript.plugin.ide.completion

import com.intellij.codeInsight.AutoPopupController
import com.intellij.codeInsight.editorActions.TypedHandlerDelegate
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import io.runescript.plugin.lang.RuneScript
import io.runescript.plugin.lang.psi.RsElementTypes

class RsStringTypedHandler : TypedHandlerDelegate() {
    override fun checkAutoPopup(
        charTyped: Char,
        project: Project,
        editor: Editor,
        file: PsiFile,
    ): Result {
        if ((charTyped != '<' && charTyped != '=') || file.language != RuneScript) return Result.CONTINUE
        val offset = editor.caretModel.offset
        AutoPopupController.getInstance(project).scheduleAutoPopup(editor) { updated ->
            when (updated.findElementAt(offset)?.node?.elementType) {
                RsElementTypes.STRING_INTERPOLATION_START,
                RsElementTypes.STRING_PARAMETER_TAG_START,
                RsElementTypes.STRING_PARAMETER_ASSIGN_START,
                RsElementTypes.STRING_PARAMETER_EQUAL,
                -> true

                else -> false
            }
        }
        return Result.CONTINUE
    }
}
