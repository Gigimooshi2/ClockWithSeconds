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
        versionCode = 3
        versionName = "1.2"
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // Only for the test that draws sample graphs to PNG so the layout can be checked by eye.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
