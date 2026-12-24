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
        google()
        mavenCentral()
    }
}

rootProject.name = "EverHabit"

include(":app")
include(":core:designsystem")
include(":domain")
include(":data")
include(":feature:today")
include(":feature:habit")
include(":feature:settings")
include(":feature:calendar")
include(":feature:insights")
