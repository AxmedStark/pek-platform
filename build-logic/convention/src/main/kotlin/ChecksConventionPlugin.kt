import az.pekstudios.platform.buildlogic.COVERAGE_VARIANT
import az.pekstudios.platform.buildlogic.PekBuildConfig
import az.pekstudios.platform.buildlogic.libs
import az.pekstudios.platform.buildlogic.version
import com.diffplug.gradle.spotless.SpotlessExtension
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** The checks of the whole repo: code format, detekt and test coverage. For the root project only. */
class ChecksConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        check(this == rootProject) { "pek.checks covers the whole repo, so only the root project applies it." }
        pluginManager.apply("com.diffplug.spotless")
        pluginManager.apply("io.gitlab.arturbosch.detekt")
        pluginManager.apply("org.jetbrains.kotlinx.kover")

        configureFormat()
        configureDetekt()
        configureCoverageReport()
    }

    /** The rules are in .editorconfig, so Android Studio follows them too. */
    private fun Project.configureFormat() {
        val ktlint = libs.version("ktlint")

        extensions.configure<SpotlessExtension> {
            kotlin {
                target("**/src/**/*.kt")
                targetExclude(NOT_OURS)
                ktlint(ktlint)
            }
            kotlinGradle {
                target("**/*.gradle.kts")
                targetExclude(NOT_OURS)
                ktlint(ktlint)
            }
        }
    }

    /**
     * One task for the whole repo instead of the plugin in every module: detekt 1.x
     * predates AGP 9, and this way it never touches the Android plugin.
     */
    private fun Project.configureDetekt() {
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            parallel = true
            // In this repo, so next to its modules. An app and this repo alone both find it.
            config.setFrom(project(":platform").projectDir.resolveSibling("config/detekt.yml"))
            // Findings from before an app added detekt. Shrink it, do not add to it.
            baseline = file("config/detekt/baseline.xml").takeIf { it.exists() }
            source.setFrom(
                fileTree(rootDir) {
                    include("**/src/**/*.kt", "**/*.gradle.kts")
                    exclude(NOT_OURS)
                },
            )
            basePath = rootDir.absolutePath
        }
    }

    /** One report for the whole repo. Every module measures its own tests, see Coverage.kt. */
    private fun Project.configureCoverageReport() {
        val minimum = providers.gradleProperty(PekBuildConfig.MINIMUM_COVERAGE_PROPERTY).map(String::toInt)

        subprojects
            .filter { it.buildFile.exists() && it.name !in WITHOUT_UNIT_TESTS }
            .forEach { dependencies.add("kover", it) }

        extensions.configure<KoverProjectExtension> {
            currentProject {
                createVariant(COVERAGE_VARIANT) {}
            }
            reports {
                filters {
                    excludes {
                        // Screens need UI tests, which this report does not run.
                        annotatedBy("androidx.compose.runtime.Composable")
                        classes("*ComposableSingletons*")
                        classes(GENERATED_CLASSES)
                    }
                }

                variant(COVERAGE_VARIANT) {
                    log {
                        format.set("Test coverage: <value>% of lines")
                    }
                    verify {
                        // A floor against losing tests. Raise it when coverage grows.
                        rule("Lines covered by unit tests, in percent") {
                            minBound(minimum)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        /** Build results, and the folders that tools keep for themselves. */
        val NOT_OURS = listOf("**/build/**", "**/node_modules/**", ".*/**", "**/.gradle/**")

        val WITHOUT_UNIT_TESTS = setOf("benchmark", "testing")

        /** Written by Hilt, Room and the Android plugin. */
        val GENERATED_CLASSES = listOf(
            "dagger.hilt.*",
            "hilt_aggregated_deps.*",
            "*.Hilt_*",
            "*_*Factory",
            "*_*Factory$*",
            "*_HiltModules*",
            "*_MembersInjector",
            "*_GeneratedInjector",
            "*_Impl",
            "*_Impl$*",
            "*.BuildConfig",
        )
    }
}
