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
    }
}

rootProject.name = "AndroidAI"
include(
    ":app",
    ":core:common",
    ":core:domain",
    ":core:data",
    ":core:ui",
    ":feature:greeting",
    ":feature:sampling",
    ":feature:roast",
    ":feature:interview",
    ":feature:crorepati",
    ":feature:summariser",
)
