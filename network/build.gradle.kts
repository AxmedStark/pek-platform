plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.pek.android.firebase)
}

android {
    namespace = "az.pekstudios.platform.network"

    buildFeatures {
        // Requests are logged in debug builds only.
        buildConfig = true
    }
}

dependencies {
    // api: an app declares its services with Retrofit, gives them the client from
    // here, and runCatchingData writes to Timber from the module that calls it.
    api(projects.platform.common)
    api(libs.retrofit)
    api(libs.timber)

    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.okhttp.logging.interceptor)

    // Chucker is referenced unconditionally from HttpClientModule, so the release
    // variant needs the no-op artifact that keeps the same API surface.
    debugImplementation(libs.chucker.debug)
    releaseImplementation(libs.chucker.release)

    testImplementation(projects.platform.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
}
