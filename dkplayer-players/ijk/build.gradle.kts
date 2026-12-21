plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "xyz.doikki.videoplayer.ijk"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        consumerProguardFiles("consumer-rules.pro")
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
    compileOnly(project(":dkplayer-java"))
}

extra["PUBLISH_ARTIFACT_ID"] = "player-ijk"
apply(from = rootProject.file("gradle/publish.gradle.kts"))
