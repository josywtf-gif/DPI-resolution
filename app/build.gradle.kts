plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val dpiVersionCode = providers.gradleProperty("versionCode").orElse("1").get().toInt()

android {
    namespace = "app.dpi.switcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.dpi.switcher"
        minSdk = 24
        targetSdk = 35
        versionCode = dpiVersionCode
        versionName = "1.0.$dpiVersionCode"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("keystore/dpi-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
