plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.stopwatchwithmilliseconds"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.stopwatchwithmilliseconds"
        // The app is English-only: drop the 80+ translations that libraries bring along.
        resourceConfigurations += listOf("en", "de", "ru", "es", "pt", "it", "in")
        minSdk = 23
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
