package io.runescript.plugin.ide.neptune

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.execution.process.ProcessOutput
import com.intellij.openapi.externalSystem.importing.ProjectResolverPolicy
import com.intellij.openapi.externalSystem.model.DataNode
import com.intellij.openapi.externalSystem.model.ExternalSystemException
import com.intellij.openapi.externalSystem.model.ProjectKeys
import com.intellij.openapi.externalSystem.model.project.ContentRootData
import com.intellij.openapi.externalSystem.model.project.ExternalSystemSourceType
import com.intellij.openapi.externalSystem.model.project.ModuleData
import com.intellij.openapi.externalSystem.model.project.ProjectData
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener
import com.intellij.openapi.externalSystem.service.project.ExternalSystemProjectResolver
import com.intellij.openapi.progress.ProcessCanceledException
import io.runescript.plugin.ide.execution.createNeptuneJvmCommand
import io.runescript.plugin.ide.projectWizard.RsModuleType
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class NeptuneProjectResolver : ExternalSystemProjectResolver<NeptuneExecutionSettings> {
    private val activeProcesses = ConcurrentHashMap<ExternalSystemTaskId, CapturingProcessHandler>()
    private val cancelledTasks = ConcurrentHashMap.newKeySet<ExternalSystemTaskId>()

    override fun resolveProjectInfo(
        id: ExternalSystemTaskId,
        projectPath: String,
        isPreviewMode: Boolean,
        settings: NeptuneExecutionSettings?,
        resolverPolicy: ProjectResolverPolicy?,
        listener: ExternalSystemTaskNotificationListener,
    ): DataNode<ProjectData>? {
        check(settings != null) { "Neptune settings must not be null" }

        var projectRoot = File(projectPath)
        if (projectRoot.isFile && projectRoot.name == "neptune.toml") {
            projectRoot = projectRoot.parentFile
        }
        check(projectRoot.isDirectory)

        val neptuneData = extractNeptuneProjectMetadata(id, settings, projectRoot)
        val projectName = neptuneData.name

        val projectData =
            ProjectData(
                Neptune.SYSTEM_ID,
                projectName,
                projectRoot.absolutePath,
                projectRoot.absolutePath,
            )
        val projectNode = DataNode(ProjectKeys.PROJECT, projectData, null)
        val moduleNode = projectNode.createModuleNode(projectName, projectRoot.absolutePath)

        val outputPath = neptuneData.writers?.binary?.outputPath
        val excludedPaths = collectExcludedPaths(projectRoot, neptuneData.excludePaths, outputPath)
        moduleNode.createContentRootNode(
            projectRoot.absolutePath,
            neptuneData.sourcePaths,
            neptuneData.symbolPaths,
            excludedPaths,
        )
        moduleNode.createChild(NeptuneProjectImportDataService.Keys.DATA_KEY, neptuneData.toPersistentData())

        return projectNode
    }

    internal fun collectExcludedPaths(
        projectRoot: File,
        excludedPaths: List<String>,
        outputPath: String?,
    ): List<String> {
        if (outputPath == null) return excludedPaths

        val absoluteOutputPath =
            projectRoot
                .resolve(outputPath)
                .toPath()
                .toAbsolutePath()
                .normalize()
        val outputAlreadyExcluded =
            excludedPaths.any { excludedPath ->
                absoluteOutputPath.startsWith(
                    projectRoot
                        .resolve(excludedPath)
                        .toPath()
                        .toAbsolutePath()
                        .normalize(),
                )
            }
        return if (outputAlreadyExcluded) excludedPaths else excludedPaths + outputPath
    }

    private fun DataNode<*>.createModuleNode(
        moduleName: String,
        moduleRootPath: String,
    ): DataNode<ModuleData> {
        val module =
            ModuleData(
                moduleName,
                Neptune.SYSTEM_ID,
                RsModuleType.ID,
                moduleName,
                moduleRootPath,
                moduleRootPath,
            )
        val moduleNode = createChild(ProjectKeys.MODULE, module)
        return moduleNode
    }

    private fun DataNode<*>.createContentRootNode(
        rootPath: String,
        srcPaths: List<String>,
        symbolPaths: List<String>,
        excludedPaths: List<String>,
    ) {
        val content = ContentRootData(Neptune.SYSTEM_ID, rootPath)
        for (srcPath in srcPaths) {
            val absolutePath = File(rootPath, srcPath).absolutePath
            content.storePath(ExternalSystemSourceType.SOURCE, absolutePath)
        }
        for (symbolPath in symbolPaths) {
            val absolutePath = File(rootPath, symbolPath).absolutePath
            content.storePath(ExternalSystemSourceType.SOURCE, absolutePath)
        }
        for (excludedPath in excludedPaths) {
            val absolutePath = File(rootPath, excludedPath).absolutePath
            content.storePath(ExternalSystemSourceType.EXCLUDED, absolutePath)
        }
        createChild(ProjectKeys.CONTENT_ROOT, content)
    }

    override fun cancelTask(
        taskId: ExternalSystemTaskId,
        listener: ExternalSystemTaskNotificationListener,
    ): Boolean {
        val process = activeProcesses[taskId] ?: return false
        cancelledTasks.add(taskId)
        process.destroyProcess()
        return true
    }

    private fun extractNeptuneProjectMetadata(
        taskId: ExternalSystemTaskId,
        settings: NeptuneExecutionSettings,
        projectRoot: File,
    ): JsonNeptuneProjectData {
        val neptuneFile = projectRoot.resolve("neptune.toml")
        check(neptuneFile.exists())

        val commandLine =
            createNeptuneJvmCommand(
                settings.jvmExecutablePath,
                File(settings.neptuneSdkHome),
                projectRoot.absolutePath,
            )
        commandLine.addParameter("--config-path")
        commandLine.addParameter(neptuneFile.absolutePath)

        commandLine.addParameter("--print")

        // Turn off logging.
        commandLine.addParameter("--log-level")
        commandLine.addParameter("off")

        val process = CapturingProcessHandler(commandLine)
        activeProcesses[taskId] = process
        try {
            val output = process.runProcess()
            if (cancelledTasks.remove(taskId)) {
                throw ProcessCanceledException()
            }
            return parseNeptuneProjectMetadata(output)
        } finally {
            activeProcesses.remove(taskId, process)
            cancelledTasks.remove(taskId)
        }
    }

    internal fun parseNeptuneProjectMetadata(output: ProcessOutput): JsonNeptuneProjectData {
        if (output.exitCode != 0) {
            val details = output.stderr.trim().ifEmpty { output.stdout.trim() }
            val suffix =
                details
                    .take(MAX_ERROR_DETAILS_LENGTH)
                    .takeIf { it.isNotEmpty() }
                    ?.let { ": $it" }
                    .orEmpty()
            throw ExternalSystemException("Neptune project import failed with exit code ${output.exitCode}$suffix")
        }

        return parseNeptuneProjectMetadata(output.stdout)
    }

    internal fun parseNeptuneProjectMetadata(output: String): JsonNeptuneProjectData {
        try {
            return Gson().fromJson(output, JsonNeptuneProjectData::class.java)
                ?: throw JsonParseException("Neptune returned no project metadata")
        } catch (_: JsonParseException) {
            throw ExternalSystemException("Neptune returned invalid project metadata")
        }
    }

    class JsonNeptuneProjectData(
        @SerializedName("name")
        val name: String,
        @SerializedName("sourcePaths")
        val sourcePaths: List<String>,
        @SerializedName("symbolPaths")
        val symbolPaths: List<String>,
        @SerializedName("libraryPaths")
        val libraryPaths: List<String>,
        @SerializedName("excludePaths")
        val excludePaths: List<String>,
        @SerializedName("writers")
        val writers: JsonClientScriptWriterConfig?,
        @SerializedName("features")
        val features: JsonCompilerFeatureSet = JsonCompilerFeatureSet(),
    ) {
        fun toPersistentData(): NeptuneProjectImportData =
            NeptuneProjectImportData(
                name,
                sourcePaths = sourcePaths,
                symbolPaths = symbolPaths,
                dbFindReturnsCount = features.dbFindReturnsCount,
                ccCreateAssertNewArg = features.ccCreateAssertNewArg,
                prefixPostfixExpressions = features.prefixPostfixExpressions,
                arraysV2 = features.arraysV2,
                simplifiedTypeCodes = features.simplifiedTypeCodes,
                longSupport = features.longSupport,
                foldJoinedStringConstants = features.foldJoinedStringConstants,
                parameterizedStrings = features.parameterizedStrings,
                longArraySupport = features.longArraySupport,
            )
    }

    data class JsonClientScriptWriterConfig(
        val binary: JsonBinaryFileWriterConfig? = null,
    )

    data class JsonBinaryFileWriterConfig(
        val outputPath: String,
    )

    data class JsonCompilerFeatureSet(
        val dbFindReturnsCount: Boolean = false,
        val ccCreateAssertNewArg: Boolean = false,
        val prefixPostfixExpressions: Boolean = false,
        val arraysV2: Boolean = false,
        val simplifiedTypeCodes: Boolean = false,
        val longSupport: Boolean = false,
        val foldJoinedStringConstants: Boolean = false,
        @SerializedName(value = "parameterizedStrings", alternate = ["stringTemplates"])
        val parameterizedStrings: Boolean = false,
        val longArraySupport: Boolean = false,
    )

    private companion object {
        const val MAX_ERROR_DETAILS_LENGTH = 4_000
    }
}
