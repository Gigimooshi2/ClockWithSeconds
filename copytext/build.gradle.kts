plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.copytextfromimage"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.copytextfromimage"
        // Keep only the languages this app is translated into.
        resourceConfigurations += listOf("en", "es", "pt", "de", "ru", "iw", "it", "tr", "in", "ar", "ja", "ko", "pl", "nl", "ro", "th", "uk", "vi")
        minSdk = 24
        targetSdk = 36
        versionCode = 3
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
    // Text readers come from Google Play services (keeps the app small for old phones). The Latin reader is
    // fetched when the app is installed (see the manifest), the other scripts the first time they are used.
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")
    implementation("com.google.android.gms:play-services-base:18.5.0") // ModuleInstallClient
    implementation("com.google.android.gms:play-services-mlkit-text-recognition-chinese:16.0.1")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition-japanese:16.0.1")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition-korean:16.0.1")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition-devanagari:16.0.1")
}
