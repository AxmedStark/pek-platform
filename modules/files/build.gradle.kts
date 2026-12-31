plugins {
    alias(libs.plugins.pek.jvm.library)
}

dependencies {
    api(projects.platform.common)

    testImplementation(projects.platform.testing)
}
