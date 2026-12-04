// Another app, for tests only: a program of the application interface in
// an app of its own, which reaches Cardinal the way any app does, by
// binding to it (applications.md). Never shipped.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "network.cardinal.program"
    compileSdk = 35

    defaultConfig {
        applicationId = "network.cardinal.program"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "0"
    }

    buildFeatures {
        aidl = true
    }

    // The interface's one file, as an app's developer copies it.
    sourceSets["main"].aidl.srcDir("../app/src/main/aidl")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
