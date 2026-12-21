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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "zelton-android"

include(":app")
include(":core")
include(":designsystem")
include(":domain")
include(":data")
include(":navigation")
include(":feature:home")
include(":feature:explore")
include(":feature:tool")
include(":feature:library")
include(":feature:settings")
include(":tools:text")
include(":tools:developer")
include(":tools:data")
include(":tools:image")
include(":tools:pdf")
include(":tools:documents")
include(":tools:audio")
include(":tools:video")
include(":tools:student")
include(":tools:gps")
include(":tools:utilities")
include(":tools:files")
