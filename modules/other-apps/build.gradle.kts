plugins {
    alias(libs.plugins.pek.android.library)
}

android {
    namespace = "az.pekstudios.platform.otherapps"
}

dependencies {
    api(projects.platform.common)

    implementation(libs.timber)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
