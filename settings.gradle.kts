pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "blood-lint"
include("plugin")
// The published artifact takes the project name.
project(":plugin").name = "blood-lint-gradle-plugin"
