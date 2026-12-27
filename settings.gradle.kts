pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "Nivala"

include(":app")
include(":core:domain")
include(":core:data")
include(":core:database")
include(":core:presentation")
include(":core:design-system")
include(":core:reminders")
include(":feature:goal:presentation")
include(":feature:today:presentation")
include(":feature:food:presentation")
include(":feature:progress:presentation")
