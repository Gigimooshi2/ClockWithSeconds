plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.stats"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.stats"
        resourceConfigurations += listOf("en")
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // Personal sideloaded tool: keep it simple, no shrinking.
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
