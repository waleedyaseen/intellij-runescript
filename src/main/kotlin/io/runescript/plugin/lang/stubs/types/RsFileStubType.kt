package io.runescript.plugin.lang.stubs.types

import com.intellij.lang.ASTNode
import com.intellij.lang.PsiBuilderFactory
import com.intellij.psi.PsiElement
import com.intellij.psi.stubs.StubElement
import com.intellij.psi.stubs.StubInputStream
import com.intellij.psi.stubs.StubOutputStream
import com.intellij.psi.tree.IStubFileElementType
import io.runescript.plugin.ide.neptune.neptuneResolvedData
import io.runescript.plugin.lang.RuneScript
import io.runescript.plugin.lang.lexer.RsLexerAdapter
import io.runescript.plugin.lang.lexer.RsLexerInfo
import io.runescript.plugin.lang.parser.RsParser
import io.runescript.plugin.lang.stubs.RsFileStub

object RsFileStubType : IStubFileElementType<RsFileStub>(RuneScript) {
    override fun doParseContents(
        chameleon: ASTNode,
        psi: PsiElement,
    ): ASTNode? {
        val project = psi.project
        val languageForParser = getLanguageForParser(psi)
        val lexer = RsLexerAdapter(RsLexerInfo(psi.neptuneResolvedData))
        val builder =
            PsiBuilderFactory.getInstance().createBuilder(project, chameleon, lexer, languageForParser, chameleon.chars)
        return RsParser().parse(this, builder).firstChildNode
    }

    override fun getStubVersion() = 9

    override fun serialize(
        stub: RsFileStub,
        dataStream: StubOutputStream,
    ) {
    }

    override fun deserialize(
        dataStream: StubInputStream,
        parentStub: StubElement<*>?,
    ): RsFileStub = RsFileStub(null)

    override fun getExternalId() = "RuneScript.file"
}
