// Another app, for tests only: a VPN that carries nothing, so that the
// drive can see the app name a VPN's interface to its service (D316).
// Never shipped.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "network.cardinal.vpn"
    compileSdk = 35

    defaultConfig {
        applicationId = "network.cardinal.vpn"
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
