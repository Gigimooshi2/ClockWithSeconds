pluginManagement {
    repositories {
        google(, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
        mavenCentral(, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
        gradlePluginPortal(, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
    repositories {
        google(, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
        mavenCentral(, ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
    }
}
rootProject.name = "ClockWithSeconds"
include(":app", ":stopwatch", ":timer", ":analogclock", ":worldclock", ":flipclock", ":hebrewdate", ":moonphase", ":speakertest", ":unixtime", ":militarytime", ":bigcalc", ":teethtimer", ":daysbetween", ":suitstats", ":wifiqr", ":copytext", ":medicalid", ":widevine", ":tolagram", ":camera2", ":poojabell", ":juliandate", ":cribbage", ":bingocaller", ":chovihar", ":headphonealarm", ":weathernearme", ":invisiblechar", ":extradim", ":compasscoords", ":colorpicker", ":redlight")
