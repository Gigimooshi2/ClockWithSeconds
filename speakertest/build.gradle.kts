plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.speakertestleftright"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.speakertestleftright"
        // The app is English-only: drop the 80+ translations that libraries bring along.
        resourceConfigurations += listOf("en")
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.3"
    }

    // "preview" is the release build under another package name and its own key, so that it can be put on a
    // phone by hand next to the Play copy (Android refuses a build with another key over the Play one):
    //   gradle :speakertest:assemblePreview -PpreviewStore=<keystore> -PpreviewPass=<password>
    // It shows Google's test ads (src/preview/res).
    val previewStore = providers.gradleProperty("previewStore").orNull
    signingConfigs {
        if (previewStore != null) create("preview") {
            storeFile = file(previewStore)
            storePassword = providers.gradleProperty("previewPass").get()
            keyAlias = providers.gradleProperty("previewAlias").getOrElse("speaker-test")
            keyPassword = providers.gradleProperty("previewPass").get()
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
            matchingFallbacks += "release"
            signingConfig = signingConfigs.findByName("preview")
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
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
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
