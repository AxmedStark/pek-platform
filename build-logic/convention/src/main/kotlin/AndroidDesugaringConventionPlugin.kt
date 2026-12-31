import az.pekstudios.platform.buildlogic.library
import az.pekstudios.platform.buildlogic.libs
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/**
 * Newer parts of Java on old Android versions. Readium asks for it, in the module that uses
 * it and in the app. Applied after the plugin of the library or the app.
 */
class AndroidDesugaringConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        extensions.getByType<CommonExtension>().compileOptions.isCoreLibraryDesugaringEnabled = true

        dependencies {
            add("coreLibraryDesugaring", libs.library("android-desugar-jdk-libs"))
        }
    }
}
