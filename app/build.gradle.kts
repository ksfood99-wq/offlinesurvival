plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ark0.survival"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ark0.survival"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "2.3.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Zero external dependencies for ultra-lightweight offline APK
}
