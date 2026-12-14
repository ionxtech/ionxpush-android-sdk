pluginManagement {

    resolutionStrategy {
        eachPlugin {
            if (requested.version != null && requested.id.id in setOf("com.android.library", "com.android.application")) {
                useModule("com.android.tools.build:gradle:${requested.version}")
            }
        }
    }
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Shared Actions runners can hit Central's per-IP download limit.
        if (System.getenv("GITHUB_ACTIONS") == "true" && providers.gradleProperty("sdkRepository").orNull != "central") {
            maven("https://maven-central.storage-download.googleapis.com/maven2/") {
                content { excludeModule("in.ionxtech", "push-android-sdk") }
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
        // Shared Actions runners can hit Central's per-IP download limit.
        if (System.getenv("GITHUB_ACTIONS") == "true" && providers.gradleProperty("sdkRepository").orNull != "central") {
            maven("https://maven-central.storage-download.googleapis.com/maven2/") {
                content { excludeModule("in.ionxtech", "push-android-sdk") }
            }
        }
        mavenCentral()
    }
}

rootProject.name = "ionxpush-android-sdk"
include(":sample")
project(":sample").projectDir = file("sample-app")
