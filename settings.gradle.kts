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
        google()        // 🔴 BUNLAR OLMALI
        mavenCentral()
    }
}

rootProject.name = "StudyFlow"
include(":app")
