package io.runescript.plugin.ide.neptune

import com.intellij.execution.configurations.SimpleJavaParameters
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.application.ex.ApplicationManagerEx
import com.intellij.openapi.application.runWriteAction
import com.intellij.openapi.components.service
import com.intellij.openapi.externalSystem.model.ExternalSystemException
import com.intellij.openapi.projectRoots.JavaSdk
import com.intellij.openapi.projectRoots.ProjectJdkTable
import com.intellij.openapi.util.Pair
import com.intellij.openapi.util.io.FileUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.nio.file.Files
import java.nio.file.Path

class NeptuneManagerTest : BasePlatformTestCase() {
    fun testRemoteProcessIncludesCoreImplementationClasses() {
        val parameters = SimpleJavaParameters()

        NeptuneManager().enhanceRemoteProcessing(parameters)

        assertContainsElements(
            parameters.classPath.pathList,
            PathManager.getJarPathForClass(ApplicationManagerEx::class.java),
        )
    }

    fun testBlankNeptuneHomeAllowsAutomaticConfiguration() {
        assertNull(getOptionalNeptuneHomeValidationError(""))
    }

    fun testReportsMissingNeptuneHome() {
        val settings = project.service<NeptuneSettings>()
        settings.neptuneHome = ""

        val error = getExecutionSettingsError()

        assertTrue(error.message!!.startsWith("Neptune home is not configured and no project-local SDK was found"))
    }

    fun testUsesProjectLocalNeptuneHome() {
        val projectRoot = FileUtil.createTempDirectory("neptune-project-test-", null, true).toPath()
        val projectHome = createNeptuneHome(projectRoot.resolve("sdk"))

        val resolvedHome = resolveNeptuneHome("", projectRoot.toString())

        assertEquals(projectHome.toString(), resolvedHome)
    }

    fun testCreatesExecutionSettingsFromProjectDefaults() {
        val projectRoot = FileUtil.createTempDirectory("neptune-project-test-", null, true).toPath()
        val projectHome = createNeptuneHome(projectRoot.resolve("sdk"))
        val settings = project.service<NeptuneSettings>()
        settings.neptuneHome = ""
        settings.launcherJre = ""

        val executionSettings =
            NeptuneManager()
                .executionSettingsProvider
                .`fun`(Pair.create(project, projectRoot.toString()))

        assertEquals(projectHome.toString(), executionSettings.neptuneSdkHome)
        assertTrue(Files.isRegularFile(Path.of(executionSettings.jvmExecutablePath)))
    }

    fun testUsesIdeRuntimeJvmWhenNeptuneJvmIsNotConfigured() {
        val settings = project.service<NeptuneSettings>()
        settings.neptuneHome = createNeptuneHome().toString()
        settings.launcherJre = ""

        val executionSettings =
            NeptuneManager()
                .executionSettingsProvider
                .`fun`(Pair.create(project, project.basePath!!))

        assertEquals(resolveNeptuneJvmExecutable(""), executionSettings.jvmExecutablePath)
    }

    fun testMissingNeptuneJvmFallsBackWithoutChangingProjectSettings() {
        val settings = project.service<NeptuneSettings>()
        settings.neptuneHome = createNeptuneHome().toString()
        settings.launcherJre = "17"

        val executionSettings =
            NeptuneManager()
                .executionSettingsProvider
                .`fun`(Pair.create(project, project.basePath!!))

        assertEquals(resolveNeptuneJvmExecutable(""), executionSettings.jvmExecutablePath)
        assertEquals("17", settings.state.launcherJre)
    }

    fun testMissingLauncherUsesRuntimeUntilConfiguredSdkIsRestored() {
        val home = FileUtil.createTempDirectory("neptune-jdk-", null, true).toPath()
        val table = ProjectJdkTable.getInstance()
        val sdk = table.createSdk("neptune-test-jdk", JavaSdk.getInstance())
        runWriteAction {
            val modificator = sdk.sdkModificator
            modificator.homePath = FileUtil.toSystemIndependentName(home.toString())
            modificator.commitChanges()
            table.addJdk(sdk, testRootDisposable)
        }

        val runtime = resolveNeptuneJvmExecutable("")
        assertEquals(runtime, resolveNeptuneJvmExecutable(sdk.name))

        val launcher = Files.createDirectories(home.resolve("bin")).resolve(Path.of(runtime).fileName)
        Files.createFile(launcher)
        assertTrue(launcher.toFile().setExecutable(true))
        assertEquals(launcher.toString(), resolveNeptuneJvmExecutable(sdk.name))
    }

    fun testApplyingUnrelatedSettingsPreservesMissingJvm() {
        val settings = project.service<NeptuneSettings>()
        settings.launcherJre = "missing-jdk"
        val control = NeptuneSystemSettingsControl(settings)
        try {
            control.reset()
            assertFalse(control.isModified)
            control.apply(settings)
            assertEquals("missing-jdk", settings.launcherJre)
        } finally {
            control.disposeUIResources()
        }
    }

    private fun getExecutionSettingsError(): ExternalSystemException {
        try {
            NeptuneManager().executionSettingsProvider.`fun`(Pair.create(project, project.basePath!!))
            throw AssertionError("Expected invalid Neptune settings to fail")
        } catch (error: ExternalSystemException) {
            return error
        }
    }

    private fun createNeptuneHome(home: Path = FileUtil.createTempDirectory("neptune-manager-test-", null, true).toPath()): Path {
        val lib = Files.createDirectories(home.resolve("lib"))
        Files.createFile(lib.resolve("neptune-clientscript-compiler-test.jar"))
        return home
    }
}
