plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.pek.android.firebase)
}

android {
    namespace = "az.pekstudios.platform.network"
}

dependencies {
    // api: an app declares its services with Retrofit, gives them the client from
    // here, and runCatchingData writes to Timber from the module that calls it.
    api(projects.platform.common)
    api(libs.retrofit)
    api(libs.timber)

    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    testImplementation(projects.platform.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
}
