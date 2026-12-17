plugins {
    id("com.android.application")
}

android {
    namespace = "com.ClockwithSeconds.gigim.basicclockwithseconds"
    compileSdk = 36

    defaultConfig {
        // Same package as the live Play Store listing
        applicationId = "com.ClockwithSeconds.gigim.basicclockwithseconds"
        // The app is English-only: drop the 80+ translations that libraries bring along.
        resourceConfigurations += listOf("en", "es", "pt", "de", "ru", "iw", "it", "tr", "in", "ar", "ja", "ko", "pl", "nl", "ro", "th", "uk", "vi", "hi")
        minSdk = 23
        targetSdk = 36
        // Last published version was 5 / "5.0" (Aug 2018)
        versionCode = 11
        versionName = "7.2"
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
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.core:core:1.16.0")
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
}
