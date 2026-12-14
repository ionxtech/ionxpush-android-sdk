pluginManagement {
    plugins {
        id("com.android.application") version "8.11.1"
        id("org.jetbrains.kotlin.android") version "2.2.10"
        id("com.google.gms.google-services") version "4.4.2"
    }
    repositories {
        google()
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
        exclusiveContent {
            forRepository {
                val sdkRepo = providers.gradleProperty("sdkRepository").orNull
                if (sdkRepo == "central") mavenCentral()
                else maven { url = uri(sdkRepo ?: "../build/maven") }
            }
            filter { includeModule("in.ionxtech", "push-android-sdk") }
        }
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

rootProject.name = "ionxpush-sample"
