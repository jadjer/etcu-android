pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "ETCU"

include(":app")

// Общие слои: модели, ресурсы, тема, дизайн-система, BLE/сеть.
include(":core:model")
include(":core:resources")
include(":core:theme")
include(":core:ui")
include(":core:data")

// Фичи — самостоятельные модули, зависят только от :core:*.
include(":feature:ota")
include(":feature:history")
include(":feature:notifications")
include(":feature:device")
include(":feature:scan")
include(":feature:calibration")
include(":feature:pid")
include(":feature:permission")
