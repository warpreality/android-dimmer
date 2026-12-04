plugins {
    id("com.android.application")
}

// Подпись релиза берётся из переменных окружения (в CI — из секретов GitHub).
val releaseKeystore = System.getenv("DIMMER_KEYSTORE")

android {
    namespace = "io.github.warpreality.dimmer"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.warpreality.dimmer"
        minSdk = 30
        targetSdk = 34
        versionCode = (System.getenv("DIMMER_VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("DIMMER_VERSION_NAME") ?: "1.0.0"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("DIMMER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("DIMMER_KEY_ALIAS")
                keyPassword = System.getenv("DIMMER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = false
    }
}
