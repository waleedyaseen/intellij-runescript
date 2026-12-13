package io.runescript.plugin.ide.refactoring

import com.intellij.codeInsight.template.impl.TemplateManagerImpl
import com.intellij.openapi.application.impl.NonBlockingReadActionImpl
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.refactoring.BaseRefactoringProcessor
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.util.ProcessingContext
import io.runescript.plugin.ide.doc.RsDocumentationProvider
import io.runescript.plugin.ide.highlight.RsSyntaxHighlighterColors
import io.runescript.plugin.lang.parser.RsParserTestCase
import io.runescript.plugin.lang.psi.RsStringParameterDeclaration

class RsStringParameterRenameTest : RsParserTestCase() {
    fun testParameterFromProcReturnResolvesAndRenamesAcrossFiles() {
        val helper =
            myFixture.addFileToProject(
                "pack.cs2",
                """
                [proc,ps_pack_num](int ${"$"}int)(string)
                return("<str_num=enum(int, string, enum_6101, ${"$"}int)><int_num=${"$"}int>");
                """.trimIndent(),
            )
        val source =
            """
            [proc,main](int ${"$"}build_max, dbrow ${"$"}facility_row)(boolean, string)
            return(false, "<~ps_pack_num(${"$"}build_max)>You can only build a maximum of <col=ff981f><"<cond,str_num,<str_num>,<int_num:spacer>>"> <lowercase(db_getfield(${"$"}facility_row, sailing_boat_facility:name, 0))></col> or related facility on your boat.");
            """.trimIndent()
        val caller = myFixture.configureByText("boat.cs2", source.replace("cond,str_num", "cond,str_<caret>num"))
        val target = myFixture.elementAtCaret
        assertInstanceOf(target, RsStringParameterDeclaration::class.java)
        assertEquals(helper, target.containingFile)
        assertEquals("str_num", target.text)
        val read = caller.findReferenceAt(source.indexOf("<str_num>") + 1)
        assertEquals(target, read?.resolve())
        val formatted = caller.findReferenceAt(source.indexOf("int_num:"))
        assertEquals("int_num", formatted?.resolve()?.text)
        val hover = RsDocumentationProvider().generateHoverDoc(target, caller.findElementAt(myFixture.caretOffset))
        assertTrue(hover.orEmpty().contains("enum_6101"))
        val iterator = myFixture.editor.highlighter.createIterator(source.indexOf("int_num:"))
        assertEquals(RsSyntaxHighlighterColors.TAG_PARAMETER, iterator.textAttributesKeys.single())
        assertEquals(2, ReferencesSearch.search(target).findAll().size)
        myFixture.renameElementAtCaret("str_count")
        myFixture.checkResult(source.replace("str_num", "str_count"))
        assertTrue(helper.text.contains("<str_count=enum("))
    }

    fun testInlineRenameFromExternalRead() {
        val helper = myFixture.addFileToProject("pack.cs2", "[proc,pack]()(string)\nreturn(\"<int_num=1>\");")
        renameInline("[proc,main]()(string)\nreturn(\"<~pack()><int_<caret>num:spacer>\");", "count")
        myFixture.checkResult("[proc,main]()(string)\nreturn(\"<~pack()><int_count:spacer>\");")
        assertTrue(helper.text.contains("<int_count=1>"))
    }

    fun testRenameDetectsConflictingParameterInCaller() {
        val helper = myFixture.addFileToProject("pack.cs2", "[proc,pack]()(string)\nreturn(\"<int_num=1>\");")
        val source = "[proc,main]()(string)\nreturn(\"<~pack()><int_count=2><int_<caret>num:spacer>\");"
        myFixture.configureByText("main.cs2", source)
        try {
            myFixture.renameElementAtCaret("int_count")
            fail("Rename should have detected a collision in the caller")
        } catch (conflict: BaseRefactoringProcessor.ConflictsInTestsException) {
            assertTrue(conflict.message.orEmpty().contains("int_count"))
        }
        assertTrue(helper.text.contains("<int_num=1>"))
        myFixture.checkResult(source.replace("<caret>", ""))
    }

    fun testParametersFollowExplicitStringCompositionAndShadowingOnly() {
        val file =
            myFixture.configureByText(
                "main.cs2",
                """
                [proc,main]()(string)
                def_string ${"$"}pack = "<int_num=1>";
                def_string ${"$"}other = "<int_num>";
                return("<${"$"}pack><"<int_num:spacer><int_num=2>"><int_num>");
                """.trimIndent(),
            )

        fun target(offset: Int) = file.findReferenceAt(offset)?.resolve()

        assertNull(target(file.text.indexOf("<int_num>") + 1))
        val first = checkNotNull(target(file.text.indexOf("int_num:")))
        val second = checkNotNull(target(file.text.lastIndexOf("int_num")))
        assertEquals(file.text.indexOf("int_num=1"), first.textOffset)
        assertEquals(file.text.indexOf("int_num=2"), second.textOffset)
        assertEquals(1, ReferencesSearch.search(first).findAll().size)
    }

    fun testRecursiveAndAmbiguousReturnsDoNotBindToAnArbitraryDeclaration() {
        val file =
            myFixture.configureByText(
                "main.cs2",
                """
                [proc,pack](int ${"$"}n)(string)
                if (${"$"}n = 0) { return("<int_num=1>"); }
                return("<~pack(0)><int_num=2>");
                [proc,main]()(string)
                return("<~pack(1)><int_num>");
                """.trimIndent(),
            )
        val read = checkNotNull(file.findReferenceAt(file.text.lastIndexOf("int_num")))
        assertNull(read.resolve())
    }

    fun testMutableStringDoesNotExportItsInitialParameters() {
        val file =
            myFixture.configureByText(
                "main.cs2",
                """
                [proc,main]()(string)
                def_string ${"$"}pack = "<int_stale=1>";
                ${"$"}pack = "";
                return("<${"$"}pack><int_stale>");
                """.trimIndent(),
            )
        val read = checkNotNull(file.findReferenceAt(file.text.lastIndexOf("int_stale")))
        assertNull(read.resolve())
    }

    private fun renameInline(
        source: String,
        name: String,
    ) {
        TemplateManagerImpl.setTemplateTesting(testRootDisposable)
        myFixture.configureByText("boosts.cs2", source)
        val editor = myFixture.editor
        editor.settings.isVariableInplaceRenameEnabled = true
        myFixture.performEditorAction("RenameElement")
        val template = checkNotNull(TemplateManagerImpl.getTemplateState(editor)) { "Inline rename did not start" }
        myFixture.type(name)
        // Simulate a pause while the temporary name may parse as an ordinary interpolation.
        PsiDocumentManager.getInstance(project).commitAllDocuments()
        template.gotoEnd(false)
        NonBlockingReadActionImpl.waitForAsyncTaskCompletion()
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        PsiDocumentManager.getInstance(project).commitAllDocuments()
    }

    fun testInlineRenameKeepsTypePrefixAndHighlighting() {
        renameInline(
            """
            [proc,main](int ${"$"}n)(string)
            return("<int_xpp_sw=0><int_x<caret>pp=${"$"}n><switch,int_xpp_sw,<int_xpp:percent_1_z>,- <col=ff0000>COMPLETE!</col>,>");
            """.trimIndent(),
            "hello",
        )
        myFixture.checkResult(
            """
            [proc,main](int ${"$"}n)(string)
            return("<int_xpp_sw=0><int_hello=${"$"}n><switch,int_xpp_sw,<int_hello:percent_1_z>,- <col=ff0000>COMPLETE!</col>,>");
            """.trimIndent(),
        )
        val offset = myFixture.file.text.indexOf("int_hello:")
        val reference = myFixture.file.findReferenceAt(offset)
        assertEquals("int_hello", reference?.resolve()?.text)
        val iterator = myFixture.editor.highlighter.createIterator(offset)
        assertEquals(RsSyntaxHighlighterColors.TAG_PARAMETER, iterator.textAttributesKeys.single())
        myFixture.checkHighlighting(false, false, false)
    }

    fun testInlineRenameFromSelectorAcceptsFullName() {
        val source = "[proc,main]()(string)\nreturn(\"<int_x=1><switch,int_<caret>x,<int_x:spacer>,b,>\");"
        renameInline(source, "int_result")
        myFixture.checkResult("[proc,main]()(string)\nreturn(\"<int_result=1><switch,int_result,<int_result:spacer>,b,>\");")
    }

    fun testInlineRenameFromReadAvoidsCollision() {
        val source = "[proc,main]()(string)\nreturn(\"<int_x=1><int_y=2><int_<caret>x:spacer>\");"
        renameInline(source, "y")
        assertEquals(source.replace("<caret>", ""), myFixture.editor.document.text)
    }

    fun testInlineRenameFromReadKeepsLongPrefixAndScope() {
        val source = "[proc,main](long \$n)(string)\nreturn(\"<long_x=\$n><long_<caret>x:spacer><long_x=\$n><long_x>\");"
        renameInline(source, "total")
        myFixture.checkResult("[proc,main](long \$n)(string)\nreturn(\"<long_total=\$n><long_total:spacer><long_x=\$n><long_x>\");")
    }

    fun testInlineRenameRejectsTypeChange() {
        val source = "[proc,main]()(string)\nreturn(\"<int_<caret>x=1><int_x>\");"
        renameInline(source, "str_x")
        assertEquals(source.replace("<caret>", ""), myFixture.editor.document.text)
    }

    fun testRenamePreservesTypeAndAvoidsCapturingOtherParameters() {
        myFixture.configureByText(
            "boosts.cs2",
            "[proc,main]()(string)\nreturn(\"<int_<caret>x=1><int_y=2><int_external>\");",
        )
        val validator = RsStringParameterRenameValidator()
        val declaration = myFixture.elementAtCaret

        fun valid(name: String) = validator.isInputValid(name, declaration, ProcessingContext())

        assertTrue(valid("int_progress"))
        assertFalse(valid("str_progress"))
        assertFalse(valid("int_y"))
        assertFalse(valid("int_external"))
        assertFalse(valid("int_x:spacer"))
    }

    fun testRenameFromAssignmentUpdatesSelectorsAndFormattedReadsOnly() {
        myFixture.configureByText(
            "boosts.cs2",
            """
            [proc,main](int ${"$"}n)(string)
            def_string ${"$"}s = "<int_xpp_sw=1><int_xpp_sw>";
            return("<int_xpp_<caret>sw=${"$"}n><switch,int_xpp_sw,<int_xpp_sw:percent_1_z>,<col=ff0000>int_xpp_sw</col>,><cond,int_xpp_sw>0,a,b>");
            """.trimIndent(),
        )
        val declaration = myFixture.elementAtCaret
        assertInstanceOf(declaration, RsStringParameterDeclaration::class.java)
        assertEquals("int_xpp_sw", declaration.text)
        val refs = ReferencesSearch.search(declaration).findAll()
        assertEquals(listOf("int_xpp_sw", "int_xpp_sw", "int_xpp_sw"), refs.map { it.element.text })
        myFixture.renameElementAtCaret("int_xpp_ww")
        myFixture.checkResult(
            """
            [proc,main](int ${"$"}n)(string)
            def_string ${"$"}s = "<int_xpp_sw=1><int_xpp_sw>";
            return("<int_xpp_ww=${"$"}n><switch,int_xpp_ww,<int_xpp_ww:percent_1_z>,<col=ff0000>int_xpp_sw</col>,><cond,int_xpp_ww>0,a,b>");
            """.trimIndent(),
        )
    }

    fun testRenameAndHoverFromSwitchSelector() {
        myFixture.configureByText(
            "boosts.cs2",
            "[proc,main](int \$n)(string)\nreturn(\"<int_xpp_sw=\$n><switch,int_xpp_<caret>sw,a,b,>\");",
        )
        val target = myFixture.elementAtCaret
        assertInstanceOf(target, RsStringParameterDeclaration::class.java)
        val hover = RsDocumentationProvider().generateHoverDoc(target, myFixture.file.findElementAt(myFixture.caretOffset))!!
        assertTrue(hover.contains("int_xpp_sw"))
        assertTrue(hover.contains("\$n"))
        assertFalse(hover.contains("switch"))
        myFixture.renameElementAtCaret("int_result")
        myFixture.checkResult("[proc,main](int \$n)(string)\nreturn(\"<int_result=\$n><switch,int_result,a,b,>\");")
    }

    fun testRenameFromFormattedReadStopsAtNextAssignment() {
        myFixture.configureByText(
            "boosts.cs2",
            "[proc,main]()(string)\nreturn(\"<int_x=1><int_<caret>x:spacer><int_x=2><int_x>\");",
        )
        myFixture.renameElementAtCaret("int_y")
        myFixture.checkResult("[proc,main]()(string)\nreturn(\"<int_y=1><int_y:spacer><int_x=2><int_x>\");")
    }
}
