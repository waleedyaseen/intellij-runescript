package io.runescript.plugin.ide.refactoring

import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.refactoring.rename.inplace.MemberInplaceRenameHandler
import com.intellij.refactoring.rename.inplace.MemberInplaceRenamer
import io.runescript.plugin.lang.psi.RsScript
import io.runescript.plugin.lang.psi.RsStringParameterDeclaration
import io.runescript.plugin.lang.psi.stringParameterPrefix

class RsMemberInplaceRenameHandler : MemberInplaceRenameHandler() {
    override fun isAvailable(
        element: PsiElement?,
        editor: Editor,
        file: PsiFile,
    ): Boolean = element is RsScript || element is RsStringParameterDeclaration

    override fun createMemberRenamer(
        element: PsiElement,
        substituted: PsiNameIdentifierOwner,
        editor: Editor,
    ): MemberInplaceRenamer {
        val prefix =
            (substituted as? RsStringParameterDeclaration)?.name?.let(::stringParameterPrefix)
                ?: return super.createMemberRenamer(element, substituted, editor)

        // The variable renamer commits raw template text. Member rename restores the original PSI
        // first, so a temporary untyped name cannot turn the assignment into an interpolation.
        return object : MemberInplaceRenamer(substituted, element, editor) {
            override fun performRefactoring(): Boolean {
                val typed = myInsertedName
                if (!typed.isNullOrEmpty() && stringParameterPrefix(typed) == null) {
                    myInsertedName = "${prefix}_$typed"
                }
                return super.performRefactoring()
            }
        }
    }
}
