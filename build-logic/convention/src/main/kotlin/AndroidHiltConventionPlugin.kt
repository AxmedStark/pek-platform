import az.pekstudios.platform.buildlogic.library
import az.pekstudios.platform.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidHiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")

        dependencies {
            add("implementation", libs.library("hilt-android"))
            add("ksp", libs.library("hilt-compiler"))
            constraints {
                // Hilt 2.61 reads classes up to Kotlin 2.4. Remove this with a Hilt
                // that supports 2.5: https://github.com/google/dagger/issues/5415
                add("ksp", libs.library("kotlin-metadata-jvm"))
            }
        }
    }
}
