package io.runescript.plugin.ide.neptune

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.readAction
import com.intellij.openapi.components.service
import com.intellij.openapi.externalSystem.importing.ImportSpecBuilder
import com.intellij.openapi.externalSystem.service.execution.ProgressExecutionMode
import com.intellij.openapi.externalSystem.service.project.manage.ExternalProjectsManager
import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil
import com.intellij.openapi.module.Module
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.project.ModuleListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.util.io.FileUtil

class NeptuneProjectRecoveryActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        if (readAction { linkedNeptuneProjectPaths(project).isEmpty() }) return

        val externalProjectsManager = readAction { ExternalProjectsManager.getInstance(project) }
        externalProjectsManager.runWhenInitialized {
            if (project.isDisposed) return@runWhenInitialized
            val refresh = { path: String -> refreshNeptuneProject(project, path) }
            val connection = project.messageBus.connect(project.service<NeptuneSettings>())
            connection.subscribe(ModuleListener.TOPIC, NeptuneModuleRecoveryListener(refresh))
            refreshMissingNeptuneProjects(project, refresh)
        }
    }
}

// Cached startup can replace modules from disk after external systems initialize. Check the
// committed module list so a replacement or an explicit unlink never starts another import.
internal class NeptuneModuleRecoveryListener(
    private val refresh: (String) -> Unit,
) : ModuleListener {
    private val pending = mutableSetOf<String>()

    override fun beforeModuleRemoved(
        project: Project,
        module: Module,
    ) {
        val path = module.neptuneRootPath() ?: return
        if (!pending.add(path)) return
        ApplicationManager.getApplication().invokeLater(
            {
                pending.remove(path)
                refreshMissingNeptuneProjects(project) { missing ->
                    if (FileUtil.pathsEqual(path, missing)) refresh(missing)
                }
            },
            project.disposed,
        )
    }
}

private fun Module.neptuneRootPath(): String? {
    if (!ExternalSystemApiUtil.isExternalSystemAwareModule(Neptune.SYSTEM_ID, this)) return null
    val path = ExternalSystemApiUtil.getExternalRootProjectPath(this) ?: ExternalSystemApiUtil.getExternalProjectPath(this)
    return path?.let(::normalizeNeptuneProjectPath)
}

internal fun refreshNeptuneProject(
    project: Project,
    projectPath: String,
) {
    ExternalSystemUtil.refreshProject(
        projectPath,
        ImportSpecBuilder(project, Neptune.SYSTEM_ID)
            .use(ProgressExecutionMode.IN_BACKGROUND_ASYNC)
            .withImportProjectData(true),
    )
}

internal fun refreshMissingNeptuneProjects(
    project: Project,
    refreshProject: (String) -> Unit,
) {
    if (project.isDisposed) return

    val loadedProjectPaths =
        ModuleManager
            .getInstance(project)
            .modules
            .asSequence()
            .mapNotNull { it.neptuneRootPath() }
            .toList()

    linkedNeptuneProjectPaths(project)
        .asSequence()
        .filterNot { linkedPath -> loadedProjectPaths.any { loadedPath -> FileUtil.pathsEqual(linkedPath, loadedPath) } }
        .forEach(refreshProject)
}

internal fun linkedNeptuneProjectPaths(project: Project): List<String> {
    if (project.isDisposed) return emptyList()

    return project
        .service<NeptuneSettings>()
        .linkedProjectsSettings
        .asSequence()
        .map { settings -> normalizeNeptuneProjectPath(settings.externalProjectPath) }
        .distinctPaths()
        .toList()
}

private fun Sequence<String>.distinctPaths(): Sequence<String> =
    sequence {
        val paths = mutableListOf<String>()
        for (path in this@distinctPaths) {
            if (paths.none { existingPath -> FileUtil.pathsEqual(existingPath, path) }) {
                paths.add(path)
                yield(path)
            }
        }
    }
