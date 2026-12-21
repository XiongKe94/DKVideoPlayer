plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "xyz.doikki.videocontroller"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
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

dependencies {
    compileOnly(libs.androidx.annotation)
    api(project(":dkplayer-java"))
}

extra["PUBLISH_ARTIFACT_ID"] = "dkplayer-ui"
apply(from = rootProject.file("gradle/publish.gradle.kts"))
