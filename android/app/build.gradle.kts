plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.banglatype.keyboard"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.banglatype.keyboard"   // CHANGE to your own unique id before publishing; it can never change later
        minSdk = 24
        targetSdk = 35                              // Play requires a recent target API; raise it when Play Console asks
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // No runtime libraries on purpose: tiny APK, and no INTERNET permission anywhere.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")   // org.json is built into Android; tests run on a plain JVM
}
