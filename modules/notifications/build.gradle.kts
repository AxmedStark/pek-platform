plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.pek.android.firebase)
}

android {
    namespace = "az.pekstudios.platform.notifications"
}

dependencies {
    // api: TopicSynchronizer and WorkerFactory are in the public functions.
    api(projects.platform.common)
    api(libs.androidx.work.runtime)

    implementation(libs.androidx.core.ktx)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.timber)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.robolectric)
}
