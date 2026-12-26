plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "network.cardinal.client"
    compileSdk = 35

    defaultConfig {
        // The 2 line's app (`cardinal2`), beside the 0.1.x app on one phone:
        // its own id, so its own data, providers and settings. The code's
        // package (namespace) is the same.
        applicationId = "network.cardinal.client2"
        minSdk = 29
        targetSdk = 34
        versionCode = 6
        versionName = "0.2.5-trial.6"
    }

    buildTypes {
        // As it is given to people: what is never reached is left out, and the
        // rest is made smaller. Keep build/outputs/mapping/release/mapping.txt
        // beside each APK given out: a crash cannot be read without it.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // A thing to try alone, beside the app itself on one phone and taking
        // nothing of it (src/trial): `assembleTrial`. Not debuggable, so that
        // it is as quick as what it is a trial of.
        create("trial") {
            signingConfig = signingConfigs.getByName("debug")
            // a later one is put in over the one before, and keeps what is in it
            versionNameSuffix = "-patterns.4"
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        // Other apps' programs bind to ApplicationBridge (src/main/aidl).
        aidl = true
    }

    // Every build but the trial is the app itself.
    for (real in listOf("debug", "release")) sourceSets[real].java.srcDir("src/real/java")

    // What looks are drawn with, beside the library that lays them out.
    sourceSets["main"].assets.srcDir(System.getenv("CARDINAL_NODE")?.let { "$it/crates/look/fonts" } ?: "../../node/crates/look/fonts")

    // `-Pdriven`: the release's very code, open to the drives, which reach the
    // app's files with run-as. Never for a build that is given to anyone.
    if (hasProperty("driven")) sourceSets["release"].manifest.srcFile("src/driven/AndroidManifest.xml")

    // `-PperPhone`: an APK for each kind of phone, with its libraries alone:
    // arm64-v8a is every phone today, x86_64 the emulator.
    splits.abi {
        isEnable = hasProperty("perPhone")
        reset()
        include("arm64-v8a", "x86_64")
        isUniversalApk = false
    }

    packaging {
        // The service is a program, run from where Android unpacks libraries.
        jniLibs.useLegacyPackaging = true
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Its own id, and so its own data, keys, settings and providers.
androidComponents {
    onVariants(selector().withBuildType("trial")) { it.applicationId.set("network.cardinal.patterns.trial") }
}

// The typed records are what the node's export gives, or nothing builds.
tasks.named("preBuild") {
    dependsOn(":generator:checkGenerated")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Chats and Files as a bar on a phone, a rail from 600 dp.
    implementation("androidx.compose.material3:material3-adaptive-navigation-suite")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    // The splash on every Android version, in the window's own colour: no white flash.
    implementation("androidx.core:core-splashscreen:1.0.1")
    // The conversation text size, one value per device.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
