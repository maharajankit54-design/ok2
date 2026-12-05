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

rootProject.name = "VedicPanchangApp"

include(":app")
include(":core:config")
include(":core:designsystem")
include(":core:astrology")
include(":core:data")
include(":feature:home")
include(":feature:jap")
include(":feature:kundali")
include(":feature:more")
