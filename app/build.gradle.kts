plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.lovesick44.fluidlens"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lovesick44.fluidlens"
        minSdk = 34
        targetSdk = 35
        versionCode = 43
        versionName = "0.8.10"
    }

    signingConfigs {
        // Fixed key committed in the repo so every CI build shares one signature and
        // Obtainium can update the app in place. Debug builds only.
        create("fluidlens") {
            storeFile = file("fluidlens-signing.jks")
            storePassword = "fluidlens"
            keyAlias = "fluidlens"
            keyPassword = "fluidlens"
        }
    }

    buildTypes {
        // The shipped stable APK is a REAL release build: non-debuggable, R8-minified, with
        // resource shrinking. Up to v0.8.6 the release page served app-debug.apk (debuggable),
        // which on a phone runs Compose through the slow debug/interpreter path - the reason
        // every screen stayed laggy no matter what the code did. Signed with the same fixed key
        // as the old debug APK, so the installed app updates in place.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (file("fluidlens-signing.jks").exists()) {
                signingConfig = signingConfigs.getByName("fluidlens")
            }
        }
        debug {
            if (file("fluidlens-signing.jks").exists()) {
                signingConfig = signingConfigs.getByName("fluidlens")
            }
        }
        // Dev build: optimised exactly like release (so speed tests on the dev APK mean
        // something) but with its own application id and "-dev" version suffix, so it installs
        // alongside the stable Fluid Lens and updates itself in place.
        create("dev") {
            initWith(getByName("release"))
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        // Z build: the experimental "z" branch APK (rebuild of main with the z.ai fixes).
        // Same optimised release-style build, own application id ".z" and "-z" version suffix,
        // so it installs alongside BOTH the stable app and the dev build and updates itself
        // in place from the rolling "Z build" pre-release.
        create("z") {
            initWith(getByName("release"))
            applicationIdSuffix = ".z"
            versionNameSuffix = "-z"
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
        // BuildConfig.VERSION_NAME so the Settings footer always shows the real version.
        buildConfig = true
    }
    testOptions {
        // Pure-JVM unit tests: android.util.Log and friends become no-ops instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-video:2.7.0")
    // Media3 ExoPlayer: hardware-accelerated video playback with decoder fallback, the same
    // engine the MIT gallery-android uses for its viewer.
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.palette:palette:1.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    // Real org.json on the unit-test classpath (android.jar only ships stubs).
    testImplementation("org.json:json:20240303")
}
