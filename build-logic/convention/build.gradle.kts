plugins {
    `kotlin-dsl`
}

group = "az.pekstudios.platform.buildlogic"

kotlin {
    jvmToolchain(17)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.kover.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.spotless.gradlePlugin)
}

tasks.named<Jar>("jar") {
    archiveClassifier.set("ignore")
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "pek.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = "pek.android.application.compose"
            implementationClass = "AndroidApplicationComposeConventionPlugin"
        }
        register("androidBenchmark") {
            id = "pek.android.benchmark"
            implementationClass = "AndroidBenchmarkConventionPlugin"
        }
        register("androidLibrary") {
            id = "pek.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "pek.android.library.compose"
            implementationClass = "AndroidLibraryComposeConventionPlugin"
        }
        register("androidDesugaring") {
            id = "pek.android.desugaring"
            implementationClass = "AndroidDesugaringConventionPlugin"
        }
        register("androidFeature") {
            id = "pek.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("androidHilt") {
            id = "pek.android.hilt"
            implementationClass = "AndroidHiltConventionPlugin"
        }
        register("androidRoom") {
            id = "pek.android.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
        register("checks") {
            id = "pek.checks"
            implementationClass = "ChecksConventionPlugin"
        }
        register("jvmLibrary") {
            id = "pek.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("androidFirebase") {
            id = "pek.android.firebase"
            implementationClass = "AndroidFirebaseConventionPlugin"
        }
    }
}
