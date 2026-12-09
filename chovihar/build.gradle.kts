plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.choviharnavkarsitime"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.choviharnavkarsitime"
        // Keep only the languages this app is translated into.
        resourceConfigurations += listOf("en", "es", "pt", "de", "ru", "iw", "it", "tr", "in", "ar", "ja", "ko", "pl", "nl", "ro", "th", "uk", "vi", "hi", "mr", "gu")
        minSdk = 24
        targetSdk = 36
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
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.core:core:1.16.0")
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
}
