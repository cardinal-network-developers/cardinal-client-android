// Another app, for tests only: it shares a file of its own with Cardinal the
// way any app does, by a content URI it grants. Never shipped.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "network.cardinal.sharer"
    compileSdk = 35

    defaultConfig {
        applicationId = "network.cardinal.sharer"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
