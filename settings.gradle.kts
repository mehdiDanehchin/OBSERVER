pluginManagement {
    repositories {
        // Mirror first: Google Maven (dl.google.com) returns 404 on this network.
        maven("https://repo.huaweicloud.com/repository/maven/")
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
        maven("https://repo.huaweicloud.com/repository/maven/")
        google()
        mavenCentral()
    }
}

rootProject.name = "observer"

include(":app")
include(":core:model")
include(":core:protocol")
include(":core:experiment")
include(":core:measurement")
include(":core:database")
include(":core:datastore")
include(":core:timing")
include(":core:designsystem")
include(":experiments:stroop")
include(":experiments:visualsearch")
include(":experiments:signaldetection")
include(":experiments:changedetection")
include(":experiments:capture")
include(":experiments:baserate")
include(":experiments:bayes")
include(":experiments:confirmationbias")
include(":experiments:registry")
include(":feature:onboarding")
include(":feature:home")
include(":feature:runner")
include(":feature:results")
include(":feature:history")
include(":feature:settings")
