pluginManagement {
    repositories {
        google()
        maven { url = uri("https://googleapis.com") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        maven { url = uri("https://googleapis.com") }
        mavenCentral()
    }
}

rootProject.name = "PodgoricaTV"
include(":app")
