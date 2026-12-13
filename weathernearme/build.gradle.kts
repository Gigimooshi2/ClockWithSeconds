plugins {
    id("com.android.application")
}

android {
    namespace = "com.suit.weathernearme"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.suit.weathernearme"
        // Keep only the languages this app is translated into.
        resourceConfigurations += listOf("en", "es", "pt", "de", "ru", "iw", "it", "tr", "in", "ar", "ja", "ko", "pl", "nl", "ro", "th", "uk", "vi")
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
        manifestPlaceholders["appLabel"] = "@string/app_name"
    }

    // "beta" is the release build under another package name and its own key, so it can be put on a phone
    // by hand next to the Play copy:  gradle :weathernearme:assembleBeta -PbetaStore=<keystore> -PbetaPass=<password>
    val betaStore = providers.gradleProperty("betaStore").orNull
    signingConfigs {
        if (betaStore != null) create("beta") {
            storeFile = file(betaStore)
            storePassword = providers.gradleProperty("betaPass").get()
            keyAlias = providers.gradleProperty("betaAlias").getOrElse("beta")
            keyPassword = providers.gradleProperty("betaPass").get()
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            manifestPlaceholders["appLabel"] = "Weather Near Me beta"
            matchingFallbacks += "release"
            signingConfig = signingConfigs.findByName("beta")
        }
    }

    sourceSets {
        getByName("beta") { java.srcDir("src/release/java") }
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
