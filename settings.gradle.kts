pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ClockWithSeconds"
include(":app", ":stopwatch", ":timer", ":analogclock", ":worldclock", ":flipclock", ":hebrewdate", ":moonphase", ":speakertest", ":unixtime", ":militarytime", ":bigcalc", ":teethtimer", ":daysbetween", ":suitstats", ":wifiqr", ":copytext", ":medicalid", ":widevine", ":tolagram", ":camera2", ":poojabell", ":juliandate", ":cribbage", ":bingocaller", ":chovihar", ":headphonealarm", ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight", ":esimchecker", ":bit64checker", ":flashlight")
