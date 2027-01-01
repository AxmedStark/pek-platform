plugins {
    alias(libs.plugins.pek.android.library)
}

android {
    namespace = "az.pekstudios.platform.pdf"

    // How the app talks to the process that reads files.
    buildFeatures.aidl = true
}

dependencies {
    api(projects.platform.common)

    implementation(projects.platform.files)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.truth)
}
