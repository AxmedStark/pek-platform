plugins {
    alias(libs.plugins.pek.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    implementation(libs.javax.inject)

    testImplementation(projects.platform.testing)
}
