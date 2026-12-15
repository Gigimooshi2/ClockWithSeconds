plugins {
    id("com.android.application")
}

// Flashlight 2.0, the remake of the 2020 "Simple Flashlight" (15 Dec 2026). No ads, no permission.
// The old Play listing's package is com.SimpleFlashlight.gigim.SimpleFlashlight; a build for it:
//   gradle :flashlight:bundleRelease -PflashlightAppId=com.SimpleFlashlight.gigim.SimpleFlashlight -PflashlightVerCode=<above the old one>
// See store/flashlight-play-notes.md.
android {
    namespace = "com.suit.flashlight"
    compileSdk = 36

    defaultConfig {
        applicationId = (findProperty("flashlightAppId") as String?) ?: "com.suit.flashlight"
        // Keep only the languages this app is translated into.
        resourceConfigurations += listOf("en", "es", "pt", "de", "ru", "iw", "it", "tr", "in", "ar", "ja", "ko", "pl", "nl", "ro", "th", "uk", "vi")
        minSdk = 24
        targetSdk = 36
        versionCode = ((findProperty("flashlightVerCode") as String?) ?: "100").toInt()
        versionName = "2.0"
    }

    val previewStore = findProperty("previewStore") as String?
    if (previewStore != null) {
        signingConfigs {
            create("preview") {
                storeFile = file(previewStore)
                storePassword = findProperty("previewPass") as String?
                keyAlias = (findProperty("previewAlias") as String?) ?: "flashlight"
                keyPassword = findProperty("previewPass") as String?
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        // The sideload copy for the owner's phone (its own key, so its own package).
        if (previewStore != null) {
            create("preview") {
                initWith(getByName("release"))
                applicationIdSuffix = ".preview"
                signingConfig = signingConfigs.getByName("preview")
                matchingFallbacks += "release"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
}
