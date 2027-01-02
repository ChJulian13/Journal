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

rootProject.name = "Journal"

include(":app")
include(":core")
include(":domain")
include(":data")
include(":resources")
include(":design-system")
include(":feature:entries")
include(":feature:editor")
include(":feature:progress")
include(":feature:ink")
include(":feature:widget")
include(":feature:ai")
include(":feature:security")
include(":feature:settings")
include(":feature:profile")
include(":feature:memories")
include(":feature:habits")
