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

rootProject.name = "Acompanha"

include(":app")
include(":core:common")
include(":core:design")
include(":core:navigation")
include(":core:notifications")
include(":core:scheduler")
include(":core:voice")
include(":core:sync")
include(":domain")
include(":data")
include(":feature:home")
include(":feature:family")
include(":feature:reminders")
include(":feature:activities")
include(":feature:voice")
