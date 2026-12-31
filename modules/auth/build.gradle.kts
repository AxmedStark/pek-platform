plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.pek.android.firebase)
}

android {
    namespace = "az.pekstudios.platform.auth"
}

dependencies {
    // api: AuthRepository, PekResult and DataError are in the public functions.
    api(projects.platform.common)

    implementation(projects.platform.network)
    implementation(libs.androidx.credentials)
    // Lets Credential Manager ask Google Play services for Google accounts.
    runtimeOnly(libs.androidx.credentials.play.services)
    implementation(libs.firebase.auth)
    implementation(libs.google.id)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.timber)

    testImplementation(projects.platform.testing)
    testImplementation(libs.robolectric)
}
