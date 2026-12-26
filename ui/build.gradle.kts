plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.library.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "az.pekstudios.platform.ui"
}

// The saved pictures the tests compare with. After a change that is meant to be
// seen: ./gradlew :platform:ui:recordRoborazziDebug, then look at them in the diff.
roborazzi {
    outputDir.set(layout.projectDirectory.dir("src/test/pictures"))
}

dependencies {
    // api: the error view takes a DataError.
    api(projects.platform.common)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coil.compose)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
