// The settings file is the entry point of every Gradle build.
// Its primary purpose is to define the subprojects.
// It is also used for some aspects of project-wide configuration, like managing plugins, dependencies, etc.
// https://docs.gradle.org/current/userguide/settings_file_basics.html

dependencyResolutionManagement {
    // Use Maven Central as the default repository (where Gradle will download dependencies) in all subprojects.
    @Suppress("UnstableApiUsage")
    repositories {
        mavenCentral()
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/kartverket/matrikkel")
            credentials {
                username = System.getenv("GITHUB_ACTOR") ?: System.getenv("GITHUB_USER") ?: "token"
                password = System.getenv("PACKAGES_TOKEN") ?: System.getenv("KV_PACKAGES_PAT") ?: System.getenv("GH_PACKAGES_PAT")
            }
        }
    }
}

plugins {
    // Use the Foojay Toolchains plugin to automatically download JDKs required by subprojects.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "matrikkel-ekstern-data"

// Include the `app` and `utils` subprojects in the build.
// If there are changes in only one of the projects, Gradle will rebuild only the one that has changed.
// Learn more about structuring projects with Gradle - https://docs.gradle.org/8.7/userguide/multi_project_builds.html
include(":apps:serg-sync")
include(":apps:serg-mock")
include(":apps:brreg-sync")
include(":apps:brreg-datalast-job")
include(":apps:sefrak-sync")
include(":libs:app-utils")
include(":libs:logging")
include(":libs:test-utils")
include(":libs:domene:serg-kontrakt")
include(":libs:domene:fred-kontrakt")
include(":libs:domene:brreg-kontrakt")
include(":tjenestespesifikasjoner:openapi-infrastructure")
include(":tjenestespesifikasjoner:serg")
include(":tjenestespesifikasjoner:freg")
include(":tjenestespesifikasjoner:brreg")
