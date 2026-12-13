package io.runescript.plugin.ide.neptune

import com.intellij.openapi.components.service
import com.intellij.openapi.externalSystem.ExternalSystemModulePropertyManager
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.nio.file.Path

class NeptuneProjectRecoveryActivityTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        project.service<NeptuneSettings>().linkedProjectsSettings = emptyList()
    }

    fun testRefreshesMissingLinkedSiblingProjectOnce() {
        val projectRoot = Path.of(project.basePath!!)
        val siblingRoot = projectRoot.resolveSibling("cache")
        val settings = project.service<NeptuneSettings>()
        settings.linkProject(NeptuneProjectSettings().apply { externalProjectPath = siblingRoot.toString() })
        settings.linkProject(
            NeptuneProjectSettings().apply {
                externalProjectPath = siblingRoot.resolve("neptune.toml").toString()
            },
        )
        val refreshedPaths = mutableListOf<String>()

        refreshMissingNeptuneProjects(project, refreshedPaths::add)

        assertEquals(listOf(normalizeNeptuneProjectPath(siblingRoot.toString())), refreshedPaths)
    }

    private fun linkModule(): String {
        val projectRoot = normalizeNeptuneProjectPath(project.basePath!!)
        val settings = project.service<NeptuneSettings>()
        settings.linkProject(NeptuneProjectSettings().apply { externalProjectPath = projectRoot })
        ExternalSystemModulePropertyManager.getInstance(module).apply {
            setExternalId(Neptune.SYSTEM_ID)
            setRootProjectPath(projectRoot)
            setLinkedProjectPath(projectRoot)
        }
        return projectRoot
    }

    fun testRecoversRemovedLinkedModuleOnceAfterModelChange() {
        val root = linkModule()
        val refreshed = mutableListOf<String>()
        val listener = NeptuneModuleRecoveryListener(refreshed::add)
        listener.beforeModuleRemoved(project, module)
        listener.beforeModuleRemoved(project, module)
        ExternalSystemModulePropertyManager.getInstance(module).unlinkExternalOptions()
        assertTrue(refreshed.isEmpty())
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertEquals(listOf(root), refreshed)
    }

    fun testModuleReplacementAndUnlinkDoNotTriggerRecovery() {
        val root = linkModule()
        val refreshed = mutableListOf<String>()
        val listener = NeptuneModuleRecoveryListener(refreshed::add)
        listener.beforeModuleRemoved(project, module)
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertTrue(refreshed.isEmpty())

        listener.beforeModuleRemoved(project, module)
        project.service<NeptuneSettings>().unlinkExternalProject(root)
        ExternalSystemModulePropertyManager.getInstance(module).unlinkExternalOptions()
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertTrue(refreshed.isEmpty())
    }

    fun testDoesNotRefreshLoadedLinkedProject() {
        linkModule()
        val refreshedPaths = mutableListOf<String>()

        refreshMissingNeptuneProjects(project, refreshedPaths::add)

        assertTrue(refreshedPaths.isEmpty())
    }
}
