plugins {
    id("com.android.library") version "8.11.1"
    id("com.android.application") version "8.11.1" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("com.google.gms.google-services") version "4.4.2" apply false
    id("maven-publish")
    signing
}

group = "in.ionxtech"
version = "0.2.0-beta01"

val sdkArtifactId = "push-android-sdk"
val repositoryUrl = "https://github.com/ionxtech/ionxpush-android-sdk"
val centralRelease = providers.gradleProperty("centralRelease").orNull == "true"
val centralRepository = layout.buildDirectory.dir("central-staging")
val licenseDirectory = layout.buildDirectory.dir("generated/licenseResources")
val licenseResources = tasks.register<Sync>("prepareLicenseResources") {
    from("LICENSE") { into("META-INF/in.ionxtech/push-android-sdk") }
    into(licenseDirectory)
}

android {
    namespace = "com.ionxtech.push"
    compileSdk = 36
    sourceSets.getByName("main").resources.srcDir(licenseDirectory)

    defaultConfig {
        minSdk = 23
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

tasks.matching { it.name.startsWith("process") && it.name.endsWith("JavaRes") }.configureEach {
    dependsOn(licenseResources)
}

dependencies {
    implementation("androidx.core:core:1.13.1")
    api("com.google.firebase:firebase-messaging:24.1.0")
    implementation("androidx.work:work-runtime:2.10.0")
    implementation("com.google.code.gson:gson:2.11.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}

tasks.withType<Jar>().matching { it.name == "sourceReleaseJar" }.configureEach {
    from("LICENSE") { into("META-INF") }
}

val releaseJavadoc = tasks.register<Javadoc>("releaseJavadoc") {
    source("src/main/java")
    val compiler = tasks.named<JavaCompile>("compileReleaseJavaWithJavac")
    classpath = files(android.bootClasspath, compiler.map { it.classpath })
    options.encoding = "UTF-8"
}
val releaseJavadocJar = tasks.register<Jar>("releaseJavadocJar") {
    archiveClassifier.set("javadoc")
    from(releaseJavadoc)
    from("LICENSE") { into("META-INF") }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            artifactId = sdkArtifactId
            artifact(releaseJavadocJar)
            afterEvaluate {
                from(components["release"])
            }
            pom {
                name.set("ionXpush Android SDK")
                description.set("Android device enrollment and notification handling for ionXpush.")
                url.set(repositoryUrl)
                licenses {
                    license {
                        name.set("Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("ionxtech")
                        name.set("ionXtech")
                        url.set("https://github.com/ionxtech")
                    }
                }
                scm {
                    url.set(repositoryUrl)
                    connection.set("scm:git:${repositoryUrl}.git")
                    developerConnection.set("scm:git:ssh://git@github.com/ionxtech/ionxpush-android-sdk.git")
                }
            }
        }
    }
    repositories {
        maven {
            name = "sdk"
            url = providers.gradleProperty("candidateRepository").orNull?.let { uri(file(it)) }
                    ?: uri(layout.buildDirectory.dir("maven"))
        }
        if (centralRelease) {
            maven {
                name = "centralStaging"
                url = uri(centralRepository)
            }
        }
    }
}

if (centralRelease) {
    signing {
        useGpgCmd()
        sign(publishing.publications["release"])
    }
    tasks.register<Zip>("bundleMavenCentral") {
        group = "publishing"
        description = "Build the signed release bundle for upload in the Central Publisher Portal."
        dependsOn("publishReleasePublicationToCentralStagingRepository")
        from(centralRepository) {
            include("${project.group.toString().replace('.', '/')}/$sdkArtifactId/${project.version}/**")
        }
        archiveFileName.set("$sdkArtifactId-${project.version}-central.zip")
        destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    }
}

tasks.register<Zip>("bundleSdkRepository") {
    dependsOn("publishReleasePublicationToSdkRepository")
    from(layout.buildDirectory.dir("maven"))
    archiveFileName.set("ionxpush-android-sdk-${project.version}-maven.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
}
