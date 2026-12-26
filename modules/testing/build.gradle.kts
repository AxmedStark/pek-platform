plugins {
    alias(libs.plugins.pek.jvm.library)
}

dependencies {
    // api: a module under test gets the test tools with this one dependency.
    api(projects.platform.common)

    api(libs.junit)
    api(libs.truth)
    api(libs.turbine)
    api(libs.mockk)
    api(libs.kotlinx.coroutines.test)
}
