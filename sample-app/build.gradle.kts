import groovy.json.JsonOutput
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services") apply false
}

// Allow a contributor to compile the sample before registering their own Firebase app.
if (file("google-services.json").isFile) {
    apply(plugin = "com.google.gms.google-services")
}

// In a standalone release check, resolve the raw AAR and verify the approved bytes.
val expectedSdkSha256 = providers.gradleProperty("expectedSdkSha256")
if (expectedSdkSha256.isPresent) {
    val sdkAar = configurations.create("candidateSdkAar") { isTransitive = false }
    dependencies.add(sdkAar.name, "in.ionxtech:push-android-sdk:0.2.0-beta01@aar")
    tasks.register("verifySdkAar") {
        doLast {
            val digest = MessageDigest.getInstance("SHA-256")
            val hex = digest.digest(sdkAar.singleFile.readBytes()).joinToString("") { "%02x".format(it) }
            check(hex == expectedSdkSha256.get()) { "Resolved SDK AAR SHA-256 mismatch" }
        }
    }
}

android {
    namespace = "com.ionxtech.push.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ionxtech.push.sample"
        minSdk = 23
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "1.0"
        for (name in listOf("IONXPUSH_API_ORIGIN", "IONXPUSH_APP_ID", "IONXPUSH_ENROLLMENT_KEY")) {
            buildConfigField("String", name, JsonOutput.toJson(providers.gradleProperty(name).orNull.orEmpty()))
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    if (project == rootProject) implementation("in.ionxtech:push-android-sdk:0.2.0-beta01")
    else implementation(project(":"))
    implementation("androidx.work:work-runtime:2.10.0")
    androidTestImplementation("androidx.test:runner:1.6.1")
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    androidTestImplementation("com.google.code.gson:gson:2.11.0")
}
