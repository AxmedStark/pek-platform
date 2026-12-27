plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.platform.devtools"
}

// An app adds this module only to its build for development.
dependencies {
    implementation(projects.platform.network)

    implementation(libs.chucker)
    implementation(libs.okhttp.logging.interceptor)
}
