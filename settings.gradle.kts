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

rootProject.name = "lintel-kt"
include("plugin")
// The published artifact takes the project name.
project(":plugin").name = "lintel-kt-gradle-plugin"
