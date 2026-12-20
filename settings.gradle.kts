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

rootProject.name = "cardinal-android"
include(":app")
// Writes the typed records from the node's export (interface/).
include(":generator")
// Another app, for the tests of sharing into Cardinal.
include(":sharer")
// Another app, for the tests of a program of another app (applications.md).
include(":program")
// Another app, for the test of a VPN named to the service (D316).
include(":vpn")
