package io.runescript.plugin.ide.neptune

import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil
import com.intellij.openapi.externalSystem.util.ExternalSystemSettingsControl
import com.intellij.openapi.externalSystem.util.ExternalSystemUiUtil
import com.intellij.openapi.externalSystem.util.PaintAwarePanel
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.observable.properties.PropertyGraph
import com.intellij.openapi.observable.util.toUiPathProperty
import com.intellij.openapi.projectRoots.JavaSdkType
import com.intellij.openapi.projectRoots.Sdk
import com.intellij.openapi.roots.ui.configuration.SdkComboBox
import com.intellij.openapi.roots.ui.configuration.SdkComboBoxModel
import com.intellij.openapi.roots.ui.configuration.SdkComboBoxModel.Companion.createJdkComboBoxModel
import com.intellij.openapi.roots.ui.configuration.SdkListItem
import com.intellij.openapi.roots.ui.configuration.projectRoot.ProjectSdksModel
import com.intellij.openapi.ui.BrowseFolderDescriptor.Companion.withPathToTextConvertor
import com.intellij.openapi.ui.BrowseFolderDescriptor.Companion.withTextToPathConvertor
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.openapi.ui.getPresentablePath
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.layout.ValidationInfoBuilder
import com.intellij.util.lang.JavaVersion
import com.intellij.vcsUtil.VcsUtil.getCanonicalPath
import java.io.File
import java.util.function.Predicate

class NeptuneSystemSettingsControl(
    private val settings: NeptuneSettings,
) : ExternalSystemSettingsControl<NeptuneSettings> {
    private val propertyGraph = PropertyGraph()
    private val neptuneHomeProperty = propertyGraph.property("")

    private val jvmComboBoxModel = createJava17SdkModel()
    private val jvmComboBox = SdkComboBox(jvmComboBoxModel)
    private var neptuneHome by neptuneHomeProperty

    private val selectedJdk: String
        get() = jvmComboBox.getSelectedSdk()?.name ?: (jvmComboBox.selectedItem as? SdkListItem.InvalidSdkItem)?.sdkName.orEmpty()

    private fun createJava17SdkModel(): SdkComboBoxModel {
        val project = settings.project
        val model = ProjectSdksModel()
        model.reset(project)
        val isJava17Sdk =
            Predicate<Sdk> { sdk ->
                if (sdk.homePath == null) {
                    return@Predicate false
                }
                val sdkType = sdk.sdkType
                if (sdkType !is JavaSdkType) {
                    return@Predicate false
                }
                val versionString = sdkType.getVersionString(sdk) ?: return@Predicate false
                val version = JavaVersion.parse(versionString)
                version.feature >= 17
            }
        return createJdkComboBoxModel(
            project,
            model,
            null,
            null,
            isJava17Sdk,
        )
    }

    override fun fillUi(
        canvas: PaintAwarePanel,
        indentLevel: Int,
    ) {
        val panel =
            panel {
                row("Neptune JVM:") {
                    cell(jvmComboBox)
                        .align(AlignX.FILL)
                        .comment("Neptune uses the IDE runtime if the selected JVM is unavailable or no JVM is selected.")
                }
                row("Neptune home:") {
                    val fileChooserDescriptor =
                        FileChooserDescriptorFactory
                            .createSingleFolderDescriptor()
                            .withPathToTextConvertor(::getPresentablePath)
                            .withTextToPathConvertor(::getCanonicalPath)
                            .withTitle("Neptune Home:")
                    textFieldWithBrowseButton(
                        fileChooserDescriptor = fileChooserDescriptor,
                        project = null,
                        fileChosen = null,
                    ).bindText(neptuneHomeProperty.toUiPathProperty())
                        .validationInfo { validateNeptuneHome() }
                        .align(AlignX.FILL)
                        .comment("Leave empty to use the sdk directory in the linked Neptune project.")
                }
            }

        canvas.add(panel, ExternalSystemUiUtil.getFillLineConstraints(indentLevel))
    }

    private fun ValidationInfoBuilder.validateNeptuneHome(): ValidationInfo? {
        val validationError = getOptionalNeptuneHomeValidationError(neptuneHome) ?: return null
        return error(validationError)
    }

    override fun reset() {
        val jre = settings.launcherJre
        if (jre.isNotBlank()) {
            jvmComboBox.setSelectedSdk(jre)
        } else {
            jvmComboBox.selectedItem = jvmComboBox.showNoneSdkItem()
        }
        neptuneHome = settings.neptuneHome
    }

    override fun isModified(): Boolean =
        settings.launcherJre != selectedJdk ||
            ExternalSystemApiUtil.normalizePath(settings.neptuneHome) !=
            ExternalSystemApiUtil.normalizePath(
                neptuneHome,
            )

    override fun disposeUIResources() {
        ExternalSystemUiUtil.disposeUi(this)
    }

    override fun showUi(show: Boolean) {
        ExternalSystemUiUtil.showUi(this, show)
    }

    override fun validate(settings: NeptuneSettings): Boolean = true

    override fun apply(settings: NeptuneSettings) {
        settings.launcherJre = selectedJdk
        settings.neptuneHome = ExternalSystemApiUtil.normalizePath(neptuneHome) ?: ""
    }
}

internal fun getOptionalNeptuneHomeValidationError(neptuneHome: String): String? =
    if (neptuneHome.isBlank()) null else getNeptuneHomeValidationError(neptuneHome)

internal fun getNeptuneHomeValidationError(neptuneHome: String): String? {
    if (neptuneHome.isBlank()) {
        return "Neptune home is not configured."
    }
    val homeFolder = File(neptuneHome)
    if (!homeFolder.exists() || !homeFolder.isDirectory) {
        return "The specified Neptune home directory does not exist."
    }
    val libFolder = File(homeFolder, "lib")
    if (!libFolder.exists() || !libFolder.isDirectory) {
        return "The specified Neptune home directory is not valid."
    }
    val compilerJar =
        libFolder.listFiles { _, name -> name.matches("neptune-clientscript-compiler-.*\\.jar".toRegex()) }
    if (compilerJar.isNullOrEmpty()) {
        return "The specified Neptune home directory does not contain the compiler jar."
    }
    return null
}
